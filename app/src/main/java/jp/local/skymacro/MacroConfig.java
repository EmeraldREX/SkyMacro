package jp.local.skymacro;
import java.util.*;
import java.util.function.ToIntFunction;

/** All user-adjustable timings are milliseconds; positions/distances are hundredths of a percent. */
public final class MacroConfig {
    public record Field(String key,String label,int def,int min,int max,boolean percent) {}
    public record Step(boolean tap,int angle,int duration,int distance,int x,int y,int waitAfter) {}
    public static final Map<String,Field> FIELDS=new LinkedHashMap<>();
    private static void num(String k,String label,int def,int min,int max){FIELDS.put(k,new Field(k,label,def,min,max,false));}
    private static void pct(String k,String label,int def,int min,int max){FIELDS.put(k,new Field(k,label,def,min,max,true));}
    static {
        pct("startX","スワイプ開始 X（画面幅 %）",5000,100,9900);
        pct("startY","スワイプ開始 Y（画面高さ %）",6500,100,9900);
        num("startHold","スワイプ開始前の長押し (ms)",100,0,2000);
        num("dragTime","指を動かす時間 (ms)",80,50,2000);
        num("settle","新しい階層の確認待機 (ms)",500,0,10000);
        num("poll","画像認識間隔 (ms)",350,350,5000);
        num("fastCorridor","回廊の途中を高速実行 (1=ON、0=OFF)",1,0,1);
        num("retry","画面取得失敗時の待機 (ms)",500,350,10000);
        num("failures","画面取得の連続失敗上限 (回)",5,1,30);
        num("unknown","マップ不明時の停止まで (ms)",10000,1000,300000);
        num("floorLimit","同一階層の停止まで (ms)",90000,1000,1800000);
        num("exitLimit","回廊終了後の移動待ち上限 (ms)",10000,1000,300000);
        num("watchdog","タッチ完了通知の猶予 (ms)",1500,500,15000);
        num("corridorEnd","回廊最後の追加待機 (ms)",800,0,30000);
        move("c0",0,500);move("c1",315,1200);tap("c2");move("c3",45,1300);move("c4",0,600);
        move("t0",0,3000);tap("t1");move("t2",0,2000);
        // The treasure interaction is separate from the corridor skill.
        pct("t1X","タップ X（画面幅 %）",5000,100,9900);
        pct("t1Y","タップ Y（画面高さ %）",5000,100,9900);
        num("t0Wait","取得後・タップ前の待機 (ms)",350,0,30000);
        num("t1Duration","タップ長押し時間 (ms)",150,1,5000);
        num("tRetryDelay","同じ宝物庫で再タップするまで (ms)",8000,1000,60000);
        num("tRetryCount","取得後タップの追加試行上限 (回、0=無効)",2,0,5);
        pct("rewardX","獲得メッセージを閉じる X（%）",5000,100,9900);
        pct("rewardY","獲得メッセージを閉じる Y（%）",8050,100,9900);
        num("rewardRetryDelay","メッセージが残る場合の再試行間隔 (ms)",500,350,10000);
        num("rewardMaxAttempts","メッセージを閉じる試行上限 (回)",10,1,30);
    }
    private static void move(String k,int angle,int duration){
        num(k+"Angle","方向 (度：0=上、90=右、180=下、270=左)",angle,0,359);
        num(k+"Duration","移動を維持する時間 (ms)",duration,1,10000);
        pct(k+"Distance","スワイプ距離（画面幅 %）",1000,100,3000);
        num(k+"Wait","操作後の待機 (ms)",100,0,30000);
    }
    private static void tap(String k){
        pct(k+"X","タップ X（画面幅 %）",5833,100,9900);
        pct(k+"Y","タップ Y（画面高さ %）",1777,100,9900);
        num(k+"Duration","タップ長押し時間 (ms)",80,1,5000);
        num(k+"Wait","タップ後の待機 (ms)",300,0,30000);
    }
    private final Map<String,Integer> values=new HashMap<>();
    public MacroConfig(ToIntFunction<Field> reader){
        for(Field f:FIELDS.values()){int v=reader.applyAsInt(f);values.put(f.key(),v>=f.min()&&v<=f.max()?v:f.def());}
    }
    public int get(String k){return values.get(k);}
    private Step moveStep(String k){return new Step(false,get(k+"Angle"),get(k+"Duration"),get(k+"Distance"),0,0,get(k+"Wait"));}
    private Step tapStep(String k){return new Step(true,0,get(k+"Duration"),0,get(k+"X"),get(k+"Y"),get(k+"Wait"));}
    public Step[] corridor(){return new Step[]{moveStep("c0"),moveStep("c1"),tapStep("c2"),moveStep("c3"),moveStep("c4")};}
    public Step[] treasure(){return new Step[]{moveStep("t0"),tapStep("t1"),moveStep("t2")};}
    public static boolean legacyWait(String k){return k.matches("(c[0134]|t[02])Wait");}
    public static String format(Field f,int n){return f.percent()?java.math.BigDecimal.valueOf(n,2).stripTrailingZeros().toPlainString():Integer.toString(n);}
    public static int parse(Field f,String value){
        int n=new java.math.BigDecimal(value.trim()).movePointRight(f.percent()?2:0).intValueExact();
        if(n<f.min()||n>f.max())throw new IllegalArgumentException();
        return n;
    }
}
