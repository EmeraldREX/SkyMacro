package jp.local.skymacro;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.provider.Settings;
import android.graphics.Color;
import android.widget.*;

public class MainActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this);
        LinearLayout body=new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL);
        int p=(int)(24*getResources().getDisplayMetrics().density); body.setPadding(p,p,p,p); scroll.addView(body); scroll.setFitsSystemWindows(true); setContentView(scroll);
        body.setBackgroundColor(Color.WHITE);
        text(body,"天空マクロ",28); text(body,"v0.1.0 / オフライン専用",15);
        text(body,"1. 下のボタンからユーザー補助を有効にします。\n2. ゲームに戻り、天空回廊または天空宝物庫の開始地点で左側の「開始」を押します。\n3. 停止は同じボタン。ゲームを離れると停止します。",17);
        Button permission=new Button(this); permission.setText("ユーザー補助設定を開く"); body.addView(permission);
        permission.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        Button stop=new Button(this); stop.setText("マクロを停止・ボタンを隠す"); body.addView(stop);
        stop.setOnClickListener(v->{ MacroService s=MacroService.instance; if(s!=null) s.disableSelf(); });
        text(body,"設定（ミリ秒）",20);
        EditText interval=new EditText(this); interval.setInputType(2); interval.setHint("スワイプ後の待機"); interval.setText(Integer.toString(getPreferences(0).getInt("interval",100))); body.addView(interval);
        Button save=new Button(this); save.setText("待機時間を保存（0〜2000ms）"); body.addView(save);
        save.setOnClickListener(v->{try {int n=Integer.parseInt(interval.getText().toString()); if(n<0||n>2000) throw new IllegalArgumentException(); getPreferences(0).edit().putInt("interval",n).apply(); Toast.makeText(this,"保存しました。次回開始時に適用します。",Toast.LENGTH_SHORT).show();}catch(Exception e){interval.setError("0〜2000を入力してください");}});
        text(body,"回廊：↑0.5秒 → ↖1.2秒 → スキル → ↗1.3秒 → ↑0.6秒 → 0.8秒待機\n宝物庫：↑3秒 → スキル → ↑2秒ずつ繰り返す\nAndroid 11以上、縦画面専用。実機未検証。",16);
        text(body,"通信権限・広告・アカウント・課金・録画保存なし。ユーザー補助は強力な権限です。利用後は無効化してください。ゲームの規約も確認してください。",15);
    }
    private void text(LinearLayout parent,String value,int size){TextView v=new TextView(this);v.setText(value);v.setTextSize(size);v.setTextColor(0xff20252b);v.setPadding(0,10,0,10);parent.addView(v);}
}
