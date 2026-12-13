package jp.local.skymacro;
import android.content.SharedPreferences;

/** Only migrate old stock skill coordinates; keep custom coordinates intact. */
final class TreasureSettings {
    private TreasureSettings(){}
    static void migrate(SharedPreferences p){
        if(p.getBoolean("treasureCenterMigrationV014",false))return;
        SharedPreferences.Editor e=p.edit();
        int x=p.getInt("t1X",5833),y=p.getInt("t1Y",1777);
        if(x==5833&&y==1777){e.putInt("t1X",5000).putInt("t1Y",5000);}
        if(!p.contains("t0Wait")||p.getInt("t0Wait",100)==100)e.putInt("t0Wait",350);
        if(!p.contains("t1Duration")||p.getInt("t1Duration",80)==80)e.putInt("t1Duration",150);
        e.putBoolean("treasureCenterMigrationV014",true).apply();
    }
}
