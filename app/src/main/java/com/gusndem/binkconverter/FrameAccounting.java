package com.gusndem.binkconverter;

/** Duration-based frame estimates for diagnostics only; not a substitute for decoded counts. */
public final class FrameAccounting {
    private FrameAccounting() {}
    public static long estimateFrames(long durationUs, int fps) {
        if (durationUs <= 0 || fps < 1 || fps > 60) return -1L;
        return (durationUs * fps + 999_999L) / 1_000_000L;
    }
    public static boolean differsByMoreThanOne(long expected, long actual) {
        return expected > 0 && actual >= 0 && Math.abs(expected - actual) > 1L;
    }
}
