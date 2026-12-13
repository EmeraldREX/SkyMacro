import jp.local.skymacro.*;
public class MacroConfigTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        var d=new MacroConfig(MacroConfig.Field::def);
        check(d.corridor()[1].angle()==315 && d.corridor()[1].duration()==1200);
        check(d.treasure()[1].tap() && d.treasure()[1].x()==5000 && d.treasure()[1].y()==5000);
        check(d.corridor()[4].waitAfter()==100 && d.get("corridorEnd")==800);
        var c=new MacroConfig(f->switch(f.key()){case "c1Angle"->270;case "c1Duration"->1800;case "c1Wait"->500;case "t1X"->6500;case "poll"->1;default->f.def();});
        check(c.corridor()[1].angle()==270 && c.corridor()[1].duration()==1800 && c.corridor()[1].waitAfter()==500);
        check(c.treasure()[1].x()==6500 && c.get("poll")==350);
        var p=GesturePlan.build(1280,2048,270,1800,5000,6500,1200,200,100);
        check(p.duration==2100 && p.xy[p.xy.length-2]<p.xy[0] && p.xy[p.xy.length-1]==p.xy[1]);
        check(MacroConfig.parse(MacroConfig.FIELDS.get("startX"),"58.33")==5833);
        try{MacroConfig.parse(MacroConfig.FIELDS.get("poll"),"1");throw new AssertionError();}catch(IllegalArgumentException expected){}
        try{GesturePlan.build(1280,2048,90,100,9900,6500,3000,100,80);throw new AssertionError();}catch(IllegalArgumentException expected){}
        check(MacroConfig.legacyWait("c0Wait")&&!MacroConfig.legacyWait("c2Wait"));
        System.out.println("10 config checks passed");
    }
}
