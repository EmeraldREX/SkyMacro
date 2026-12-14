package jp.local.skymacro;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import java.util.ArrayList;
import java.math.BigDecimal;

final class RouteEditor extends LinearLayout {
    private final ArrayList<Row> rows=new ArrayList<>();
    private final LinearLayout list;
    private final boolean allowTap;
    RouteEditor(Context c,MacroConfig.Step[] initial,boolean allowTap){
        super(c);this.allowTap=allowTap;setOrientation(VERTICAL);
        list=new LinearLayout(c);list.setOrientation(VERTICAL);addView(list);
        LinearLayout buttons=new LinearLayout(c);
        Button add=button("+ 移動を追加");add.setOnClickListener(v->append(new MacroConfig.Step(false,0,500,1000,0,0,100)));buttons.addView(add,new LayoutParams(0,-2,1));
        if(allowTap){Button tap=button("+ タップを追加");tap.setOnClickListener(v->append(new MacroConfig.Step(true,0,80,0,5833,1777,300)));buttons.addView(tap,new LayoutParams(0,-2,1));}
        addView(buttons);reset(initial);
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private Button button(String s){Button b=new Button(getContext());b.setAllCaps(false);b.setText(s);b.setMinWidth(0);return b;}
    private TextView label(String s){TextView t=new TextView(getContext());t.setText(s);t.setTextColor(0xff20252b);return t;}
    void reset(MacroConfig.Step[] steps){rows.clear();list.removeAllViews();for(var s:steps)append(s);if(rows.isEmpty())append(new MacroConfig.Step(false,0,500,1000,0,0,100));}
    private void append(MacroConfig.Step s){
        if(rows.size()>=RouteCodec.MAX){Toast.makeText(getContext(),"最大24操作です",Toast.LENGTH_SHORT).show();return;}
        if(s.tap()&&!allowTap)return;
        Row r=new Row(s);rows.add(r);list.addView(r.box);renumber();
    }
    private void renumber(){for(int i=0;i<rows.size();i++)rows.get(i).title.setText((i+1)+". "+(rows.get(i).tap?"タップ":"移動"));}
    private void swap(Row r,int delta){int i=rows.indexOf(r),j=i+delta;if(j<0||j>=rows.size())return;java.util.Collections.swap(rows,i,j);list.removeAllViews();for(Row x:rows)list.addView(x.box);renumber();}
    MacroConfig.Step[] read(){
        MacroConfig.Step[] out=new MacroConfig.Step[rows.size()];for(int i=0;i<out.length;i++)out[i]=rows.get(i).read();return out;
    }
    private final class Row {
        final LinearLayout box;final boolean tap;final TextView title;int angle;
        EditText duration,distance,x,y,wait;TextView selected;
        final ArrayList<Button> arrows=new ArrayList<>();final ArrayList<Integer> directions=new ArrayList<>();
        Row(MacroConfig.Step s){
            tap=s.tap();angle=s.angle();box=new LinearLayout(getContext());box.setOrientation(VERTICAL);box.setPadding(dp(10),dp(8),dp(10),dp(8));
            GradientDrawable bg=new GradientDrawable();bg.setColor(0xfff5f7fa);bg.setCornerRadius(dp(10));bg.setStroke(dp(1),0xffcdd4df);box.setBackground(bg);
            LayoutParams lp=new LayoutParams(-1,-2);lp.setMargins(0,dp(4),0,dp(8));box.setLayoutParams(lp);
            title=label("");title.setTextSize(18);title.setTypeface(null,Typeface.BOLD);box.addView(title);
            LinearLayout bar=new LinearLayout(getContext());
            for(int delta:new int[]{-1,1}){Button b=button(delta<0?"順番 ↑":"順番 ↓");b.setOnClickListener(v->swap(this,delta));bar.addView(b,new LayoutParams(0,-2,1));}
            Button del=button("削除");del.setOnClickListener(v->{if(rows.size()<=1){Toast.makeText(getContext(),"最低1操作必要です",Toast.LENGTH_SHORT).show();return;}rows.remove(this);list.removeView(box);renumber();});bar.addView(del,new LayoutParams(0,-2,1));box.addView(bar);
            if(tap){x=input("タップ X（%）",s.x(),true);y=input("タップ Y（%）",s.y(),true);}
            else{
                selected=label("");box.addView(selected);
                String[] symbols={"↖","↑","↗","←","・","→","↙","↓","↘"};int[] angles={315,0,45,270,-1,90,225,180,135};
                for(int row=0;row<3;row++){LinearLayout line=new LinearLayout(getContext());
                    for(int col=0;col<3;col++){int i=row*3+col;Button b=button(symbols[i]);b.setTextSize(23);int a=angles[i];if(a<0){b.setEnabled(false);}else{arrows.add(b);directions.add(a);b.setOnClickListener(v->{angle=a;paint();});}line.addView(b,new LayoutParams(0,dp(48),1));}
                    box.addView(line);
                }
                Button custom=button("細かい角度を入力");custom.setOnClickListener(v->{EditText e=new EditText(getContext());e.setInputType(InputType.TYPE_CLASS_NUMBER);e.setText(""+angle);
                    new android.app.AlertDialog.Builder(getContext()).setTitle("方向（0〜359度）").setView(e).setNegativeButton("取消",null).setPositiveButton("設定",(d,w)->{try{int n=Integer.parseInt(e.getText().toString());if(n<0||n>359)throw new IllegalArgumentException();angle=n;paint();}catch(Exception ex){Toast.makeText(getContext(),"0〜359を入力してください",Toast.LENGTH_SHORT).show();}}).show();});box.addView(custom);paint();
                distance=input("スワイプ距離（画面幅 %）",s.distance(),true);
            }
            duration=input(tap?"タップ長押し (ms)":"移動時間 (ms)",s.duration(),false);
            wait=input("操作後の待機 (ms、0=追加待機なし)",s.waitAfter(),false);
        }
        void paint(){selected.setText("方向： "+angle+"°");for(int i=0;i<arrows.size();i++){Button b=arrows.get(i);boolean on=directions.get(i)==angle;b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(on?0xff315b9b:0xffe0e5ec));b.setTextColor(on?Color.WHITE:0xff20252b);}}
        EditText input(String name,int n,boolean pct){box.addView(label(name));EditText e=new EditText(getContext());e.setSingleLine();e.setTextColor(0xff20252b);e.setInputType(InputType.TYPE_CLASS_NUMBER|(pct?InputType.TYPE_NUMBER_FLAG_DECIMAL:0));e.setText(pct?BigDecimal.valueOf(n,2).stripTrailingZeros().toPlainString():""+n);box.addView(e);return e;}
        int value(EditText e,boolean pct,int min,int max){try{int n=new BigDecimal(e.getText().toString().trim()).movePointRight(pct?2:0).intValueExact();if(n<min||n>max)throw new IllegalArgumentException();e.setError(null);return n;}catch(RuntimeException ex){e.setError("範囲内の値を入力してください");e.requestFocus();throw new IllegalArgumentException();}}
        MacroConfig.Step read(){return new MacroConfig.Step(tap,angle,value(duration,false,1,tap?5000:10000),tap?0:value(distance,true,100,3000),tap?value(x,true,100,9900):0,tap?value(y,true,100,9900):0,value(wait,false,0,30000));}
    }
}
