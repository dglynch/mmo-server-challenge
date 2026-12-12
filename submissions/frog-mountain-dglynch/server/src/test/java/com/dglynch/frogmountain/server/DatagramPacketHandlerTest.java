package com.dglynch.frogmountain.server;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.dglynch.frogmountain.shared.network.Datagram;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.channel.socket.DatagramPacket;
import io.netty.util.ReferenceCountUtil;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class DatagramPacketHandlerTest {
    private static final InetSocketAddress LOCAL = new InetSocketAddress("127.0.0.1", 7000);
    private static final InetSocketAddress REMOTE = new InetSocketAddress("127.0.0.1", 49152);

    @Test
    void completesHandshakeAndReliablyResendsWelcomeUntilAcknowledged() {
        byte[] secret = new byte[16];
        Arrays.fill(secret, (byte) 3);
        var cookies = new CookieService(secret, 5_000);
        var sessions = new SessionRegistry(cookies, new WelcomeFactory());
        var channel = new EmbeddedChannel(new DatagramPacketHandler(cookies, sessions));
        long nonce = 0x0102_0304_0506_0708L;

        channel.writeInbound(packet(helloPacket(nonce), REMOTE));
        byte[] challenge = takeOutbound(channel);
        assertEquals(17, challenge.length);
        ByteBuf challengeBuf = Unpooled.wrappedBuffer(challenge);
        assertEquals(Datagram.Challenge.KIND, challengeBuf.readUnsignedByte());
        assertEquals(nonce, challengeBuf.readLongLE());
        long cookie = challengeBuf.readLongLE();
        assertEquals(0, sessions.size());
        challengeBuf.release();

        channel.writeInbound(packet(connectPacket(nonce, cookie ^ 1), REMOTE));
        assertNull(channel.readOutbound());
        assertEquals(0, sessions.size());

        channel.writeInbound(packet(connectPacket(nonce, cookie), REMOTE));
        byte[] accept = takeOutbound(channel);
        ByteBuf acceptBuf = Unpooled.wrappedBuffer(accept);
        assertEquals(Datagram.Accept.KIND, acceptBuf.readUnsignedByte());
        assertEquals(nonce, acceptBuf.readLongLE());
        int session = acceptBuf.readIntLE();
        assertEquals(0, acceptBuf.readableBytes());
        acceptBuf.release();
        assertEquals(1, sessions.size());

        channel.writeInbound(packet(connectPacket(nonce, cookie), REMOTE));
        ByteBuf repeatedAccept = Unpooled.wrappedBuffer(takeOutbound(channel));
        assertEquals(Datagram.Accept.KIND, repeatedAccept.readUnsignedByte());
        assertEquals(nonce, repeatedAccept.readLongLE());
        assertEquals(session, repeatedAccept.readIntLE());
        repeatedAccept.release();
        assertEquals(1, sessions.size());

        var otherRemote = new InetSocketAddress("127.0.0.1", 49153);
        channel.writeInbound(packet(clientHelloData(session, 1, "Hijack"), otherRemote));
        assertNull(channel.readOutbound());

        channel.writeInbound(packet(clientHelloData(session, 1, "A!lice\uD83D\uDE80"), REMOTE));
        byte[] welcome = takeOutbound(channel);
        assertWelcome(welcome, session, "Alice");

        channel.writeInbound(packet(clientHelloData(session, 1, "A!lice\uD83D\uDE80"), REMOTE));
        byte[] resentWelcome = takeOutbound(channel);
        assertArrayEquals(welcome, resentWelcome);

        channel.writeInbound(packet(clientAckData(session, 2), REMOTE));
        assertNull(channel.readOutbound());

        channel.finishAndReleaseAll();
    }

    @Test
    void helloResponseIsSmallerThanTheMinimumPaddedRequest() {
        byte[] secret = new byte[16];
        var cookies = new CookieService(secret, 5_000);
        var channel = new EmbeddedChannel(
                new DatagramPacketHandler(cookies, new SessionRegistry(cookies, new WelcomeFactory())));

        channel.writeInbound(packet(helloPacket(9), REMOTE));
        byte[] response = takeOutbound(channel);
        assertFalse(response.length >= 32);
        channel.finishAndReleaseAll();
    }

    private static DatagramPacket packet(byte[] bytes, InetSocketAddress sender) {
        return new DatagramPacket(Unpooled.wrappedBuffer(bytes), LOCAL, sender);
    }

    private static byte[] helloPacket(long nonce) {
        ByteBuf packet = Unpooled.buffer(32, 32).writeByte(Datagram.Hello.KIND).writeLongLE(nonce);
        packet.writeZero(32 - packet.readableBytes());
        return copyAndRelease(packet);
    }

    private static byte[] connectPacket(long nonce, long cookie) {
        return copyAndRelease(Unpooled.buffer(17, 17)
                .writeByte(Datagram.Connect.KIND)
                .writeLongLE(nonce)
                .writeLongLE(cookie));
    }

    private static byte[] clientHelloData(int session, int ack, String name) {
        byte[] nameBytes = name.getBytes(StandardCharsets.UTF_8);
        int frameLength = 1 + 1 + nameBytes.length;
        ByteBuf packet = Unpooled.buffer(21 + 6 + 2 + frameLength)
                .writeByte(Datagram.Data.KIND)
                .writeIntLE(session)
                .writeIntLE(ack)
                .writeIntLE(0)
                .writeIntLE(2)
                .writeByte(0)
                .writeByte(1)
                .writeShortLE(1)
                .writeIntLE(1)
                .writeShortLE(2 + frameLength)
                .writeShortLE(frameLength)
                .writeByte(0x01)
                .writeByte(nameBytes.length)
                .writeBytes(nameBytes);
        return copyAndRelease(packet);
    }

    private static byte[] clientAckData(int session, int ack) {
        ByteBuf packet = Unpooled.buffer(21)
                .writeByte(Datagram.Data.KIND)
                .writeIntLE(session)
                .writeIntLE(ack)
                .writeIntLE(0)
                .writeIntLE(2)
                .writeByte(0)
                .writeByte(1)
                .writeShortLE(0);
        return copyAndRelease(packet);
    }

    private static byte[] takeOutbound(EmbeddedChannel channel) {
        DatagramPacket packet = channel.readOutbound();
        assertNotNull(packet);
        try {
            return copyAndRelease(packet.content().copy());
        } finally {
            ReferenceCountUtil.release(packet);
        }
    }

    private static byte[] copyAndRelease(ByteBuf buffer) {
        try {
            byte[] bytes = new byte[buffer.readableBytes()];
            buffer.readBytes(bytes);
            return bytes;
        } finally {
            buffer.release();
        }
    }

    private static void assertWelcome(byte[] bytes, int session, String expectedName) {
        ByteBuf packet = Unpooled.wrappedBuffer(bytes);
        try {
            assertEquals(Datagram.Data.KIND, packet.readUnsignedByte());
            assertEquals(session, packet.readIntLE());
            assertEquals(2, packet.readIntLE());
            assertEquals(0, packet.readIntLE());
            assertEquals(2, packet.readIntLE());
            assertEquals(0, packet.readUnsignedByte());
            assertEquals(1, packet.readUnsignedByte());
            assertEquals(1, packet.readUnsignedShortLE());
            assertEquals(1, packet.readIntLE());
            int reliableBodyLength = packet.readUnsignedShortLE();
            int frameLength = packet.readUnsignedShortLE();
            assertEquals(frameLength + 2, reliableBodyLength);
            assertEquals(
                    Byte.toUnsignedInt(com.dglynch.frogmountain.shared.network.Frame.Welcome.OPCODE),
                    packet.readUnsignedByte());
            assertEquals(session, packet.readIntLE());
            assertEquals(0, packet.readIntLE());
            assertEquals(5_000.0f, packet.readFloatLE());
            assertEquals(5_000.0f, packet.readFloatLE());
            int nameLength = packet.readUnsignedByte();
            byte[] name = new byte[nameLength];
            packet.readBytes(name);
            assertEquals(expectedName, new String(name, StandardCharsets.UTF_8));
            assertEquals(0, packet.readableBytes());
        } finally {
            packet.release();
        }
    }
}
