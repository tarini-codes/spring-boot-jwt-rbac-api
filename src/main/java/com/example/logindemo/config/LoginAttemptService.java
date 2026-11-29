package com.example.logindemo.config;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class LoginAttemptService {

    private static final int MAX_ATTEMPTS = 5;
    private static final long LOCK_DURATION_MS = 5 * 60 * 1000L;     // 5 minute lock
    private static final long ATTEMPT_WINDOW_MS = 15 * 60 * 1000L;

    private static class Attempt {
        volatile int count;
        volatile long windowStart;
        volatile long lockedUntil;
    }

    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    public void loginFailed(String username) {
        long now = System.currentTimeMillis();


        attempts.compute(username, (key, attempt) -> {
            boolean expired = attempt == null
                    || now - attempt.windowStart > ATTEMPT_WINDOW_MS
                    || (attempt.lockedUntil != 0 && now > attempt.lockedUntil);

            if (expired) {
                attempt = new Attempt();
                attempt.windowStart = now;
            }

            attempt.count++;
            if (attempt.count >= MAX_ATTEMPTS) {
                attempt.lockedUntil = now + LOCK_DURATION_MS;
            }
            return attempt;
        });
    }

    public void loginSucceeded(String username) {
        attempts.remove(username);
    }

    public boolean isBlocked(String username) {
        Attempt attempt = attempts.get(username);

        if (attempt == null || attempt.lockedUntil == 0) {
            return false;
        }

        if (System.currentTimeMillis() > attempt.lockedUntil) {
            attempts.remove(username, attempt); // lock khatam, safai
            return false;
        }

        return true;
    }
}