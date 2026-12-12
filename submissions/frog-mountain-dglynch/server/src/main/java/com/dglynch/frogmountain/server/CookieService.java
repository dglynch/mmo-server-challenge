package com.dglynch.frogmountain.server;

import java.net.InetSocketAddress;
import java.security.SecureRandom;

final class CookieService {
    private static final long DEFAULT_BUCKET_MILLIS = 5_000;

    private final long key0;
    private final long key1;
    private final long bucketMillis;
    private final ThreadLocal<SipHash13> hashers;

    CookieService() {
        this(randomSecret(), DEFAULT_BUCKET_MILLIS);
    }

    CookieService(byte[] secret, long bucketMillis) {
        if (secret.length != 16) {
            throw new IllegalArgumentException("SipHash key must be exactly 16 bytes");
        }
        if (bucketMillis <= 0) {
            throw new IllegalArgumentException("bucketMillis must be positive");
        }
        this.key0 = readLongLE(secret, 0);
        this.key1 = readLongLE(secret, Long.BYTES);
        this.bucketMillis = bucketMillis;
        this.hashers = ThreadLocal.withInitial(() -> new SipHash13(key0, key1));
    }

    long create(InetSocketAddress remote, long nonce, long nowMillis) {
        var bucket = Math.floorDiv(nowMillis, bucketMillis);
        var address = remote.getAddress();
        if (address == null) {
            throw new IllegalArgumentException("Remote address must be resolved");
        }
        var hasher = hashers.get();
        var addressBytes = address.getAddress();
        return hasher.hashAddress(addressBytes, remote.getPort(), nonce, bucket);
    }

    boolean isValid(InetSocketAddress remote, long nonce, long candidate, long nowMillis) {
        var bucket = Math.floorDiv(nowMillis, bucketMillis);
        var address = remote.getAddress();
        if (address == null) {
            throw new IllegalArgumentException("Remote address must be resolved");
        }
        var hasher = hashers.get();
        var addressBytes = address.getAddress();
        var current = hasher.hashAddress(addressBytes, remote.getPort(), nonce, bucket);
        if (candidate == current) {
            return true;
        } else if (bucket == 0) {
            return false;
        } else {
            long previous = hasher.hashAddress(addressBytes, remote.getPort(), nonce, bucket - 1);
            return candidate == previous;
        }
    }

    private static long readLongLE(byte[] bytes, int offset) {
        var value = 0L;
        for (var i = 0; i < Long.BYTES; i++) {
            value |= (bytes[offset + i] & 0xFFL) << (i * Byte.SIZE);
        }
        return value;
    }

    private static byte[] randomSecret() {
        var secret = new byte[16];
        new SecureRandom().nextBytes(secret);
        return secret;
    }
}
