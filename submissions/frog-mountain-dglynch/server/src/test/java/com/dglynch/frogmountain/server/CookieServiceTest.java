package com.dglynch.frogmountain.server;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.InetSocketAddress;
import org.junit.jupiter.api.Test;

class CookieServiceTest {
    private static final byte[] SECRET = {7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7};
    private static final long BUCKET_MILLIS = 5_000;
    private static final long NONCE = 0x0102_0304_0506_0708L;
    private static final InetSocketAddress REMOTE = new InetSocketAddress("127.0.0.1", 7001);

    private final CookieService cookieService = new CookieService(SECRET, BUCKET_MILLIS);
    private final long cookie = cookieService.create(REMOTE, NONCE, 10_000);

    @Test
    void cookiesBindToAddressPortAndNonceAndAllowOnlyAdjacentBuckets() {
        assertThat(cookieService.isValid(REMOTE, NONCE, cookie, 9_999)).isEqualTo(false);
        assertThat(cookieService.isValid(REMOTE, NONCE, cookie, 10_000)).isEqualTo(true);
        assertThat(cookieService.isValid(REMOTE, NONCE, cookie, 14_999)).isEqualTo(true);
        assertThat(cookieService.isValid(REMOTE, NONCE, cookie, 15_000)).isEqualTo(true);
        assertThat(cookieService.isValid(REMOTE, NONCE, cookie, 19_999)).isEqualTo(true);
        assertThat(cookieService.isValid(REMOTE, NONCE, cookie, 20_000)).isEqualTo(false);
        assertThat(cookieService.isValid(new InetSocketAddress("127.0.0.1", 7002), NONCE, cookie, 10_000))
                .isEqualTo(false);
        assertThat(cookieService.isValid(REMOTE, NONCE + 1, cookie, 10_000)).isEqualTo(false);
        assertThat(cookieService.isValid(REMOTE, NONCE, cookie ^ 1L, 10_000)).isEqualTo(false);
        assertThat(cookieService.isValid(REMOTE, NONCE, cookie ^ Long.MIN_VALUE, 10_000))
                .isEqualTo(false);
    }

    @Test
    void repeatedConnectRemainsIdempotentAfterTheCookieWindow() {
        var sessions = new SessionRegistry(cookieService, new WelcomeFactory());

        var firstAccept = sessions.connect(REMOTE, NONCE, cookie, 10_000);
        assertThat(firstAccept).isNotNull();

        var retryAccept = sessions.connect(REMOTE, NONCE, cookie, 60_000);
        assertThat(retryAccept).isNotNull();

        assertThat(retryAccept.session()).isEqualTo(firstAccept.session());
        assertThat(sessions.size()).isEqualTo(1);
    }

    @Test
    void cookieHashingIsSafeAcrossThreads() {
        var distinctCount = java.util.stream.IntStream.range(0, 64)
                .parallel()
                .mapToLong(_ -> cookieService.create(REMOTE, NONCE, 10_000))
                .distinct()
                .count();

        assertThat(distinctCount).isEqualTo(1);
    }
}
