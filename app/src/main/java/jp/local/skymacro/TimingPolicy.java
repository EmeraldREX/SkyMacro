package jp.local.skymacro;
public final class TimingPolicy {
    private TimingPolicy(){}
    public static boolean fastNext(boolean corridor,int next,int length,boolean enabled){
        return enabled&&corridor&&next>=0&&next<length;
    }
    public static long routeWait(int wait,boolean last,int extra){return (long)wait+(last?extra:0);}
    public static long rewardWait(int wait,int retry){return Math.max(wait,retry);}
    public static long captureRemaining(long now,long last,int poll){return Math.max(0,poll-(now-last));}
    public static long waitRemaining(long now,long completed,long wait){return Math.max(0,wait-(now-completed));}
}
