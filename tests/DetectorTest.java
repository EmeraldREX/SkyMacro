import jp.local.skymacro.MapDetector;
public class DetectorTest {
    static int pixel(int x,int y,int map,int floor){
        if(y==900||y==1000)return map==0?0:0xaaaaaa;
        if(y==41&&(x==317||x==338)||x==346&&y==45)return map==1?0xffffff:0;
        if(x==327&&(y==38||y==44))return map==2?0xffffff:0;
        if(y==29&&(x==259||x==275||x==295)||x==291&&(y==35||y==41)||x==259&&y==47)return 0xffffff;
        if(x>=392&&x<=685&&x<392+floor*4)return 0xffffff;
        return 0;
    }
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        var a=MapDetector.detect((x,y)->pixel(x,y,1,1));
        var b=MapDetector.detect((x,y)->pixel(x,y,2,1));
        var c=MapDetector.detect((x,y)->pixel(x,y,1,2));
        check(a.map()==1);check(b.map()==2);check(c.map()==1);
        check(MapDetector.sameFloor(a,a));check(!MapDetector.sameFloor(a,c));
        check(MapDetector.detect((x,y)->0).map()==0);check(MapDetector.detect((x,y)->0xffffff).map()==0);
        System.out.println("7 synthetic detector checks passed");
    }
}
