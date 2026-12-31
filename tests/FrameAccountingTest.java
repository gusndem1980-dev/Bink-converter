package com.gusndem.binkconverter;

public final class FrameAccountingTest {
    private static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    public static void main(String[] args) {
        check(FrameAccounting.estimateFrames(14_883_333L, 60) == 893L);
        check(FrameAccounting.estimateFrames(14_683_333L, 60) == 881L);\n        check(FrameAccounting.estimateFrames(14_667_000L, 60) == 880L);
        check(FrameAccounting.estimateFrames(14_883_333L, 30) == 446L);\n        check(FrameAccounting.estimateFrames(14_667_000L, 30) == 440L);
        check(FrameAccounting.estimateFrames(0L, 60) == -1L);
        check(FrameAccounting.estimateFrames(1_000_000L, 0) == -1L);
        check(!FrameAccounting.differsByMoreThanOne(893L, 892L));
        check(FrameAccounting.differsByMoreThanOne(893L, 881L));
        System.out.println("FrameAccountingTest PASS");
    }
}
