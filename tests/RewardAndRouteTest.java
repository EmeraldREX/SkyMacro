import jp.local.skymacro.*;
public class RewardAndRouteTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    static int pixel(int x,int y,boolean reward){
        if(y==41&&(x==317||x==338)||x==346&&y==45)return 0;
        if(x==327&&(y==38||y==44))return 0xffffff;
        if(y==29&&(x==259||x==275||x==295)||x==291&&(y==35||y==41)||x==259&&y==47)return 0xffffff;
        if(y==900||y==1000)return 0x202830;
        if(y==850)return 0x90bc60;
        if(reward && y>=1625&&y<=1690&&x>=230&&x<=1030)return 0xffff88;
        if(reward&&y>=1500&&y<=1810)return 0x445450;
        return 0;
    }
    public static void main(String[] args){
        var f=MapDetector.detect((x,y)->pixel(x,y,true));
        check(f.map()==MapDetector.TREASURE&&f.reward());
        var g=MapDetector.detect((x,y)->pixel(x,y,false));
        check(g.map()==MapDetector.TREASURE&&!g.reward());
        check(MapDetector.sameFloor(f,g));
        check(!RewardDetector.visible((x,y)->0x445450));
        check(MapDetector.detect((x,y)->0).map()==MapDetector.UNKNOWN);
        RewardFlow flow=new RewardFlow();
        check(flow.observe(false,2)==RewardFlow.Decision.APPROACH);
        check(flow.observe(true,2)==RewardFlow.Decision.TAP);
        flow.tapped();
        check(flow.observe(true,2)==RewardFlow.Decision.TAP);
        flow.tapped();
        check(flow.observe(true,2)==RewardFlow.Decision.FAIL);
        check(flow.observe(false,2)==RewardFlow.Decision.VERIFY);
        check(flow.observe(true,2)==RewardFlow.Decision.FAIL);
        check(flow.observe(false,2)==RewardFlow.Decision.VERIFY);
        check(flow.observe(false,2)==RewardFlow.Decision.EXIT&&flow.takeJustCleared());
        check(flow.observe(false,2)==RewardFlow.Decision.EXIT&&!flow.takeJustCleared());
        flow.reset();check(flow.observe(true,2)==RewardFlow.Decision.TAP);
        var cfg=new MacroConfig(MacroConfig.Field::def);
        var route=new MacroConfig.Step[]{cfg.corridor()[1],cfg.corridor()[2],cfg.corridor()[0],cfg.corridor()[4]};
        check(java.util.Arrays.equals(route,RouteCodec.decode(RouteCodec.encode(route),cfg.corridor())));
        check(RouteCodec.decode("0,500,1,1000,0,0,100",cfg.corridor()).length==5);
        check(RouteCodec.decode("",cfg.corridor()).length==5);
        check(cfg.get("rewardX")==5000&&cfg.get("rewardY")==8050);
        System.out.println("19 reward and editable route checks passed");
    }
}
