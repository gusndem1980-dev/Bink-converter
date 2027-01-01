package com.gusndem.binkconverter;

/** Nearest-frame duration estimates; container durations can be rounded by a fraction of a frame. */
public final class FrameAccounting {
    private FrameAccounting() {}
    public static long estimateFrames(long durationUs, int fps) {
        if (durationUs <= 0 || fps < 1 || fps > 60) return -1L;
        return (durationUs * fps + 500_000L) / 1_000_000L;
    }
    public static boolean differsByMoreThanOne(long expected, long actual) {
        return expected > 0 && actual >= 0 && Math.abs(expected - actual) > 1L;
    }
}
