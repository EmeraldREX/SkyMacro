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
    private final Map<String,RouteEditor> routes=new LinkedHashMap<>();
    private MacroConfig defaults;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs=getSharedPreferences("MainActivity",0);
        TreasureSettings.migrate(prefs);
        defaults=new MacroConfig(f->prefs.getInt(f.key(),MacroConfig.legacyWait(f.key())?prefs.getInt("interval",f.def()):f.def()));
        ScrollView scroll=new ScrollView(this);
        body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        int p=(int)(20*getResources().getDisplayMetrics().density);body.setPadding(p,p,p,p);
        scroll.addView(body);scroll.setFitsSystemWindows(true);setContentView(scroll);
        body.setBackgroundColor(Color.WHITE);
        text("天空マクロ v0.1.7",26);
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
        button("設定をファイルにバックアップ",()->{
            if(!saveSettings())return;
            Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json").putExtra(Intent.EXTRA_TITLE,"SkyMacro-settings.json");
            startActivityForResult(intent,701);
        });
        button("設定をファイルから復元",()->{
            Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
            startActivityForResult(intent,702);
        });
        text("共通設定",21);
        for(String k:new String[]{"startX","startY","startHold","dragTime","settle","poll","fastCorridor","retry","failures","unknown","floorLimit","exitLimit","watchdog","corridorEnd"})field(k);
        text("高速実行 ON：回廊の途中では画像認識を省略し、操作後の設定待機を優先します。途中で予期せず階層が変わる場合はOFFにしてください。宝物庫と階層の切替では常に画像認識します。0msでもAndroidの入力処理時間は発生します。",14);
        text("天空回廊",22);
        route("corridor",defaults.corridor(),true);
        text("天空宝物庫：取得までの移動",22);
        text("獲得メッセージを検出するまで最後の移動を繰り返します。",14);
        route("approach",new MacroConfig.Step[]{defaults.treasure()[0]},false);
        text("天空宝物庫：獲得メッセージを閉じる",22);
        text("メッセージを認識したときだけタップし、消えたことを確認してから出口へ移動します。",14);
        button("獲得メッセージの中央をタップする設定に戻す",()->{inputs.get("rewardX").setText("50");inputs.get("rewardY").setText("80.5");});
        for(String k:new String[]{"rewardX","rewardY","t1Duration","t1Wait","rewardRetryDelay","rewardMaxAttempts"})field(k);
        text("天空宝物庫：出口までの移動",22);
        route("exit",new MacroConfig.Step[]{defaults.treasure()[2]},false);
        button("設定を保存",this::save);
        button("初期値を入力欄に戻す（保存で反映）",()->{
            for(var f:MacroConfig.FIELDS.values()){EditText e=inputs.get(f.key());if(e!=null)e.setText(MacroConfig.format(f,f.def()));}
            MacroConfig d=new MacroConfig(MacroConfig.Field::def);
            routes.get("corridor").reset(d.corridor());routes.get("approach").reset(new MacroConfig.Step[]{d.treasure()[0]});routes.get("exit").reset(new MacroConfig.Step[]{d.treasure()[2]});
        });
        text("通信・広告・画像保存なし。Android 11以上・縦画面専用。座標は端末の全画面基準。画面外へ移動する設定は安全のため停止します。ゲームの規約を確認してください。",14);
    }
    @Override protected void onResume(){super.onResume();refresh();}
    private void refresh(){if(status!=null)status.setText((MacroService.instance==null?"ユーザー補助：無効":"ユーザー補助：有効")+"\n最後の状態："+prefs.getString("lastStatus","未実行")+"\n宝物庫タップ："+prefs.getString("treasureTapStatus","未実行")+"\n宝物庫タップ完了回数："+prefs.getInt("treasureTaps",0));}
    private String diagnostics(){return "停止状態："+prefs.getString("lastStatus","未実行")+"\n宝物庫タップ："+prefs.getString("treasureTapStatus","未実行")+"\n完了回数："+prefs.getInt("treasureTaps",0)+"\n\n"+prefs.getString("history","記録なし");}
    private void route(String name,MacroConfig.Step[] fallback,boolean allowTap){
        RouteEditor e=new RouteEditor(this,RouteStore.read(prefs,name,fallback),allowTap);
        routes.put(name,e);body.addView(e);
    }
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
    private void save(){saveSettings();}
    private boolean saveSettings(){
        Map<String,Integer> values=new LinkedHashMap<>();
        for(var f:MacroConfig.FIELDS.values()){
            EditText e=inputs.get(f.key());if(e==null)continue;e.setError(null);
            try{values.put(f.key(),MacroConfig.parse(f,e.getText().toString()));}
            catch(Exception ex){e.setError("範囲内の数値を入力してください");e.requestFocus();e.requestRectangleOnScreen(new android.graphics.Rect(0,0,e.getWidth(),e.getHeight()),true);return false;}
        }
        Map<String,String> routeValues=new LinkedHashMap<>();
        for(var entry:routes.entrySet()){
            try{routeValues.put(entry.getKey(),RouteCodec.encode(entry.getValue().read()));}
            catch(IllegalArgumentException ex){Toast.makeText(this,"移動設定の数値を確認してください",Toast.LENGTH_LONG).show();return false;}
        }
        SharedPreferences.Editor editor=prefs.edit();for(var entry:values.entrySet())editor.putInt(entry.getKey(),entry.getValue());
        for(var entry:routeValues.entrySet())editor.putString("route_"+entry.getKey(),entry.getValue());editor.apply();
        Toast.makeText(this,"保存しました。次回開始時に適用します。",Toast.LENGTH_SHORT).show();return true;
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(result!=RESULT_OK||data==null||data.getData()==null)return;
        if(request==701){
            try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){
                if(out==null)throw new java.io.IOException();
                out.write(SettingsBackup.exportSettings(prefs).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                Toast.makeText(this,"設定ファイルを保存しました",Toast.LENGTH_LONG).show();
            }catch(Exception ex){Toast.makeText(this,"バックアップに失敗しました",Toast.LENGTH_LONG).show();}
        }else if(request==702){
            new android.app.AlertDialog.Builder(this).setTitle("設定の復元").setMessage("現在の設定をファイルの内容で置き換えます。よろしいですか？")
              .setNegativeButton("取消",null).setPositiveButton("復元",(d,w)->{
                try(java.io.InputStream in=getContentResolver().openInputStream(data.getData())){
                    if(in==null)throw new java.io.IOException();
                    SettingsBackup.restore(prefs,in);
                    Toast.makeText(this,"設定を復元しました",Toast.LENGTH_LONG).show();recreate();
                }catch(Exception ex){Toast.makeText(this,"復元できませんでした。設定ファイルを確認してください。",Toast.LENGTH_LONG).show();}
              }).show();
        }
    }
    private TextView text(String value,int size){TextView v=new TextView(this);v.setText(value);v.setTextSize(size);v.setTextColor(0xff20252b);v.setPadding(0,10,0,6);body.addView(v);return v;}
    private void button(String label,Runnable action){Button b=new Button(this);b.setText(label);b.setAllCaps(false);body.addView(b);b.setOnClickListener(v->action.run());}
}
