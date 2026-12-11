package com.dglynch.frogmountain.shared.network;

import java.util.List;

public sealed interface Frame {
    record Hello(String name) implements Frame {
        public static final byte OPCODE = 0x01;
    }

    record Move(int sequence, float directionX, float directionY) implements Frame {
        public static final byte OPCODE = 0x02;
    }

    record Use(int sequence) implements Frame {
        public static final byte OPCODE = 0x03;
    }

    record Layer(int sequence, byte layer) implements Frame {
        public static final byte OPCODE = 0x04;
    }

    record Welcome(int id, int tick, float x, float y, String name) implements Frame {
        public static final byte OPCODE = (byte) 0x81;
    }

    record State(int tick, List<PlayerPosition> playerPositions) implements Frame {
        public static final byte OPCODE = (byte) 0x82;

        record PlayerPosition(int playerId, float x, float y, byte flags) {}
    }

    record Leave(int tick, List<Integer> playerIds) implements Frame {
        public static final byte OPCODE = (byte) 0x83;
    }

    record Info(int id, String name) implements Frame {
        public static final byte OPCODE = (byte) 0x84;
    }

    record Result(int sequence, short outcome, long balance) implements Frame {
        public static final byte OPCODE = (byte) 0x85;
    }

    record Hotspot(int tick, float x, float y, float radius) implements Frame {
        public static final byte OPCODE = (byte) 0x86;
    }

    record TickEnd(int tick, int lastMoveSequence, float x, float y, byte flags, byte layer) implements Frame {
        public static final byte OPCODE = (byte) 0x87;
    }

    record Reject(byte opcode, byte reason) implements Frame {
        public static final byte OPCODE = (byte) 0x88;
    }
}
