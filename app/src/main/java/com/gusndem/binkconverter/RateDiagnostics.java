package com.gusndem.binkconverter;

/** Pure retry policy and per-pass diagnostics; never changes encoder limits. */
public final class RateDiagnostics {
    private RateDiagnostics() {}
    public static final double TOLERANCE = 0.08;
    public enum Stop { NOT_CONTROLLED, WITHIN_TOLERANCE, MAX_PASSES, VIDEO_BUDGET_TOO_SMALL,
        FLOOR_SATURATED, CEILING_SATURATED, RATE_UNCHANGED, RETRY, RETRY_FAILED }
    public static final class Stats {
        public final long frames, floorFrames, ceilingFrames, payloadBytes, floorBytes, ceilingBytes;
        public final int flags, minQ, maxQ;
        public Stats(long[] v) {
            if (v == null || v.length != 9 || v[0] <= 0 || v[0] > 1000000L || v[3] <= 0 || v[3] > 4294967295L
                    || v[1] < 0 || v[2] < 0 || v[1] > v[0] || v[2] > v[0] - v[1]
                    || v[4] < 0 || v[5] < 0 || v[4] > v[3] || v[5] > v[3] - v[4]
                    || v[6] < 0 || v[6] > 3 || v[7] < 0 || v[8] > 99 || v[7] > v[8])
                throw new IllegalArgumentException("Invalid native rate statistics");
            frames=v[0]; floorFrames=v[1]; ceilingFrames=v[2]; payloadBytes=v[3];
            floorBytes=v[4]; ceilingBytes=v[5]; flags=(int)v[6]; minQ=(int)v[7]; maxQ=(int)v[8];
            int expected=(floorFrames*10>=frames*9 && floorBytes*10>=payloadBytes*9?1:0)
                       | (ceilingFrames*10>=frames*9 && ceilingBytes*10>=payloadBytes*9?2:0);
            if (flags!=expected || (floorFrames>0)!=(minQ==0) || (ceilingFrames>0)!=(maxQ==99)
                    || (floorFrames==0)!=(floorBytes==0) || (ceilingFrames==0)!=(ceilingBytes==0))
                throw new IllegalArgumentException("Inconsistent native rate statistics");
        }
        public double floorPayloadPercent(){return floorBytes * 100.0 / payloadBytes;}
        public double ceilingPayloadPercent(){return ceilingBytes * 100.0 / payloadBytes;}
    }
    public static final class Decision {
        public final Stop reason;
        public final int nextKbps;
        private Decision(Stop reason,int nextKbps){this.reason=reason;this.nextKbps=nextKbps;}
    }
    public static Decision decide(boolean controlled,int pass,double error,double desiredVideoBytes,
                                  long actualVideoBytes,long minContainerBytes,int currentKbps,Stats stats) {
        if (!controlled) return new Decision(Stop.NOT_CONTROLLED,currentKbps);
        if (error<=TOLERANCE) return new Decision(Stop.WITHIN_TOLERANCE,currentKbps);
        if (pass>=2) return new Decision(Stop.MAX_PASSES,currentKbps);
        if (desiredVideoBytes<=minContainerBytes)
            return new Decision(Stop.VIDEO_BUDGET_TOO_SMALL,currentKbps);
        // 90% frame AND payload saturation from native. This is a heuristic,
        // not a mathematical bound across other quality settings or sources.
        if ((stats.flags&1)!=0 && desiredVideoBytes<actualVideoBytes)
            return new Decision(Stop.FLOOR_SATURATED,currentKbps);
        if ((stats.flags&2)!=0 && desiredVideoBytes>actualVideoBytes)
            return new Decision(Stop.CEILING_SATURATED,currentKbps);
        double factor=clamp(Math.pow(clamp(desiredVideoBytes/actualVideoBytes,0.25,4.0),1.5),0.5,2.0);
        int next=(int)clamp(currentKbps*factor,1.0,1000000.0);
        return new Decision(next==currentKbps?Stop.RATE_UNCHANGED:Stop.RETRY,next);
    }
    private static double clamp(double value,double min,double max){return Math.max(min,Math.min(value,max));}
}
