package com.sistemahotelero.service;

import java.util.LinkedHashMap;
import java.util.Map;

/** Process-local cooldown after repeated failed sign-in attempts for the same account name. */
final class LoginAttemptGuard {
    private static final int MAX_FAILURES = 5;
    private static final long COOLDOWN_NANOS = 30_000_000_000L;
    private static final long FAILURE_WINDOW_NANOS = 900_000_000_000L;
    private static final Map<String, State> STATES = new LinkedHashMap<>(128, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, State> eldest) { return size() > 5_000; }
    };

    private static final class State {
        private int failures;
        private long blockedUntil;
        private long lastFailure;
    }

    private LoginAttemptGuard() {}

    static synchronized int secondsRemaining(String username) {
        String key = key(username);
        State state = STATES.get(key);
        if (state == null) return 0;
        long now = System.nanoTime();
        long remaining = state.blockedUntil - now;
        if (remaining > 0) return (int) Math.max(1, (remaining + 999_999_999L) / 1_000_000_000L);
        if (state.blockedUntil != 0 || now - state.lastFailure > FAILURE_WINDOW_NANOS) STATES.remove(key);
        return 0;
    }

    static synchronized void failed(String username) {
        String key = key(username);
        long now = System.nanoTime();
        State state = STATES.computeIfAbsent(key, ignored -> new State());
        if ((state.blockedUntil != 0 && state.blockedUntil <= now)
                || now - state.lastFailure > FAILURE_WINDOW_NANOS) {
            state.blockedUntil = 0;
            state.failures = 0;
        }
        state.lastFailure = now;
        state.failures++;
        if (state.failures >= MAX_FAILURES) {
            state.failures = 0;
            state.blockedUntil = now + COOLDOWN_NANOS;
        }
    }

    static synchronized void succeeded(String username) {
        STATES.remove(key(username));
    }

    private static String key(String username) {
        return username.toLowerCase(java.util.Locale.ROOT);
    }
}
