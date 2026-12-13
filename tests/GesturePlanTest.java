import jp.local.skymacro.GesturePlan;
public class GesturePlanTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        int count=0;
        for(int[] move:new int[][]{{0,-1,500},{-1,-1,1200},{1,-1,1300},{0,-1,600},{0,-1,3000},{0,-1,2000}}){
            GesturePlan p=GesturePlan.build(1280,2048,move[0],move[1],move[2]);
            check(p.duration==180+move[2]);
            int n=p.xy.length;
            float sx=p.xy[0],sy=p.xy[1],ex=p.xy[n-2],ey=p.xy[n-1];
            check(Math.signum(ex-sx)==move[0]&&Math.signum(ey-sy)==move[1]);
            double length=0, before=0, after=0, drag=0;
            for(int i=2;i<n;i+=2){
                double d=Math.hypot(p.xy[i]-p.xy[i-2],p.xy[i+1]-p.xy[i-1]);
                length+=d;
                if(d>2)drag+=d;
                else if(drag==0)before+=d;
                else after+=d;
                check(p.xy[i]>=0&&p.xy[i]<1280&&p.xy[i+1]>=0&&p.xy[i+1]<2048);
            }
            check(Math.abs(before/length*p.duration-100)<1);
            check(Math.abs(drag/length*p.duration-80)<1);
            check(Math.abs(after/length*p.duration-move[2])<1);
            count++;
        }
        System.out.println(count+" finite gesture plan checks passed");
    }
}
