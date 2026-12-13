package jp.local.skymacro;

import java.util.ArrayList;

/** Finite single-stroke path. Android traverses path length at a constant rate.
 * Tiny closed loops allocate time near the start/end without continuing a pointer
 * across separate gestures. Endpoint variation is bounded to one physical pixel. */
public final class GesturePlan {
    public final float[] xy;
    public final int duration;
    private GesturePlan(float[] xy,int duration){this.xy=xy;this.duration=duration;}
    public static GesturePlan build(int width,int height,int dx,int dy,int holdMs){
        if(width<=0||height<=0||holdMs<1||holdMs>3000||Math.abs(dx)>1||Math.abs(dy)>1||(dx==0&&dy==0))throw new IllegalArgumentException();
        float sx=Math.round(width*.50f), sy=Math.round(height*.65f);
        double dist=width*.10;
        double factor=dx!=0&&dy!=0?Math.sqrt(.5):1;
        float ex=Math.round(sx+dx*dist*factor),ey=Math.round(sy+dy*dist*factor);
        double length=Math.hypot(ex-sx,ey-sy);
        ArrayList<Float> p=new ArrayList<>();
        add(p,sx,sy);
        dwell(p,sx,sy,length*100/80);
        add(p,ex,ey);
        dwell(p,ex,ey,length*holdMs/80);
        float[] points=new float[p.size()];for(int i=0;i<points.length;i++)points[i]=p.get(i);
        return new GesturePlan(points,100+80+holdMs);
    }
    private static void add(ArrayList<Float> p,float x,float y){p.add(x);p.add(y);}
    private static void dwell(ArrayList<Float> p,float x,float y,double distance){
        int pairs=(int)Math.floor(distance/2);
        for(int i=0;i<pairs;i++){add(p,x+1,y);add(p,x,y);}
        float rest=(float)(distance-2*pairs)/2;
        if(rest>0){add(p,x+rest,y);add(p,x,y);}
    }
}
