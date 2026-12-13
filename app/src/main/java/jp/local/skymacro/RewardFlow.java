package jp.local.skymacro;
/** Explicit visual confirmation: a delivered Android tap is not proof of dismissal. */
public final class RewardFlow {
    public enum Decision { APPROACH,TAP,VERIFY,EXIT,FAIL }
    private int attempts, clearFrames;
    private boolean seen,exiting,justCleared;
    public void reset(){attempts=clearFrames=0;seen=exiting=justCleared=false;}
    public int attempts(){return attempts;}
    public boolean exiting(){return exiting;}
    public boolean takeJustCleared(){boolean b=justCleared;justCleared=false;return b;}
    public void tapped(){attempts++;}
    public Decision observe(boolean visible,int maxAttempts){
        if(visible){
            if(exiting){attempts=0;exiting=false;}
            seen=true;clearFrames=0;
            return attempts>=maxAttempts?Decision.FAIL:Decision.TAP;
        }
        if(exiting)return Decision.EXIT;
        if(!seen)return Decision.APPROACH;
        if(++clearFrames<2)return Decision.VERIFY;
        exiting=true;justCleared=true;return Decision.EXIT;
    }
}
