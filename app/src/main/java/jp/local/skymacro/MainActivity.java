package jp.local.skymacro;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.graphics.Color;
import android.text.InputType;
import android.widget.*;
import android.view.View;
import java.util.*;

public class MainActivity extends Activity {
    private LinearLayout body;
    private SharedPreferences prefs;
    private final Map<String,EditText> inputs=new LinkedHashMap<>();
    private TextView status;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs=getSharedPreferences("MainActivity",0);
        TreasureSettings.migrate(prefs);
        ScrollView scroll=new ScrollView(this);
        body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        int p=(int)(20*getResources().getDisplayMetrics().density);body.setPadding(p,p,p,p);
        scroll.addView(body);scroll.setFitsSystemWindows(true);setContentView(scroll);
        body.setBackgroundColor(Color.WHITE);
        text("天空マクロ v0.1.4",26);
        status=text("",14);
        button("直近の動作記録を表示・コピー",()->{
            String log=diagnostics();
            new android.app.AlertDialog.Builder(this).setTitle("動作記録").setMessage(log)
                .setPositiveButton("閉じる",null).setNeutralButton("コピー",(d,w)->{
                    android.content.ClipboardManager cb=getSystemService(android.content.ClipboardManager.class);
                    cb.setPrimaryClip(android.content.ClipData.newPlainText("SkyMacro 動作記録",log));
                }).show();
        });
        text("ゲームの開始地点で左の「開始」を押してください。停止してもユーザー補助は有効のままです。設定は保存後、次の開始から適用します。",16);
        button("ユーザー補助設定を開く",()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        button("マクロのみ停止",()->{MacroService s=MacroService.instance;if(s!=null)s.stopMacro();refresh();});
        button("操作ボタンを表示",()->{MacroService s=MacroService.instance;if(s!=null)s.setControlVisible(true);else Toast.makeText(this,"先にユーザー補助を有効にしてください",Toast.LENGTH_SHORT).show();});
        button("停止して操作ボタンを隠す",()->{MacroService s=MacroService.instance;if(s!=null){s.stopMacro();s.setControlVisible(false);}refresh();});
        button("設定を保存",this::save);
        text("共通設定",21);
        for(String k:new String[]{"startX","startY","startHold","dragTime","settle","poll","retry","failures","unknown","floorLimit","exitLimit","watchdog","corridorEnd"})field(k);
        text("天空回廊",22);
        move("c0","1. 最初の直進");move("c1","2. 左斜め移動");tap("c2","3. スキル発動");move("c3","4. 右斜め移動");move("c4","5. 最後の直進");
        text("天空宝物庫",22);
        button("宝物庫の取得後タップを中央に設定（保存で反映）",()->{inputs.get("t1X").setText("50");inputs.get("t1Y").setText("50");inputs.get("t0Wait").setText("350");inputs.get("t1Duration").setText("150");Toast.makeText(this,"中央・待機350ms・タップ150msを入力しました。保存してください。",Toast.LENGTH_SHORT).show();});
        move("t0","1. 最初の直進");tap("t1","2. 宝取得後のクリック（初期値：画面中央）");move("t2","3. マップが変わるまで繰り返す移動");
        text("宝物庫から出られない場合の再タップ",18);field("tRetryDelay");field("tRetryCount");
        button("設定を保存",this::save);
        button("初期値を入力欄に戻す（保存で反映）",()->{for(var f:MacroConfig.FIELDS.values())inputs.get(f.key()).setText(MacroConfig.format(f,f.def()));});
        text("通信・広告・画像保存なし。Android 11以上・縦画面専用。座標は端末の全画面基準。画面外へ移動する設定は安全のため停止します。ゲームの規約を確認してください。",14);
    }
    @Override protected void onResume(){super.onResume();refresh();}
    private void refresh(){if(status!=null)status.setText((MacroService.instance==null?"ユーザー補助：無効":"ユーザー補助：有効")+"\n最後の状態："+prefs.getString("lastStatus","未実行")+"\n宝物庫タップ："+prefs.getString("treasureTapStatus","未実行")+"\n宝物庫タップ完了回数："+prefs.getInt("treasureTaps",0));}
    private String diagnostics(){return "停止状態："+prefs.getString("lastStatus","未実行")+"\n宝物庫タップ："+prefs.getString("treasureTapStatus","未実行")+"\n完了回数："+prefs.getInt("treasureTaps",0)+"\n\n"+prefs.getString("history","記録なし");}
    private void move(String k,String label){text(label,18);for(String suffix:new String[]{"Angle","Duration","Distance","Wait"})field(k+suffix);}
    private void tap(String k,String label){text(label,18);for(String suffix:new String[]{"X","Y","Duration","Wait"})field(k+suffix);}
    private void field(String key){
        MacroConfig.Field f=MacroConfig.FIELDS.get(key);
        text(f.label()+" ["+MacroConfig.format(f,f.min())+"〜"+MacroConfig.format(f,f.max())+"]",14);
        EditText e=new EditText(this);e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_NUMBER|(f.percent()?InputType.TYPE_NUMBER_FLAG_DECIMAL:0));
        int old=MacroConfig.legacyWait(key)?prefs.getInt("interval",f.def()):f.def();
        e.setText(MacroConfig.format(f,prefs.getInt(key,old)));body.addView(e);inputs.put(key,e);
    }
    private void save(){
        Map<String,Integer> values=new LinkedHashMap<>();
        for(var f:MacroConfig.FIELDS.values()){
            EditText e=inputs.get(f.key());e.setError(null);
            try{values.put(f.key(),MacroConfig.parse(f,e.getText().toString()));}
            catch(Exception ex){e.setError("範囲内の数値を入力してください");e.requestFocus();e.requestRectangleOnScreen(new android.graphics.Rect(0,0,e.getWidth(),e.getHeight()),true);return;}
        }
        SharedPreferences.Editor editor=prefs.edit();for(var entry:values.entrySet())editor.putInt(entry.getKey(),entry.getValue());editor.apply();
        Toast.makeText(this,"保存しました。次回開始時に適用します。",Toast.LENGTH_SHORT).show();
    }
    private TextView text(String value,int size){TextView v=new TextView(this);v.setText(value);v.setTextSize(size);v.setTextColor(0xff20252b);v.setPadding(0,10,0,6);body.addView(v);return v;}
    private void button(String label,Runnable action){Button b=new Button(this);b.setText(label);b.setAllCaps(false);body.addView(b);b.setOnClickListener(v->action.run());}
}
