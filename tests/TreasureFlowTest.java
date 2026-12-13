import jp.local.skymacro.TreasureFlow;
public class TreasureFlowTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        TreasureFlow t=new TreasureFlow();
        check(t.next(0,8000,2)==0);
        t.completed(0,3000);
        check(t.next(3100,8000,2)==1);
        check(t.next(5000,8000,2)==1);
        t.completed(1,5000);
        check(t.next(6000,8000,2)==2);
        check(t.next(13000,8000,2)==1);
        t.completed(1,13150);
        check(t.next(14000,8000,2)==2);
        check(t.next(21150,8000,2)==1);
        t.completed(1,21300);
        check(t.next(90000,8000,2)==2);
        t.reset();check(t.next(90000,8000,2)==0);
        t.completed(0,93000);check(t.next(93000,8000,0)==1);
        t.completed(1,93150);check(t.next(120000,8000,0)==2);
        System.out.println("11 treasure flow checks passed");
    }
}
