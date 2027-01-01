package com.gusndem.binkconverter;

import java.util.Locale;

/** Pure retry policy and per-pass diagnostics; never changes encoder limits. */
public final class RateDiagnostics {
    private RateDiagnostics() {}
    public static final double TOLERANCE = 0.08;
    public enum Stop { NOT_CONTROLLED, WITHIN_TOLERANCE, MAX_PASSES, VIDEO_BUDGET_TOO_SMALL,
        FLOOR_SATURATED, NEAR_FLOOR_SATURATED, EXPERIMENTAL_NEAR_FLOOR, CEILING_SATURATED, RATE_UNCHANGED, SINGLE_PASS_LIMIT, RETRY, RETRY_FAILED }
    public static final class Stats {
        public final long frames, floorFrames, ceilingFrames, payloadBytes, floorBytes, ceilingBytes;
        public final int flags, minQ, maxQ;
        public Stats(long[] v) { this(v,false); }
        public Stats(long[] v,boolean earlyFloor83Enabled) {
            if (v == null || v.length != 9 || v[0] <= 0 || v[0] > 1000000L || v[3] <= 0 || v[3] > 4294967295L
                    || v[1] < 0 || v[2] < 0 || v[1] > v[0] || v[2] > v[0] - v[1]
                    || v[4] < 0 || v[5] < 0 || v[4] > v[3] || v[5] > v[3] - v[4]
                    || v[6] < 0 || v[6] > 15 || v[7] < 0 || v[8] > 99 || v[7] > v[8])
                throw new IllegalArgumentException("Invalid native rate statistics");
            frames=v[0]; floorFrames=v[1]; ceilingFrames=v[2]; payloadBytes=v[3];
            floorBytes=v[4]; ceilingBytes=v[5]; flags=(int)v[6]; minQ=(int)v[7]; maxQ=(int)v[8];
            int floorFlag=(floorFrames*10>=frames*9 && floorBytes*10>=payloadBytes*9)?1:0;
            int nearFloorFlag=floorFlag==0 && floorFrames*5>=frames*4 && floorBytes*100>=payloadBytes*85?4:0;
            int earlyFloorFlag=earlyFloor83Enabled && floorFlag==0 && nearFloorFlag==0
                    && floorFrames*5>=frames*4 && floorBytes*100>=payloadBytes*83?8:0;
            int expected=floorFlag | nearFloorFlag | earlyFloorFlag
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
    public static int passLimit(boolean controlled,boolean singlePass) {
        return controlled && !singlePass ? 2 : 1;
    }
    public static Decision decide(boolean controlled,int pass,double error,double desiredVideoBytes,
                                  long actualVideoBytes,long minContainerBytes,int currentKbps,Stats stats) {
        return decide(controlled,false,false,pass,error,desiredVideoBytes,actualVideoBytes,minContainerBytes,currentKbps,stats);
    }
    public static Decision decide(boolean controlled,boolean singlePass,int pass,double error,double desiredVideoBytes,
                                  long actualVideoBytes,long minContainerBytes,int currentKbps,Stats stats) {
        return decide(controlled,singlePass,false,pass,error,desiredVideoBytes,actualVideoBytes,minContainerBytes,currentKbps,stats);
    }
    public static Decision decide(boolean controlled,boolean singlePass,boolean earlyFloor83Enabled,int pass,double error,double desiredVideoBytes,
                                  long actualVideoBytes,long minContainerBytes,int currentKbps,Stats stats) {
        if (!controlled) return new Decision(Stop.NOT_CONTROLLED,currentKbps);
        if (error<=TOLERANCE) return new Decision(Stop.WITHIN_TOLERANCE,currentKbps);
        if (singlePass) return new Decision(Stop.SINGLE_PASS_LIMIT,currentKbps);
        if (pass>=passLimit(controlled,false)) return new Decision(Stop.MAX_PASSES,currentKbps);
        if (desiredVideoBytes<=minContainerBytes)
            return new Decision(Stop.VIDEO_BUDGET_TOO_SMALL,currentKbps);
        // 90% frame AND payload saturation from native. This is a heuristic,
        // not a mathematical bound across other quality settings or sources.
        if ((stats.flags&1)!=0 && desiredVideoBytes<actualVideoBytes)
            return new Decision(Stop.FLOOR_SATURATED,currentKbps);
        if ((stats.flags&4)!=0 && desiredVideoBytes<actualVideoBytes)
            return new Decision(Stop.NEAR_FLOOR_SATURATED,currentKbps);
        if (earlyFloor83Enabled && (stats.flags&8)!=0 && desiredVideoBytes<actualVideoBytes)
            return new Decision(Stop.EXPERIMENTAL_NEAR_FLOOR,currentKbps);
        if ((stats.flags&2)!=0 && desiredVideoBytes>actualVideoBytes)
            return new Decision(Stop.CEILING_SATURATED,currentKbps);
        double factor=clamp(Math.pow(clamp(desiredVideoBytes/actualVideoBytes,0.25,4.0),1.5),0.5,2.0);
        int next=(int)clamp(currentKbps*factor,1.0,1000000.0);
        return new Decision(next==currentKbps?Stop.RATE_UNCHANGED:Stop.RETRY,next);
    }
    /** Small immutable summary. Full frame/plane CSV still belongs to the selected pass. */
    public static final class PassRecord {
        public final int pass, requestedKbps;
        public final boolean completed, controlled;
        public final long videoBytes, outputBytes, metricBytes, videoMs, audioMs, elapsedMs;
        public final double targetBytes, desiredVideoBytes, deviationPct;
        public final Stats stats;
        public final Stop reason;
        public final int nextKbps;
        private PassRecord(int pass,boolean completed,boolean controlled,int requestedKbps,
                           long videoBytes,long outputBytes,long metricBytes,double targetBytes,
                           double desiredVideoBytes,long videoMs,long audioMs,long elapsedMs,
                           Stats stats,Stop reason,int nextKbps) {
            this.pass=pass;this.completed=completed;this.controlled=controlled;this.requestedKbps=requestedKbps;
            this.videoBytes=videoBytes;this.outputBytes=outputBytes;this.metricBytes=metricBytes;this.targetBytes=targetBytes;
            this.desiredVideoBytes=desiredVideoBytes;this.videoMs=videoMs;this.audioMs=audioMs;this.elapsedMs=elapsedMs;
            this.stats=stats;this.reason=reason;this.nextKbps=nextKbps;
            this.deviationPct=completed&&controlled?100.0*(metricBytes/targetBytes-1.0):Double.NaN;
        }
        public static PassRecord complete(int pass,boolean controlled,int requestedKbps,long videoBytes,long outputBytes,
                                          long metricBytes,double targetBytes,double desiredVideoBytes,long videoMs,
                                          long audioMs,long elapsedMs,Stats stats,Decision decision) {
            if(pass<1||pass>2||videoBytes<=0||outputBytes<videoBytes||videoMs<0||audioMs<0||elapsedMs<0
                    ||(controlled&&(stats==null||requestedKbps<1||!Double.isFinite(targetBytes)||targetBytes<=0
                    ||!Double.isFinite(desiredVideoBytes)||(metricBytes!=videoBytes&&metricBytes!=outputBytes))))
                throw new IllegalArgumentException("Invalid completed pass data");
            return new PassRecord(pass,true,controlled,requestedKbps,videoBytes,outputBytes,metricBytes,targetBytes,
                desiredVideoBytes,videoMs,audioMs,elapsedMs,stats,decision.reason,decision.nextKbps);
        }
        public static PassRecord failed(int pass,int requestedKbps,long elapsedMs) {
            // A failed retry has no completed output. Do not fabricate sizes or q stats.
            return new PassRecord(pass,false,true,requestedKbps,0,0,0,0,0,0,0,elapsedMs,
                null,Stop.RETRY_FAILED,requestedKbps);
        }
        private String key(String field,Object value) {return "# pass_"+pass+"_"+field+"="+value+"\n";}
        private String reasonName(){return reason.name().toLowerCase(Locale.US);}
        public String footer(int selectedPass) {
            StringBuilder b=new StringBuilder();
            b.append(key("status",completed?"completed":"failed")).append(key("selected",completed&&pass==selectedPass))
                .append(key("requested_video_kbps",requestedKbps)).append(key("elapsed_ms",elapsedMs))
                .append(key("decision",reasonName()));
            if(!completed)return b.toString();
            b.append(key("video_bytes",videoBytes)).append(key("output_bytes",outputBytes))
                .append(key("mux_overhead_bytes",outputBytes-videoBytes)).append(key("native_video_ms",videoMs))
                .append(key("native_audio_mux_ms",audioMs));
            if(controlled) {
                b.append(key("target_metric_bytes",targetBytes)).append(key("actual_metric_bytes",metricBytes))
                    .append(key("deviation_pct",deviationPct)).append(key("desired_video_bytes_after_mux",desiredVideoBytes))
                    .append(key("rate_frames",stats.frames)).append(key("rate_floor_frames",stats.floorFrames))
                    .append(key("rate_ceiling_frames",stats.ceilingFrames)).append(key("rate_payload_bytes",stats.payloadBytes))
                    .append(key("rate_floor_payload_bytes",stats.floorBytes)).append(key("rate_ceiling_payload_bytes",stats.ceilingBytes))
                    .append(key("rate_flags",stats.flags)).append(key("rate_q_min",stats.minQ)).append(key("rate_q_max",stats.maxQ));
                if(reason==Stop.RETRY)b.append(key("next_video_kbps",nextKbps));
            }
            return b.toString();
        }
        public String summary(int selectedPass,double seconds) {
            long s=elapsedMs/1000;
            if(!completed)return String.format(Locale.US,"\nPass %d: failed | %d:%02d",pass,s/60,s%60);
            if(!controlled)return "";
            return String.format(Locale.US,"\nPass %d%s: %d -> %.0f kbps | %.2f MB | %+.1f%% | %d:%02d | q0 %d/%d",
                pass,pass==selectedPass?" (selected)":"",requestedKbps,videoBytes*8.0/seconds/1000,
                outputBytes/1000000.0,deviationPct,s/60,s%60,stats.floorFrames,stats.frames);
        }
    }
    private static double clamp(double value,double min,double max){return Math.max(min,Math.min(value,max));}
}
