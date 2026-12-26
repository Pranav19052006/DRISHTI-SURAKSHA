package com.drishtisuraksha.backend.security;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight in-memory sliding-window rate limiter for login attempts.
 * Blocks brute-force bursts without exposing sensitive details.
 */
@Service
public class LoginRateLimiter {

    private static final int MAX_ATTEMPTS = 5;
    private static final long WINDOW_SECONDS = 60;

    private static class AttemptWindow {
        int count;
        Instant windowStart;
    }

    private final Map<String, AttemptWindow> attempts = new ConcurrentHashMap<>();

    public boolean isBlocked(String key) {
        if (key == null) return false;
        AttemptWindow w = attempts.get(key.toLowerCase());
        if (w == null) return false;
        if (Instant.now().isAfter(w.windowStart.plusSeconds(WINDOW_SECONDS))) {
            attempts.remove(key.toLowerCase());
            return false;
        }
        return w.count >= MAX_ATTEMPTS;
    }

    public void recordFailure(String key) {
        if (key == null) return;
        String k = key.toLowerCase();
        Instant now = Instant.now();
        attempts.compute(k, (ignored, existing) -> {
            if (existing == null || now.isAfter(existing.windowStart.plusSeconds(WINDOW_SECONDS))) {
                AttemptWindow w = new AttemptWindow();
                w.count = 1;
                w.windowStart = now;
                return w;
            }
            existing.count++;
            return existing;
        });
    }

    public void reset(String key) {
        if (key != null) {
            attempts.remove(key.toLowerCase());
        }
    }
}
