package com.dglynch.frogmountain.server;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SipHash13Test {
    private static final long[] REFERENCE_VECTORS = {
        0xabac0158050fc4dcL,
        0xc9f49bf37d57ca93L,
        0x82cb9b024dc7d44dL,
        0x8bf80ab8e7ddf7fbL,
        0xcf75576088d38328L,
        0xdef9d52f49533b67L,
        0xc50d2b50c59f22a7L,
        0xd3927d989bb11140L,
        0x369095118d299a8eL,
        0x25a48eb36c063de4L,
        0x79de85ee92ff097fL,
        0x70c118c1f94dc352L,
        0x78a384b157b4d9a2L,
        0x306f760c1229ffa7L,
        0x605aa111c0f95d34L,
        0xd320d86d2a519956L
    };

    @Test
    void matchesSipHash13ReferenceVectorsForEveryShortTailLength() {
        var hasher = new SipHash13(0x0706050403020100L, 0x0f0e0d0c0b0a0908L);
        for (int length = 0; length < REFERENCE_VECTORS.length; length++) {
            assertVector(hasher, length, REFERENCE_VECTORS[length]);
        }
    }

    @Test
    void matchesReferenceVectorsAcrossMultipleFullBlocks() {
        var hasher = new SipHash13(0x0706050403020100L, 0x0f0e0d0c0b0a0908L);
        assertVector(hasher, 16, 0xcc4fdd1a7d908b66L);
        assertVector(hasher, 23, 0x525a0e7fdae6c123L);
        assertVector(hasher, 24, 0xf464aeb267349c8cL);
        assertVector(hasher, 31, 0x2370dd1f8c21d1bcL);
        assertVector(hasher, 32, 0x81157b6c16a7b60dL);
        assertVector(hasher, 35, 0xcea1a3bebf186b91L);
        assertVector(hasher, 63, 0x9d199062b7bbb3a8L);
    }

    private static void assertVector(SipHash13 hasher, int length, long expected) {
        byte[] message = new byte[length];
        for (int i = 0; i < length; i++) {
            message[i] = (byte) i;
        }
        assertEquals(expected, hasher.hash(message), "message length " + length);
    }
}
