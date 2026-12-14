package jp.local.skymacro;

import android.content.SharedPreferences;
import android.util.Xml;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Explicit user-selected local files; never exports diagnostic logs or account data. */
final class SettingsBackup {
    static final String[] ROUTES={"route_corridor","route_approach","route_exit"};
    private static final int LIMIT=131072;
    private static boolean isRoute(String k){return Arrays.asList(ROUTES).contains(k);}
    static String exportSettings(SharedPreferences p)throws Exception{
        JSONObject root=new JSONObject(), values=new JSONObject();
        root.put("format","SkyMacro-settings-v1");
        Map<String,?> all=p.getAll();
        for(String k:MacroConfig.FIELDS.keySet())if(all.get(k) instanceof Integer)values.put(k,all.get(k));
        if(all.get("interval") instanceof Integer)values.put("interval",all.get("interval"));
        for(String k:ROUTES)if(all.get(k) instanceof String)values.put(k,all.get(k));
        root.put("settings",values);return root.toString(2);
    }
    static void restore(SharedPreferences p,InputStream in)throws Exception{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        byte[] buffer=new byte[4096];int n;
        while((n=in.read(buffer))!=-1){if(bytes.size()+n>LIMIT)throw new IOException("too large");bytes.write(buffer,0,n);}
        String raw=new String(bytes.toByteArray(),StandardCharsets.UTF_8).replaceFirst("^\uFEFF","").trim();
        Map<String,Object> values=new LinkedHashMap<>();
        if(raw.startsWith("{")){
            JSONObject root=new JSONObject(raw);
            if(!"SkyMacro-settings-v1".equals(root.getString("format")))throw new IOException("format");
            JSONObject data=root.getJSONObject("settings");
            for(Iterator<String> keys=data.keys();keys.hasNext();){String k=keys.next();if(MacroConfig.FIELDS.containsKey(k)||"interval".equals(k)||isRoute(k))values.put(k,data.get(k));}
        }else if(raw.startsWith("<")){
            XmlPullParser x=Xml.newPullParser();
            x.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL,false);
            x.setInput(new StringReader(raw));
            x.nextTag();x.require(XmlPullParser.START_TAG,null,"map");
            while(x.nextTag()==XmlPullParser.START_TAG){
                String k=x.getAttributeValue(null,"name"), tag=x.getName();
                if("int".equals(tag)&&(MacroConfig.FIELDS.containsKey(k)||"interval".equals(k))){
                    values.put(k,Integer.valueOf(x.getAttributeValue(null,"value")));x.nextTag();
                }else if("string".equals(tag)&&isRoute(k)){values.put(k,x.nextText());}
                else {int depth=x.getDepth();while(x.next()!=XmlPullParser.END_DOCUMENT){if(x.getEventType()==XmlPullParser.END_TAG&&x.getDepth()==depth)break;}}
            }
            x.require(XmlPullParser.END_TAG,null,"map");
        }else throw new IOException("format");
        if(values.isEmpty())throw new IOException("empty");
        // Validate every recognized value before changing any preference.
        for(var e:values.entrySet()){
            String k=e.getKey();Object v=e.getValue();
            if(isRoute(k)){
                if(!(v instanceof String))throw new IOException("route");
                MacroConfig.Step[] invalid=new MacroConfig.Step[0];
                MacroConfig.Step[] decoded=RouteCodec.decode((String)v,invalid);
                if(decoded.length==0)throw new IOException("invalid route");
                if(!"route_corridor".equals(k))for(var step:decoded)if(step.tap())throw new IOException("invalid movement route");
            }else{
                if(!(v instanceof Integer))throw new IOException("number");
                int i=(Integer)v;
                if("interval".equals(k)){if(i<0||i>2000)throw new IOException("interval");}
                else {var f=MacroConfig.FIELDS.get(k);if(i<f.min()||i>f.max())throw new IOException("range");}
            }
        }
        SharedPreferences.Editor e=p.edit();
        for(String k:MacroConfig.FIELDS.keySet())e.remove(k);
        for(String k:ROUTES)e.remove(k);
        e.remove("interval");
        for(var entry:values.entrySet()){
            if(entry.getValue() instanceof Integer)e.putInt(entry.getKey(),(Integer)entry.getValue());
            else e.putString(entry.getKey(),(String)entry.getValue());
        }
        e.putBoolean("treasureCenterMigrationV014",true);
        if(!e.commit())throw new IOException("save failed");
    }
}
