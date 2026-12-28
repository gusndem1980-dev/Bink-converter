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
        final RateDiagnostics.Stats mixed=stats(89,1,9100,100,0,0,99);
        check(floor.floorPayloadPercent()==100.0 && ceiling.ceilingPayloadPercent()==100.0);
        check(stats(90,0,9000,0,1,0,98).flags==1);
        check(stats(90,0,8999,0,0,0,98).flags==0);
        check(stats(89,0,9000,0,0,0,98).flags==0);
        try {stats(90,0,9000,0,0,0,98);throw new AssertionError();} catch(IllegalArgumentException expected){}
        check(decide(1,.56,5000,9000,20000,floor).reason==RateDiagnostics.Stop.FLOOR_SATURATED);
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
        System.out.println("Rate diagnostics retry and saturation tests PASS");
    }
}
