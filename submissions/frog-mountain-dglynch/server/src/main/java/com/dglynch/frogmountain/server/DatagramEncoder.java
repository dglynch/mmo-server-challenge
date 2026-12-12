package com.dglynch.frogmountain.server;

import com.dglynch.frogmountain.shared.network.Datagram;
import com.dglynch.frogmountain.shared.network.Frame;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufAllocator;
import java.nio.charset.StandardCharsets;

final class DatagramEncoder {
    private DatagramEncoder() {
        throw new AssertionError();
    }

    static ByteBuf encodeChallenge(ByteBufAllocator allocator, Datagram.Challenge challenge) {
        return allocator
                .buffer(17, 17)
                .writeByte(Datagram.Challenge.KIND)
                .writeLongLE(challenge.nonce())
                .writeLongLE(challenge.cookie());
    }

    static ByteBuf encodeAccept(ByteBufAllocator allocator, Datagram.Accept accept) {
        return allocator
                .buffer(13, 13)
                .writeByte(Datagram.Accept.KIND)
                .writeLongLE(accept.nonce())
                .writeIntLE(accept.session());
    }

    static ByteBuf encodeWelcomeData(
            ByteBufAllocator allocator, Datagram.Data data, int sequence, Frame.Welcome welcome) {
        byte[] name = welcome.name().getBytes(StandardCharsets.UTF_8);
        int frameLength = 1 + Integer.BYTES * 2 + Float.BYTES * 2 + 1 + name.length;
        int dataLength = 21 + Integer.BYTES + Short.BYTES + Short.BYTES + frameLength;
        if (name.length > 255 || dataLength > 1_400) {
            throw new IllegalArgumentException("WELCOME does not fit in a UDP datagram");
        }

        return allocator
                .buffer(dataLength, dataLength)
                .writeByte(Datagram.Data.KIND)
                .writeIntLE(data.session())
                .writeIntLE(data.ack())
                .writeIntLE(data.tick())
                .writeIntLE(data.reliableNext())
                .writeByte(data.segment())
                .writeByte(data.segmentCount())
                .writeShortLE(1)
                .writeIntLE(sequence)
                .writeShortLE(frameLength + Short.BYTES)
                .writeShortLE(frameLength)
                .writeByte(Frame.Welcome.OPCODE)
                .writeIntLE(welcome.id())
                .writeIntLE(welcome.tick())
                .writeFloatLE(welcome.x())
                .writeFloatLE(welcome.y())
                .writeByte(name.length)
                .writeBytes(name);
    }
}
