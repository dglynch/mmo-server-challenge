package com.dglynch.frogmountain.shared.network;

import java.util.HexFormat;
import java.util.List;

public sealed interface Datagram {
    final class Constants {
        private static final HexFormat HEX_FORMAT = HexFormat.of().withUpperCase();

        private Constants() {
            throw new AssertionError();
        }
    }

    record Hello(long nonce) implements Datagram {
        public static final byte KIND = 1;

        @Override
        public String toString() {
            return "Hello[" + Constants.HEX_FORMAT.toHexDigits(nonce) + "]";
        }
    }

    record Challenge(long nonce, long cookie) implements Datagram {
        public static final byte KIND = 2;

        @Override
        public String toString() {
            return "Challenge[" + Constants.HEX_FORMAT.toHexDigits(nonce) + ","
                    + Constants.HEX_FORMAT.toHexDigits(cookie) + "]";
        }
    }

    record Connect(long nonce, long cookie) implements Datagram {
        public static final byte KIND = 3;

        @Override
        public String toString() {
            return "Connect[" + Constants.HEX_FORMAT.toHexDigits(nonce) + "," + Constants.HEX_FORMAT.toHexDigits(cookie)
                    + "]";
        }
    }

    record Accept(long nonce, int session) implements Datagram {
        public static final byte KIND = 4;

        @Override
        public String toString() {
            return "Accept[" + Constants.HEX_FORMAT.toHexDigits(nonce) + "," + Constants.HEX_FORMAT.toHexDigits(session)
                    + "]";
        }
    }

    record Data(
            int session,
            int ack,
            int tick,
            int reliableNext,
            byte segment,
            byte segmentCount,
            List<ReliableMessage> reliableMessages,
            List<Frame> unreliableFrames)
            implements Datagram {
        public record ReliableMessage(int sequence, List<Frame> frames) {}

        public static final byte KIND = 5;

        @Override
        public String toString() {
            return "Data[session=" + Constants.HEX_FORMAT.toHexDigits(session)
                    + ",ack=" + Integer.toUnsignedString(ack)
                    + ",tick=" + Integer.toUnsignedString(tick)
                    + ",reliableNext=" + Integer.toUnsignedString(reliableNext)
                    + ",segment=" + Byte.toUnsignedInt(segment)
                    + ",segmentCount=" + Byte.toUnsignedInt(segmentCount)
                    + "]";
        }
    }

    record Bye(int session) implements Datagram {
        public static final byte KIND = 6;

        @Override
        public String toString() {
            return "Bye[" + Constants.HEX_FORMAT.toHexDigits(session) + "]";
        }
    }
}
