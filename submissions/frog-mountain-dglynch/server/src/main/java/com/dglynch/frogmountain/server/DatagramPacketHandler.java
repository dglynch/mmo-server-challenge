package com.dglynch.frogmountain.server;

import com.dglynch.frogmountain.shared.network.Datagram;
import com.dglynch.frogmountain.shared.network.Frame;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.socket.DatagramPacket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DatagramPacketHandler extends SimpleChannelInboundHandler<DatagramPacket> {
    private static final Logger LOGGER = LoggerFactory.getLogger(DatagramPacketHandler.class);

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, DatagramPacket msg) {
        var content = msg.content();
        Datagram datagram = null;
        var datagramKind = content.readUnsignedByte();
        switch (datagramKind) {
            case (Datagram.Hello.KIND) -> {
                if (content.readableBytes() >= 31) {
                    datagram = new Datagram.Hello(content.readLongLE());
                }
            }
            case (Datagram.Connect.KIND) -> {
                if (content.readableBytes() >= 16) {
                    datagram = new Datagram.Connect(content.readLongLE(), content.readLongLE());
                }
            }
            case (Datagram.Data.KIND) -> datagram = parseData(content);
            case (Datagram.Bye.KIND) -> {
                if (content.readableBytes() >= 4) {
                    datagram = new Datagram.Bye(content.readIntLE());
                }
            }
            default -> LOGGER.error("Unexpected datagram kind '{}'", datagramKind);
        }

        LOGGER.trace("Received datagram packet '{}'", datagram);
    }

    private static Datagram.@Nullable Data parseData(ByteBuf content) {
        if (content.readableBytes() < 20) {
            return null;
        }

        int session = content.readIntLE();
        int ack = content.readIntLE();
        int tick = content.readIntLE();
        int reliableNext = content.readIntLE();
        byte segment = content.readByte();
        byte segmentCount = content.readByte();
        int reliableCount = content.readUnsignedShortLE();

        List<Frame> frames = new ArrayList<>();
        for (int i = 0; i < reliableCount; i++) {
            if (content.readableBytes() < 6) {
                return null;
            }
            content.readIntLE();
            int frameDataLength = content.readUnsignedShortLE();
            if (frameDataLength == 0 || content.readableBytes() < frameDataLength) {
                return null;
            }
            ByteBuf frameData = content.readSlice(frameDataLength);
            if (!parseFrames(frameData, frames)) {
                return null;
            }
        }

        if (!parseUnreliableFrames(content, frames)) {
            return null;
        }

        return new Datagram.Data(session, ack, tick, reliableNext, segment, segmentCount, frames);
    }

    private static boolean parseUnreliableFrames(ByteBuf content, List<Frame> frames) {
        while (content.readableBytes() >= 2) {
            int frameLength = content.getUnsignedShortLE(content.readerIndex());
            if (frameLength == 0) {
                return true;
            }
            if (frameLength > content.readableBytes() - 2) {
                return true;
            }

            content.skipBytes(2);
            ByteBuf frameData = content.readSlice(frameLength);
            if (!parseFrame(frameData, frames)) {
                return false;
            }
        }
        return true;
    }

    private static boolean parseFrames(ByteBuf content, List<Frame> frames) {
        while (content.isReadable()) {
            if (content.readableBytes() < 3) {
                return false;
            }

            int frameLength = content.readUnsignedShortLE();
            if (frameLength == 0) {
                return false;
            }
            if (frameLength > content.readableBytes()) {
                return false;
            }

            ByteBuf framePayload = content.readSlice(frameLength);
            if (!parseFrame(framePayload, frames)) {
                return false;
            }
        }
        return true;
    }

    private static boolean parseFrame(ByteBuf frame, List<Frame> frames) {
        if (!frame.isReadable()) {
            return false;
        }

        int opcode = frame.readUnsignedByte();
        int payloadLength = frame.readableBytes();

        return switch (opcode) {
            case 0x01 -> {
                if (payloadLength == 0) {
                    yield false;
                }
                int nameLength = frame.readUnsignedByte();
                if (frame.readableBytes() != nameLength) {
                    yield false;
                }
                byte[] nameBytes = new byte[nameLength];
                frame.readBytes(nameBytes);
                frames.add(new Frame.Hello(new String(nameBytes, StandardCharsets.UTF_8)));
                yield true;
            }
            case 0x02 -> {
                if (payloadLength != 12) {
                    yield false;
                }
                int sequence = frame.readIntLE();
                float directionX = frame.readFloatLE();
                float directionY = frame.readFloatLE();
                if (!Float.isFinite(directionX) || !Float.isFinite(directionY)) {
                    yield false;
                }
                frames.add(new Frame.Move(sequence, directionX, directionY));
                yield true;
            }
            case 0x03 -> {
                if (payloadLength != 4) {
                    yield false;
                }
                frames.add(new Frame.Use(frame.readIntLE()));
                yield true;
            }
            case 0x04 -> {
                if (payloadLength != 5) {
                    yield false;
                }
                frames.add(new Frame.Layer(frame.readIntLE(), frame.readByte()));
                yield true;
            }
            default -> opcode >= 0xA0;
        };
    }
}
