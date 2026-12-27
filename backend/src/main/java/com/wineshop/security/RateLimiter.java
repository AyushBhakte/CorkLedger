package com.wineshop.security;

import com.wineshop.exception.TooManyRequestsException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Fixed-window attempt counter kept in memory. It is per server instance:
 * if the app is ever run as several instances, move this to a shared store.
 */
@Component
public class RateLimiter {

    private static final long WINDOW_MS = 15 * 60 * 1000L;
    private static final int PURGE_ABOVE = 10_000;

    private record Window(long resetAt, int attempts) {
    }

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final LongSupplier clock;

    @Autowired
    public RateLimiter() {
        this(System::currentTimeMillis);
    }

    RateLimiter(LongSupplier clock) {
        this.clock = clock;
    }

    /** Counts one attempt and throws once more than {@code limit} were made in the window. */
    public void hit(String key, int limit) {
        long now = clock.getAsLong();
        if (windows.size() > PURGE_ABOVE) {
            windows.values().removeIf(w -> w.resetAt() <= now);
        }
        Window window = windows.compute(key, (k, w) ->
                w == null || w.resetAt() <= now
                        ? new Window(now + WINDOW_MS, 1)
                        : new Window(w.resetAt(), w.attempts() + 1));
        if (window.attempts() > limit) {
            throw new TooManyRequestsException((window.resetAt() - now) / 1000);
        }
    }

    /** Gives back one attempt, used after a successful request. */
    public void refund(String key) {
        windows.computeIfPresent(key, (k, w) ->
                w.attempts() <= 1 ? null : new Window(w.resetAt(), w.attempts() - 1));
    }

    public void reset(String key) {
        windows.remove(key);
    }
}
