import jp.local.skymacro.*;
public class TimingPolicyTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        check(TimingPolicy.fastNext(true,1,5,true));
        check(!TimingPolicy.fastNext(true,5,5,true));
        check(!TimingPolicy.fastNext(false,1,5,true));
        check(!TimingPolicy.fastNext(true,1,5,false));
        check(TimingPolicy.routeWait(0,false,800)==0);
        check(TimingPolicy.routeWait(10,false,800)==10);
        check(TimingPolicy.routeWait(100,false,800)==100);
        check(TimingPolicy.routeWait(0,true,800)==800);
        check(TimingPolicy.rewardWait(0,500)==500);
        check(TimingPolicy.captureRemaining(1100,1000,350)==250);
        check(TimingPolicy.captureRemaining(1400,1000,350)==0);
        check(TimingPolicy.waitRemaining(1000,1000,10)==10);
        check(TimingPolicy.waitRemaining(1003,1000,10)==7);
        check(TimingPolicy.waitRemaining(1015,1000,10)==0);
        var cfg=new MacroConfig(MacroConfig.Field::def);
        var s=cfg.corridor()[0];
        var steps=new MacroConfig.Step[]{new MacroConfig.Step(false,s.angle(),s.duration(),s.distance(),0,0,0),new MacroConfig.Step(false,s.angle(),s.duration(),s.distance(),0,0,10)};
        var decoded=RouteCodec.decode(RouteCodec.encode(steps),cfg.corridor());
        check(decoded.length==2&&decoded[0].waitAfter()==0&&decoded[1].waitAfter()==10);
        System.out.println("15 timing policy and wait persistence checks passed");
    }
}
