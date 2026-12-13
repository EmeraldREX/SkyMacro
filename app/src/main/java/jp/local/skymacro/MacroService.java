package jp.local.skymacro;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.app.KeyguardManager;
import android.graphics.Bitmap;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.hardware.HardwareBuffer;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.Display;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.Toast;

public class MacroService extends AccessibilityService {
    static MacroService instance;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private Button control;
    private boolean running=false, gestureBusy=false;
    private int generation=0, step=0, width, height, interval=100, failures=0;
    private String target;
    private long lastCapture=0, unknownSince=0, finishedSince=0, floorSince=0;
    private MapDetector.Frame floor, candidate;
    private static final int[][] CORRIDOR={{0,-1,500},{-1,-1,1200},{0,0,80},{1,-1,1300},{0,-1,600}};
    private static final int[][] TREASURE={{0,-1,3000},{0,0,80},{0,-1,2000}};

    @Override protected void onServiceConnected(){
        super.onServiceConnected(); instance=this;
        wm=getSystemService(WindowManager.class);
        control=new Button(this); control.setText("開始"); control.setTextSize(13); control.setAllCaps(false);
        int dp=(int)(getResources().getDisplayMetrics().density*52);
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(dp,dp,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.LEFT|Gravity.CENTER_VERTICAL;
        p.x=0; p.y=0;
        control.setOnClickListener(v->{if(running) stop("停止しました"); else start();});
        try {wm.addView(control,p);} catch(RuntimeException e){disableSelf();}
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event){
        if(running && !isSafe()) stop("ゲーム画面から離れたため停止");
    }
    @Override public void onInterrupt(){stop("操作が中断されました");}
    @Override public void onDestroy(){
        stop(null); instance=null;
        if(control!=null && wm!=null){try{wm.removeView(control);}catch(RuntimeException ignored){}}
        super.onDestroy();
    }
    private String foreground(){
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root==null) return null;
        try {CharSequence pkg=root.getPackageName();return pkg==null?null:pkg.toString();}
        finally {root.recycle();}
    }
    private boolean isSafe(){
        PowerManager power=getSystemService(PowerManager.class);
        KeyguardManager keyguard=getSystemService(KeyguardManager.class);
        return target!=null && power!=null && power.isInteractive() && keyguard!=null && !keyguard.isKeyguardLocked() && target.equals(foreground());
    }
    private void start(){
        if(gestureBusy){notifyUser("前の操作が終了してから開始してください");return;}
        String pkg=foreground();
        if(pkg==null||pkg.equals(getPackageName())||pkg.equals("com.android.settings")||pkg.equals("com.android.systemui")){
            notifyUser("ゲームの開始地点で押してください");return;
        }
        target=pkg;
        if(!isSafe()){notifyUser("ゲーム画面を確認できません");return;}
        running=true; generation++; floor=null; candidate=null; step=0; failures=0; unknownSince=SystemClock.uptimeMillis(); finishedSince=0;
        interval=Math.max(0,Math.min(2000,getSharedPreferences("MainActivity",0).getInt("interval",100)));
        control.setText("停止");
        schedule(0,generation);
    }
    private void stop(String message){
        boolean was=running;
        running=false; generation++; target=null; floor=null; candidate=null;
        if(control!=null)control.setText("開始");
        if(was && message!=null)notifyUser(message);
    }
    private boolean valid(int id){return running && id==generation;}
    private boolean check(int id){
        if(!valid(id))return false;
        if(!isSafe()){stop("ゲーム画面から離れたため停止");return false;}
        return true;
    }
    private void notifyUser(String message){Toast.makeText(this,message,Toast.LENGTH_SHORT).show();}
    private void schedule(long delay,int id){if(valid(id))handler.postDelayed(()->capture(id),Math.max(0,delay));}
    private void capture(int id){
        if(!check(id))return;
        long now=SystemClock.uptimeMillis(); long remaining=350-(now-lastCapture);
        if(remaining>0){schedule(remaining,id);return;}
        lastCapture=now;
        try{
            takeScreenshot(Display.DEFAULT_DISPLAY,getMainExecutor(),new TakeScreenshotCallback(){
                @Override public void onSuccess(ScreenshotResult result){
                    HardwareBuffer buffer=result.getHardwareBuffer(); Bitmap hardware=null, pixels=null;
                    MapDetector.Frame frame=null;
                    try{
                        if(!check(id))return;
                        hardware=Bitmap.wrapHardwareBuffer(buffer,result.getColorSpace());
                        if(hardware==null)throw new IllegalStateException();
                        pixels=hardware.copy(Bitmap.Config.ARGB_8888,false);
                        if(pixels==null)throw new IllegalStateException();
                        int pw=pixels.getWidth(),ph=pixels.getHeight();
                        if(ph<=pw || Math.abs((double)pw/ph-0.625)>0.025){stop("画面比率が非対応です（1280×2048基準）");return;}
                        if(floor!=null && (pw!=width||ph!=height)){stop("画面サイズが変化したため停止");return;}
                        width=pw;height=ph;
                        final Bitmap b=pixels;
                        frame=MapDetector.detect((x,y)->b.getPixel(Math.min(pw-1,Math.round(x*pw/1280f)),Math.min(ph-1,Math.round(y*ph/2048f))));
                    }catch(RuntimeException e){if(valid(id))failed(id);}
                    finally{if(pixels!=null)pixels.recycle();if(hardware!=null)hardware.recycle();buffer.close();}
                    if(frame!=null && check(id)){failures=0;onFrame(frame,id);}
                }
                @Override public void onFailure(int errorCode){if(valid(id))failed(id);}
            });
        }catch(RuntimeException e){failed(id);}
    }
    private void failed(int id){if(!valid(id))return; if(++failures>=5)stop("画面取得に失敗しました。録画を停止して再試行してください");else schedule(500,id);}
    private void onFrame(MapDetector.Frame frame,int id){
        long now=SystemClock.uptimeMillis();
        if(frame.map()==MapDetector.UNKNOWN){
            candidate=null;
            if(unknownSince==0)unknownSince=now;
            if(now-unknownSince>10000)stop("マップを10秒間認識できなかったため停止");else schedule(350,id);
            return;
        }
        unknownSince=0;
        if(!MapDetector.sameFloor(floor,frame)){
            if(!MapDetector.sameFloor(candidate,frame)){candidate=frame;schedule(500,id);return;}
            floor=frame;candidate=null;step=0;finishedSince=0;floorSince=now;
        }else candidate=null;
        if(now-floorSince>90000){stop("同じ階層に90秒以上滞在したため停止");return;}
        int[][] route=floor.map()==MapDetector.CORRIDOR?CORRIDOR:TREASURE;
        if(floor.map()==MapDetector.CORRIDOR && step>=route.length){
            if(finishedSince==0)finishedSince=now;
            if(now-finishedSince>10000)stop("次の階層に移動できなかったため停止");else schedule(350,id);
            return;
        }
        int[] action=route[Math.min(step,route.length-1)];
        if(action[0]==0 && action[1]==0)tap(id); else move(action[0],action[1],action[2],id);
    }
    private void afterAction(int id,boolean tap){
        gestureBusy=false;
        if(!check(id))return;
        if(floor.map()==MapDetector.CORRIDOR || step<2)step++;
        long delay=tap?300:interval;
        if(floor.map()==MapDetector.CORRIDOR && step==CORRIDOR.length)delay+=800;
        schedule(delay,id);
    }
    private void tap(int id){
        float x=width*0.5833f,y=height*0.1777f;
        send(stroke(x,y,x,y,80,false),id,()->afterAction(id,true));
    }
    private void move(int dx,int dy,int duration,int id){
        float sx=width*.50f,sy=height*.65f,dist=width*.10f;
        float scale=dx!=0 && dy!=0?0.70710678f:1f;
        float ex=sx+dx*dist*scale,ey=sy+dy*dist*scale;
        GestureDescription.StrokeDescription down=stroke(sx,sy,sx,sy,100,true);
        send(down,id,()->{
            if(!check(id)){release(down,sx,sy);return;}
            GestureDescription.StrokeDescription drag=down.continueStroke(path(sx,sy,ex,ey),0,80,true);
            send(drag,id,()->{
                if(!check(id)){release(drag,ex,ey);return;}
                hold(drag,ex,ey,duration,id);
            });
        });
    }
    private void hold(GestureDescription.StrokeDescription prev,float x,float y,int remaining,int id){
        int part=Math.min(remaining,250);
        boolean more=remaining>part;
        GestureDescription.StrokeDescription next=prev.continueStroke(path(x,y,x,y),0,part,more);
        send(next,id,()->{
            if(!more){afterAction(id,false);return;}
            if(!check(id)){release(next,x,y);return;}
            hold(next,x,y,remaining-part,id);
        });
    }
    private Path path(float x,float y,float ex,float ey){Path p=new Path();p.moveTo(x,y);if(x!=ex||y!=ey)p.lineTo(ex,ey);return p;}
    private GestureDescription.StrokeDescription stroke(float x,float y,float ex,float ey,int ms,boolean more){return new GestureDescription.StrokeDescription(path(x,y,ex,ey),0,ms,more);}
    private void release(GestureDescription.StrokeDescription prev,float x,float y){
        try{
            GestureDescription.StrokeDescription end=prev.continueStroke(path(x,y,x,y),0,1,false);
            boolean accepted=dispatchGesture(new GestureDescription.Builder().addStroke(end).build(),new GestureResultCallback(){
                @Override public void onCompleted(GestureDescription g){gestureBusy=false;}
                @Override public void onCancelled(GestureDescription g){gestureBusy=false;}
            },handler);
            if(!accepted)gestureBusy=false;
        }catch(RuntimeException e){gestureBusy=false;}
    }
    private void send(GestureDescription.StrokeDescription stroke,int id,Runnable complete){
        gestureBusy=true;
        try{
            boolean accepted=dispatchGesture(new GestureDescription.Builder().addStroke(stroke).build(),new GestureResultCallback(){
                @Override public void onCompleted(GestureDescription g){try{complete.run();}catch(RuntimeException e){gestureBusy=false;if(valid(id))stop("タッチの継続に失敗しました");}}
                @Override public void onCancelled(GestureDescription g){gestureBusy=false;if(valid(id))stop("タッチ操作が中断されたため停止");}
            },handler);
            if(!accepted){gestureBusy=false;if(valid(id))stop("タッチ操作を開始できませんでした");}
        }catch(RuntimeException e){gestureBusy=false;if(valid(id))stop("タッチ操作でエラーが発生しました");}
    }
}
