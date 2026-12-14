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
    private int generation=0, step=0, width, height, failures=0, gestureSerial=0;
    private String target;
    private final java.util.ArrayDeque<String> history=new java.util.ArrayDeque<>();
    private String treasureTapStatus="未実行";
    private long runStarted;
    private int treasureTaps;
    private final RewardFlow rewardFlow=new RewardFlow();
    private MacroConfig.Step[] approach, exit;
    private boolean rewardTapInProgress=false;
    private long completedAt=-1, plannedWait=0;
    private String waitReason="";
    private long lastCapture=0, unknownSince=0, finishedSince=0, floorSince=0;
    private MapDetector.Frame floor, candidate;
    private MacroConfig config=new MacroConfig(MacroConfig.Field::def);
    private MacroConfig.Step[] corridor=config.corridor(), treasure=config.treasure();
    public void stopMacro(){stop("手動停止");}
    public void setControlVisible(boolean visible){if(control!=null)control.setVisibility(visible?android.view.View.VISIBLE:android.view.View.GONE);}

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
        try {wm.addView(control,p);} catch(RuntimeException e){recordStatus("操作ボタンを表示できませんでした");notifyUser("操作ボタンを表示できませんでした");}
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event){
        if(running && event.getEventType()==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED){
            // The accessibility overlay itself can emit window changes.
            CharSequence pkg=event.getPackageName();
            if(pkg!=null && !getPackageName().contentEquals(pkg) && !target.contentEquals(pkg) && !isSafe())
                stop("ゲーム画面から離れたため停止");
        }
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
        android.content.SharedPreferences prefs=getSharedPreferences("MainActivity",0);
        TreasureSettings.migrate(prefs);
        config=new MacroConfig(f->prefs.getInt(f.key(),MacroConfig.legacyWait(f.key())?prefs.getInt("interval",f.def()):f.def()));
        corridor=RouteStore.read(prefs,"corridor",config.corridor());
        treasure=config.treasure();
        approach=RouteStore.read(prefs,"approach",new MacroConfig.Step[]{treasure[0]});
        exit=RouteStore.read(prefs,"exit",new MacroConfig.Step[]{treasure[2]});
        rewardFlow.reset();rewardTapInProgress=false;completedAt=-1;plannedWait=0;history.clear();runStarted=SystemClock.uptimeMillis();treasureTaps=0;treasureTapStatus="宝物庫未認識";
        recordStatus("実行中");trace("開始：回廊高速モード="+config.get("fastCorridor")+" 画像認識間隔="+config.get("poll")+"ms");
        control.setText("停止");
        schedule(0,generation);
    }
    private void stop(String message){
        boolean was=running;
        running=false; generation++; target=null; floor=null; candidate=null;
        if(control!=null)control.setText("開始");
        if(message!=null){if(was)trace("停止："+message);recordStatus(message);if(was){android.util.Log.w("SkyMacro",message);notifyUser(message);}}
    }
    private void recordStatus(String s){getSharedPreferences("MainActivity",0).edit().putString("lastStatus",s).apply();}
    private void trace(String message){
        String line=String.format(java.util.Locale.ROOT,"+%.3fs %s",Math.max(0,SystemClock.uptimeMillis()-runStarted)/1000.0,message);
        history.addLast(line);while(history.size()>40)history.removeFirst();
        android.util.Log.d("SkyMacro",line);
        getSharedPreferences("MainActivity",0).edit().putString("history",String.join("\n",history)).putString("treasureTapStatus",treasureTapStatus).putInt("treasureTaps",treasureTaps).apply();
    }
    private String mapName(int map){return map==MapDetector.TREASURE?"宝物庫":map==MapDetector.CORRIDOR?"回廊":"不明";}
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
        long now=SystemClock.uptimeMillis(); long remaining=TimingPolicy.captureRemaining(now,lastCapture,config.get("poll"));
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
    private void failed(int id){if(!valid(id))return; if(++failures>=config.get("failures"))stop("画面取得に失敗しました。録画を停止して再試行してください");else schedule(config.get("retry"),id);}
    private void onFrame(MapDetector.Frame frame,int id){
        long now=SystemClock.uptimeMillis();
        if(frame.map()==MapDetector.UNKNOWN){
            candidate=null;
            if(unknownSince==0){unknownSince=now;trace("マップ不明・暗転待ち（次の操作は保留）");}
            if(now-unknownSince>config.get("unknown"))stop("マップを設定時間内に認識できなかったため停止");else schedule(config.get("poll"),id);
            return;
        }
        if(unknownSince!=0)trace("マップ認識復帰："+mapName(frame.map()));
        unknownSince=0;
        if(!MapDetector.sameFloor(floor,frame)){
            if(!MapDetector.sameFloor(candidate,frame)){candidate=frame;trace("階層確認中："+mapName(frame.map()));schedule(config.get("settle"),id);return;}
            rewardFlow.reset();rewardTapInProgress=false;
            if(frame.map()==MapDetector.TREASURE)treasureTapStatus="宝物庫認識・タップ待ち";
            floor=frame;candidate=null;step=0;finishedSince=0;floorSince=now;trace("階層確定："+mapName(frame.map())+"（操作を1番から開始）");
        }else candidate=null;
        if(floor.map()==MapDetector.TREASURE){
            RewardFlow.Decision decision=rewardFlow.observe(frame.reward(),config.get("rewardMaxAttempts"));
            if(decision==RewardFlow.Decision.FAIL){
                stop("獲得メッセージが閉じないため停止（タップ試行上限）");return;
            }
            if(decision==RewardFlow.Decision.TAP){
                rewardTapInProgress=true;
                treasureTapStatus="獲得メッセージ検出・閉じる操作";
                trace("獲得メッセージ検出：クリック "+(rewardFlow.attempts()+1)+"回目");
                try{tap(new MacroConfig.Step(true,0,config.get("t1Duration"),0,config.get("rewardX"),config.get("rewardY"),config.get("t1Wait")),id);}
                catch(RuntimeException e){stop("獲得メッセージのタップ作成に失敗");}
                return;
            }
            if(decision==RewardFlow.Decision.VERIFY){schedule(config.get("poll"),id);return;}
            if(decision==RewardFlow.Decision.EXIT && rewardFlow.takeJustCleared()){
                treasureTapStatus="獲得メッセージ消失を確認";
                trace("獲得メッセージ消失：出口移動へ");step=0;floorSince=now;
            }
            if(now-floorSince>config.get("floorLimit")){stop(decision==RewardFlow.Decision.APPROACH?"宝取得画面が現れないため停止":"宝物庫から移動できないため停止");return;}
            MacroConfig.Step[] route=decision==RewardFlow.Decision.EXIT?exit:approach;
            step=Math.min(step,route.length-1);
            execute(route[step],id);return;
        }
        if(now-floorSince>config.get("floorLimit")){stop("同一階層の滞在上限に達したため停止");return;}
        if(step>=corridor.length){
            if(finishedSince==0)finishedSince=now;
            if(now-finishedSince>config.get("exitLimit"))stop("次の階層に移動できなかったため停止");else schedule(config.get("poll"),id);
            return;
        }
        execute(corridor[step],id);
    }
    private void execute(MacroConfig.Step action,int id){
        try{if(action.tap())tap(action,id);else move(action,id);}
        catch(IllegalArgumentException e){stop("スワイプ座標が画面外、または設定値が不正です");}
        catch(RuntimeException e){stop("移動操作の作成に失敗しました");}
    }
    private void afterAction(int id,MacroConfig.Step action){
        gestureBusy=false;
        if(!check(id))return;
        completedAt=SystemClock.uptimeMillis();
        trace(mapName(floor.map())+" "+(step+1)+"番 "+(action.tap()?"タップ":"移動")+" 完了 設定待機="+action.waitAfter()+"ms");
        if(rewardTapInProgress){
            rewardTapInProgress=false;rewardFlow.tapped();treasureTaps++;
            treasureTapStatus="タップ完了・メッセージ消失確認待ち";
            trace(treasureTapStatus);
            plannedWait=TimingPolicy.rewardWait(action.waitAfter(),config.get("rewardRetryDelay"));
            waitReason="獲得メッセージ確認";
            scheduleAfter(plannedWait,id,false);
            return;
        }
        if(floor.map()==MapDetector.CORRIDOR)step++;
        else if(rewardFlow.exiting())step=(step+1)%exit.length;
        else step=Math.min(step+1,approach.length-1);
        boolean isCorridor=floor.map()==MapDetector.CORRIDOR;
        boolean last=isCorridor && step==corridor.length;
        plannedWait=TimingPolicy.routeWait(action.waitAfter(),last,config.get("corridorEnd"));
        boolean fast=TimingPolicy.fastNext(isCorridor,step,corridor.length,config.get("fastCorridor")!=0);
        waitReason=fast?"高速・画像認識省略":last?"回廊終了・階層確認":"画像認識あり";
        scheduleAfter(plannedWait,id,fast);
    }
    /** Schedule relative to the completion callback, not after logging work. */
    private void scheduleAfter(long delay,int id,boolean fast){
        if(!valid(id))return;
        long remaining=TimingPolicy.waitRemaining(SystemClock.uptimeMillis(),completedAt,delay);
        handler.postDelayed(()->{
            if(!check(id))return;
            if(!fast){capture(id);return;}
            // Fast mode never crosses a planned floor boundary. Foreground and
            // residence timeout checks remain active; no intermediate screenshot.
            if(floor==null||floor.map()!=MapDetector.CORRIDOR||step>=corridor.length){capture(id);return;}
            if(SystemClock.uptimeMillis()-floorSince>config.get("floorLimit")){
                stop("同一階層の滞在上限に達したため停止");return;
            }
            execute(corridor[step],id);
        },remaining);
    }
    private void tap(MacroConfig.Step action,int id){
        float x=width*action.x()/10000f,y=height*action.y()/10000f;
        if(rewardTapInProgress)treasureTapStatus="獲得メッセージへタップ送信中";
        trace(mapName(floor.map())+" "+(step+1)+"番 タップ開始 X="+Math.round(x)+" Y="+Math.round(y)+" "+action.duration()+"ms");
        Path p=new Path(); p.moveTo(x,y);
        send(new GestureDescription.StrokeDescription(p,0,action.duration()),id,()->afterAction(id,action));
    }
    private void move(MacroConfig.Step action,int id){
        if(!check(id))return;
        GesturePlan plan=GesturePlan.build(width,height,action.angle(),action.duration(),config.get("startX"),config.get("startY"),action.distance(),config.get("startHold"),config.get("dragTime"));
        Path p=new Path();
        p.moveTo(plan.xy[0],plan.xy[1]);
        for(int i=2;i<plan.xy.length;i+=2) p.lineTo(plan.xy[i],plan.xy[i+1]);
        trace(mapName(floor.map())+" "+(step+1)+"番 移動開始 "+action.angle()+"度 "+action.duration()+"ms");
        // No continued strokes: Android always schedules the final ACTION_UP.
        send(new GestureDescription.StrokeDescription(p,0,plan.duration),id,()->afterAction(id,action));
    }
    private void send(GestureDescription.StrokeDescription stroke,int id,Runnable complete){
        if(!check(id))return;
        gestureBusy=true;
        int serial=++gestureSerial;
        Runnable watchdog=()->{
            if(serial!=gestureSerial||!gestureBusy)return;
            gestureBusy=false;gestureSerial++;
            if(valid(id))stop("タッチ操作の完了通知がタイムアウトしました");
        };
        handler.postDelayed(watchdog,stroke.getDuration()+config.get("watchdog"));
        try{
            if(completedAt>=0){
                long elapsed=SystemClock.uptimeMillis()-completedAt;
                trace("操作間隔（完了通知→次の入力送信） "+elapsed+"ms / 指定待機="+plannedWait+"ms / "+waitReason);
                completedAt=-1;
            }
            boolean accepted=dispatchGesture(new GestureDescription.Builder().addStroke(stroke).build(),new GestureResultCallback(){
                @Override public void onCompleted(GestureDescription g){
                    if(serial!=gestureSerial)return;
                    handler.removeCallbacks(watchdog);gestureBusy=false;
                    if(!valid(id))return;
                    try{complete.run();}catch(RuntimeException e){stop("タッチ完了後の処理でエラーが発生しました");}
                }
                @Override public void onCancelled(GestureDescription g){
                    if(serial!=gestureSerial)return;
                    handler.removeCallbacks(watchdog);gestureBusy=false;
                    if(valid(id))stop("タッチ操作が中断されたため停止");
                }
            },handler);
            if(!accepted){handler.removeCallbacks(watchdog);gestureBusy=false;if(valid(id))stop("タッチ操作を開始できませんでした");}
        }catch(RuntimeException e){handler.removeCallbacks(watchdog);gestureBusy=false;if(valid(id))stop("タッチ操作でエラーが発生しました");}
    }
}
