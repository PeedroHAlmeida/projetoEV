/*
 * SteVe - SteckdosenVerwaltung - https://github.com/steve-community/steve
 * Copyright (C) 2013-2026 SteVe Community Team
 * All Rights Reserved.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package de.rwth.idsg.steve.identity;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Thread-safe bounded sliding-window rate limiter with periodic stale-bucket eviction (C-03 / AF-012).
 */
public class InMemoryRateLimiter {

    public static final int DEFAULT_MAX_KEYS = 50_000;
    private static final int CLEANUP_INTERVAL = 256;

    private final int maxAttempts;
    private final Duration window;
    private final Clock clock;
    private final int maxKeys;
    private final ConcurrentHashMap<String, Deque<Instant>> attemptsByKey = new ConcurrentHashMap<>();
    private final AtomicInteger calls = new AtomicInteger(0);

    public InMemoryRateLimiter(int maxAttempts, Duration window, Clock clock) {
        this(maxAttempts, window, clock, DEFAULT_MAX_KEYS);
    }

    public InMemoryRateLimiter(int maxAttempts, Duration window, Clock clock, int maxKeys) {
        this.maxAttempts = maxAttempts;
        this.window = window;
        this.clock = clock;
        this.maxKeys = Math.max(100, maxKeys);
    }

    public boolean tryAcquire(String key) {
        if (key == null || key.isBlank()) {
            return true;
        }
        Instant now = clock.instant();
        Instant cutoff = now.minus(window);
        if ((calls.incrementAndGet() % CLEANUP_INTERVAL) == 0 || attemptsByKey.size() > maxKeys) {
            evictExpired(cutoff);
        }
        if (attemptsByKey.size() >= maxKeys && !attemptsByKey.containsKey(key)) {
            return false;
        }
        Deque<Instant> bucket = attemptsByKey.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (bucket) {
            while (!bucket.isEmpty() && bucket.peekFirst().isBefore(cutoff)) {
                bucket.pollFirst();
            }
            if (bucket.size() >= maxAttempts) {
                return false;
            }
            bucket.addLast(now);
            return true;
        }
    }

    public void reset(String key) {
        if (key != null) {
            attemptsByKey.remove(key);
        }
    }

    public int trackedKeyCount() {
        return attemptsByKey.size();
    }

    private void evictExpired(Instant cutoff) {
        attemptsByKey.forEach((k, bucket) -> {
            synchronized (bucket) {
                while (!bucket.isEmpty() && bucket.peekFirst().isBefore(cutoff)) {
                    bucket.pollFirst();
                }
                if (bucket.isEmpty()) {
                    attemptsByKey.remove(k, bucket);
                }
            }
        });
    }
}
