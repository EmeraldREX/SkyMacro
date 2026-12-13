package jp.local.skymacro;
import android.content.SharedPreferences;
final class RouteStore {
    static MacroConfig.Step[] read(SharedPreferences p,String name,MacroConfig.Step[] defaults){
        return RouteCodec.decode(p.getString("route_"+name,""),defaults);
    }
}
