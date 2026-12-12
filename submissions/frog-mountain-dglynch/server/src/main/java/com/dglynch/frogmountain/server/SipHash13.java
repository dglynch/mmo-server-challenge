package com.dglynch.frogmountain.server;

final class SipHash13 {
    private final long key0;
    private final long key1;
    private long v0;
    private long v1;
    private long v2;
    private long v3;
    private long length;
    private long tail;
    private int tailBytes;

    SipHash13(long key0, long key1) {
        this.key0 = key0;
        this.key1 = key1;
    }

    long hashAddress(byte[] address, int port, long nonce, long bucket) {
        reset();
        // Encode address length, address bytes, network-order port, and little-endian nonce and bucket.
        writeByte(address.length);
        for (byte value : address) {
            writeByte(value);
        }
        writeByte(port >>> Byte.SIZE);
        writeByte(port);
        writeLongLE(nonce);
        writeLongLE(bucket);
        return finish();
    }

    long hash(byte[] message) {
        reset();
        for (byte value : message) {
            writeByte(value);
        }
        return finish();
    }

    private void reset() {
        v0 = key0 ^ 0x736f6d6570736575L;
        v1 = key1 ^ 0x646f72616e646f6dL;
        v2 = key0 ^ 0x6c7967656e657261L;
        v3 = key1 ^ 0x7465646279746573L;
        length = 0;
        tail = 0;
        tailBytes = 0;
    }

    private void writeLongLE(long value) {
        for (int i = 0; i < Long.BYTES; i++) {
            writeByte((int) (value >>> (i * Byte.SIZE)));
        }
    }

    private void writeByte(int value) {
        tail |= (value & 0xffL) << (tailBytes * Byte.SIZE);
        tailBytes++;
        length++;
        if (tailBytes == Long.BYTES) {
            compress(tail);
            tail = 0;
            tailBytes = 0;
        }
    }

    private long finish() {
        long finalBlock = ((length & 0xffL) << 56) | tail;
        compress(finalBlock);
        v2 ^= 0xff;
        round();
        round();
        round();
        return v0 ^ v1 ^ v2 ^ v3;
    }

    private void compress(long message) {
        v3 ^= message;
        round();
        v0 ^= message;
    }

    private void round() {
        v0 += v1;
        v2 += v3;
        v1 = Long.rotateLeft(v1, 13);
        v1 ^= v0;
        v3 = Long.rotateLeft(v3, 16);
        v3 ^= v2;
        v0 = Long.rotateLeft(v0, 32);
        v2 += v1;
        v0 += v3;
        v1 = Long.rotateLeft(v1, 17);
        v1 ^= v2;
        v3 = Long.rotateLeft(v3, 21);
        v3 ^= v0;
        v2 = Long.rotateLeft(v2, 32);
    }
}
