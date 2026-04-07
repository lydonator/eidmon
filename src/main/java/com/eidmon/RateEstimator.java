package com.eidmon;

public class RateEstimator {

    private long totalEntities = 0;
    private long windowStartTime = 0;
    private long windowStartEntities = 0;
    private double cachedRate = 0;

    // Recalculate rate every second
    private static final long RATE_WINDOW_NS = 1_000_000_000L;

    public void record(int delta) {
        long now = System.nanoTime();
        if (windowStartTime == 0) {
            windowStartTime = now;
            windowStartEntities = 0;
        }

        totalEntities += delta;

        long elapsed = now - windowStartTime;
        if (elapsed >= RATE_WINDOW_NS) {
            long entitiesInWindow = totalEntities - windowStartEntities;
            cachedRate = (double) entitiesInWindow / elapsed * 1_000_000_000.0;
            windowStartTime = now;
            windowStartEntities = totalEntities;
        }
    }

    public double perSecond() {
        return cachedRate;
    }

    public void reset() {
        totalEntities = 0;
        windowStartTime = 0;
        windowStartEntities = 0;
        cachedRate = 0;
    }
}
