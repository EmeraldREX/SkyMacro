package jp.local.skymacro;

import java.util.ArrayList;

/** One finite stroke, preserving separate nominal drag and hold timing. */
public final class GesturePlan {
    public final float[] xy;
    public final int duration;
    private GesturePlan(float[] xy,int duration){this.xy=xy;this.duration=duration;}
    public static GesturePlan build(int width,int height,int dx,int dy,int holdMs){
        if(Math.abs(dx)>1||Math.abs(dy)>1||(dx==0&&dy==0))throw new IllegalArgumentException();
        int angle=Math.floorMod((int)Math.round(Math.toDegrees(Math.atan2(dx,-dy))),360);
        return build(width,height,angle,holdMs,5000,6500,1000,100,80);
    }
    public static GesturePlan build(int width,int height,int angle,int holdMs,int x,int y,int distance,int startMs,int dragMs){
        if(width<=2||height<=2||angle<0||angle>=360||holdMs<1||holdMs>10000||startMs<0||startMs>2000||dragMs<50||dragMs>2000||distance<100||distance>3000)throw new IllegalArgumentException();
        float sx=Math.round(width*x/10000.0),sy=Math.round(height*y/10000.0);
        double dist=width*distance/10000.0,a=Math.toRadians(angle);
        float ex=Math.round(sx+Math.sin(a)*dist),ey=Math.round(sy-Math.cos(a)*dist);
        if(sx<0||sx>=width||sy<0||sy>=height||ex<0||ex>=width||ey<0||ey>=height)throw new IllegalArgumentException("outside screen");
        double length=Math.hypot(ex-sx,ey-sy);
        if(length==0)throw new IllegalArgumentException();
        ArrayList<Float> p=new ArrayList<>();
        add(p,sx,sy);
        dwell(p,sx,sy,length*startMs/dragMs,width);
        add(p,ex,ey);
        dwell(p,ex,ey,length*holdMs/dragMs,width);
        float[] points=new float[p.size()];for(int i=0;i<points.length;i++)points[i]=p.get(i);
        return new GesturePlan(points,startMs+dragMs+holdMs);
    }
    private static void add(ArrayList<Float> p,float x,float y){p.add(x);p.add(y);}
    private static void dwell(ArrayList<Float> p,float x,float y,double distance,int width){
        float dir=x+1<width?1:-1;
        int pairs=(int)Math.floor(distance/2);
        for(int i=0;i<pairs;i++){add(p,x+dir,y);add(p,x,y);}
        float rest=(float)(distance-2*pairs)/2;
        if(rest>0){add(p,x+dir*rest,y);add(p,x,y);}
    }
}
