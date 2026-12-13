package jp.local.skymacro;
public final class RouteCodec {
    public static final int MAX=24;
    public static String encode(MacroConfig.Step[] steps){
        StringBuilder b=new StringBuilder();
        for(var s:steps){
            if(b.length()>0)b.append(';');
            b.append(s.tap()?1:0).append(',').append(s.angle()).append(',').append(s.duration()).append(',').append(s.distance()).append(',').append(s.x()).append(',').append(s.y()).append(',').append(s.waitAfter());
        }
        return b.toString();
    }
    public static MacroConfig.Step[] decode(String raw,MacroConfig.Step[] defaults){
        if(raw==null||raw.isEmpty())return defaults;
        try{
            String[] rows=raw.split(";",-1);
            if(rows.length>MAX)return defaults;
            MacroConfig.Step[] out=new MacroConfig.Step[rows.length];
            for(int i=0;i<rows.length;i++){
                String[] a=rows[i].split(",",-1);
                if(a.length!=7)return defaults;
                int[] v=new int[7];for(int j=0;j<7;j++)v[j]=Integer.parseInt(a[j]);
                if(v[0]<0||v[0]>1||v[1]<0||v[1]>359||v[2]<1||v[2]>(v[0]==1?5000:10000)||v[6]<0||v[6]>30000)return defaults;
                if(v[0]==1?(v[4]<100||v[4]>9900||v[5]<100||v[5]>9900):(v[3]<100||v[3]>3000))return defaults;
                out[i]=new MacroConfig.Step(v[0]==1,v[1],v[2],v[3],v[4],v[5],v[6]);
            }
            return out;
        }catch(RuntimeException e){return defaults;}
    }
}
