package jp.local.skymacro;

/** Coordinates refer to the supplied 1280 x 2048 screenshots, including system bars. */
public final class MapDetector {
    private MapDetector() {}
    public static final int UNKNOWN = 0, CORRIDOR = 1, TREASURE = 2;
    public interface Pixels { int get(int x, int y); }
    public record Frame(int map, String floor, boolean reward) { public Frame(int map,String floor){this(map,floor,false);} }
    public static boolean white(int c) { return ((c >> 16) & 255) > 170 && ((c >> 8) & 255) > 170 && (c & 255) > 170; }
    public static boolean dark(int c) { return ((c >> 16) & 255) < 110 && ((c >> 8) & 255) < 110 && (c & 255) < 110; }
    public static Frame detect(Pixels p) {
        int a=p.get(317,41), b=p.get(338,41), c=p.get(346,45), d=p.get(327,38), e=p.get(327,44);
        int map=UNKNOWN;
        if (white(a) && white(b) && white(c) && dark(d) && dark(e)) map=CORRIDOR;
        if (dark(a) && dark(b) && dark(c) && white(d) && white(e)) map=TREASURE;
        if (map == UNKNOWN) return new Frame(map, "");
        for (int[] q : ANCHORS) {
            if (q[2] == 1 ? !white(p.get(q[0],q[1])) : !dark(p.get(q[0],q[1]))) return new Frame(UNKNOWN, "");
        }
        boolean reward=map==TREASURE && RewardDetector.visible(p);
        // A chest can cover both of the old loading probes. The valid title
        // and a bright side region distinguish it from a full loading fade.
        if(!reward && dark(p.get(500,900)) && dark(p.get(750,1000))
                && dark(p.get(250,850)) && dark(p.get(950,850))) return new Frame(UNKNOWN,"");
        StringBuilder key=new StringBuilder();
        for(int y=25;y<=49;y+=2) for(int x=392;x<=685;x+=2) key.append(white(p.get(x,y))?'1':'0');
        return new Frame(map,key.toString(),reward);
    }
    public static boolean sameFloor(Frame a, Frame b) {
        if(a == null || b == null || a.map()==UNKNOWN || a.map()!=b.map() || a.floor().length()!=b.floor().length()) return false;
        int diff=0;
        for(int i=0;i<a.floor().length();i++) if(a.floor().charAt(i)!=b.floor().charAt(i) && ++diff>=8) return false;
        return true;
    }
    private static final int[][] ANCHORS = {{259,29,1},{275,29,1},{295,29,1},{291,35,1},{291,41,1},{259,47,1},{255,29,0},{255,35,0},{255,41,0},{263,41,0},{279,41,0},{287,41,0}};
}
