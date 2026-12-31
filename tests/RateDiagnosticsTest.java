package com.gusndem.binkconverter;

public class RateDiagnosticsTest {
    private static void check(boolean value){if(!value)throw new AssertionError();}
    private static RateDiagnostics.Stats stats(long floor,long ceiling,long floorBytes,long ceilingBytes,int flags,int min,int max){
        return new RateDiagnostics.Stats(new long[]{100,floor,ceiling,10000,floorBytes,ceilingBytes,flags,min,max});
    }
    private static RateDiagnostics.Decision decide(int pass,double error,double target,long actual,int kbps,RateDiagnostics.Stats s){
        return RateDiagnostics.decide(true,pass,error,target,1000L+actual,1000,kbps,s);
    }
    public static void main(String[] args){
        final RateDiagnostics.Stats floor=stats(100,0,10000,0,1,0,0);
        final RateDiagnostics.Stats ceiling=stats(0,100,0,10000,2,99,99);
        final RateDiagnostics.Stats mixed=stats(79,1,8400,100,0,0,99);
        check(floor.floorPayloadPercent()==100.0 && ceiling.ceilingPayloadPercent()==100.0);
        check(stats(90,0,9000,0,1,0,98).flags==1);
        check(stats(90,0,8499,0,0,0,98).flags==0);
        check(stats(79,0,9000,0,0,0,98).flags==0);
        final RateDiagnostics.Stats earlyCandidate=new RateDiagnostics.Stats(new long[]{100,82,0,10000,8400,0,8,0,70},true);
        check(earlyCandidate.flags==8);
        check(new RateDiagnostics.Stats(new long[]{100,80,0,10000,8300,0,8,0,70},true).flags==8);
        try {new RateDiagnostics.Stats(new long[]{100,80,0,10000,8299,0,8,0,70},true);throw new AssertionError();} catch(IllegalArgumentException expected){}
        try {new RateDiagnostics.Stats(new long[]{100,82,0,10000,8400,0,8,0,70});throw new AssertionError();} catch(IllegalArgumentException expected){}
        final RateDiagnostics.Stats nearFloor=stats(80,0,8500,0,4,0,56);
        check(nearFloor.flags==4);
        check(stats(80,0,8499,0,0,0,56).flags==0);
        check(stats(79,0,8500,0,0,0,56).flags==0);
        try {stats(80,0,8500,0,0,0,56);throw new AssertionError();} catch(IllegalArgumentException expected){}
        try {stats(90,0,9000,0,0,0,98);throw new AssertionError();} catch(IllegalArgumentException expected){}
        check(decide(1,.56,5000,9000,20000,floor).reason==RateDiagnostics.Stop.FLOOR_SATURATED);
        check(decide(1,.56,5000,9000,20000,nearFloor).reason==RateDiagnostics.Stop.NEAR_FLOOR_SATURATED);
        check(RateDiagnostics.decide(true,false,true,1,.154,36666666,42313780,1000,20000,earlyCandidate).reason==RateDiagnostics.Stop.EXPERIMENTAL_NEAR_FLOOR);
        check(RateDiagnostics.decide(true,false,false,1,.154,36666666,42313780,1000,20000,earlyCandidate).reason==RateDiagnostics.Stop.RETRY);
        check(decide(1,.56,20000,9000,20000,nearFloor).reason==RateDiagnostics.Stop.RETRY);
        check(decide(1,.56,20000,9000,20000,floor).reason==RateDiagnostics.Stop.RETRY);
        check(decide(1,.56,20000,9000,20000,ceiling).reason==RateDiagnostics.Stop.CEILING_SATURATED);
        check(decide(1,.56,5000,9000,20000,ceiling).reason==RateDiagnostics.Stop.RETRY);
        check(decide(1,.08,5000,9000,20000,floor).reason==RateDiagnostics.Stop.WITHIN_TOLERANCE);
        check(decide(2,.56,5000,9000,20000,floor).reason==RateDiagnostics.Stop.MAX_PASSES);
        check(decide(1,.56,999,9000,20000,mixed).reason==RateDiagnostics.Stop.VIDEO_BUDGET_TOO_SMALL);
        check(decide(1,.56,5000,9000,1,mixed).reason==RateDiagnostics.Stop.RATE_UNCHANGED);
        check(decide(1,.56,20000,9000,1000000,mixed).reason==RateDiagnostics.Stop.RATE_UNCHANGED);
        check(decide(1,.56,5000,9000,20000,mixed).nextKbps==10000);
        check(decide(1,.56,40000,9000,20000,mixed).nextKbps==40000);
        check(RateDiagnostics.decide(false,1,0,0,1000,44,1,null).reason==RateDiagnostics.Stop.NOT_CONTROLLED);
        try {new RateDiagnostics.Stats(new long[]{1,1,1,10,1,1,0,0,99});throw new AssertionError();} catch(IllegalArgumentException expected){}
        check(RateDiagnostics.passLimit(true,false)==2);
        check(RateDiagnostics.passLimit(true,true)==1);
        check(RateDiagnostics.passLimit(false,false)==1 && RateDiagnostics.passLimit(false,true)==1);
        RateDiagnostics.Decision single=RateDiagnostics.decide(true,true,1,.56,5000,10000,1000,20000,floor);
        check(single.reason==RateDiagnostics.Stop.SINGLE_PASS_LIMIT && single.nextKbps==20000);
        check(RateDiagnostics.decide(true,true,1,.08,7500,8000,1000,20000,mixed).reason==RateDiagnostics.Stop.WITHIN_TOLERANCE);
        check(RateDiagnostics.decide(false,true,1,0,0,1000,44,1,null).reason==RateDiagnostics.Stop.NOT_CONTROLLED);
        RateDiagnostics.Decision auto=RateDiagnostics.decide(true,false,1,.56,5000,10000,1000,20000,mixed);
        check(auto.reason==RateDiagnostics.Stop.RETRY && auto.nextKbps==10000);
        RateDiagnostics.PassRecord first=RateDiagnostics.PassRecord.complete(1,true,20000,15600,16000,15600,10000,10000,90,1,100,mixed,auto);
        RateDiagnostics.Decision max=RateDiagnostics.decide(true,false,2,.1,10000,11000,1000,10000,floor);
        RateDiagnostics.PassRecord second=RateDiagnostics.PassRecord.complete(2,true,10000,11000,11400,11000,10000,10000,84,1,93,floor,max);
        check(first.footer(2).contains("# pass_1_selected=false\n") && first.footer(2).contains("# pass_1_next_video_kbps=10000\n"));
        check(first.footer(2).contains("# pass_1_video_bytes=15600\n") && first.footer(2).contains("# pass_1_mux_overhead_bytes=400\n"));
        check(first.footer(2).contains("# pass_1_rate_floor_frames=79\n") && first.footer(2).contains("# pass_1_rate_q_max=99\n"));
        check(second.footer(2).contains("# pass_2_selected=true\n") && second.footer(2).contains("# pass_2_decision=max_passes\n"));
        check(!second.footer(2).contains("next_video_kbps"));
        check(first.footer(1).contains("# pass_1_selected=true\n") && second.footer(1).contains("# pass_2_selected=false\n"));
        check(Math.abs(first.deviationPct-56.0)<1e-8 && Math.abs(second.deviationPct-10.0)<1e-8);
        check(!first.summary(2,1).contains("(selected)") && second.summary(2,1).contains("(selected)"));
        RateDiagnostics.PassRecord failed=RateDiagnostics.PassRecord.failed(2,10000,10);
        check(failed.footer(1).contains("# pass_2_status=failed\n") && !failed.footer(1).contains("# pass_2_video_bytes="));
        check(failed.footer(1).contains("# pass_2_decision=retry_failed\n") && failed.summary(1,1).contains("failed"));
        RateDiagnostics.PassRecord totalSize=RateDiagnostics.PassRecord.complete(1,true,20000,9000,10001,10001,10000,8999,100,5,110,mixed,
            RateDiagnostics.decide(true,true,1,.0001,8999,9000,1000,20000,mixed));
        check(Math.abs(totalSize.deviationPct-.01)<1e-8 && totalSize.footer(1).contains("# pass_1_actual_metric_bytes=10001\n"));
        RateDiagnostics.PassRecord quality=RateDiagnostics.PassRecord.complete(1,false,0,2000,2200,2200,0,0,12,1,18,null,
            RateDiagnostics.decide(false,false,1,0,0,2000,44,1,null));
        check(quality.summary(1,1).isEmpty() && !quality.footer(1).contains("rate_q_min") && !quality.footer(1).contains("deviation_pct"));
        System.out.println("Rate diagnostics retry, single-pass, and pass-history tests PASS");
    }
}
