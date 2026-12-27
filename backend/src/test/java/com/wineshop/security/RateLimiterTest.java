package com.wineshop.security;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.wineshop.exception.TooManyRequestsException;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class RateLimiterTest {

    private final AtomicLong now = new AtomicLong(1_000);
    private final RateLimiter limiter = new RateLimiter(now::get);

    @Test
    void blocksAfterTheLimitAndReopensAfterTheWindow() {
        for (int i = 0; i < 3; i++) {
            limiter.hit("a", 3);
        }
        assertThrows(TooManyRequestsException.class, () -> limiter.hit("a", 3));
        assertDoesNotThrow(() -> limiter.hit("b", 3));
        now.addAndGet(15 * 60 * 1000L);
        assertDoesNotThrow(() -> limiter.hit("a", 3));
    }

    @Test
    void resetAndRefundGiveAttemptsBack() {
        limiter.hit("a", 1);
        limiter.refund("a");
        assertDoesNotThrow(() -> limiter.hit("a", 1));
        limiter.reset("a");
        assertDoesNotThrow(() -> limiter.hit("a", 1));
    }
}
