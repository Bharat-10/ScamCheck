package com.scamcheck.limit;

import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/** Allows a fixed number of calls per key in each minute. Kept in memory, so it resets on restart. */
public class RateLimiter {

    private final int perMinute;
    private final LongSupplier clock;
    private final Map<String, Integer> used = new HashMap<>();
    private long minute;

    public RateLimiter(int perMinute) {
        this(perMinute, System::currentTimeMillis);
    }

    RateLimiter(int perMinute, LongSupplier clock) {
        this.perMinute = perMinute;
        this.clock = clock;
    }

    public synchronized boolean allow(String key) {
        long now = clock.getAsLong() / 60_000;
        if (now != minute) {
            minute = now;
            used.clear();
        }
        return used.merge(key, 1, Integer::sum) <= perMinute;
    }
}
