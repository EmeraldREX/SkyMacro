package jp.local.skymacro;

/** A treasure floor always completes approach then click before exit walking.
 * A bounded retry is only considered after a successful initial click and
 * after the caller has confirmed that the same floor is still active. */
public final class TreasureFlow {
    private int phase=0,retries=0;
    private long lastTap;
    public void reset(){phase=0;retries=0;lastTap=0;}
    public boolean hasTapped(){return phase==2;}
    public int next(long now,int retryDelay,int maxRetries){
        if(phase<2)return phase;
        if(retries<maxRetries && now-lastTap>=retryDelay)return 1;
        return 2;
    }
    public void completed(int action,long now){
        if(phase==0 && action==0){phase=1;return;}
        if(phase==1 && action==1){phase=2;lastTap=now;return;}
        if(phase==2 && action==1){retries++;lastTap=now;}
    }
}
