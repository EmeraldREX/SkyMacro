package jp.local.skymacro;

/** Detect the reward dialogue using its dark translucent panel and bright
 * text, not the chest or a particular item name. Reference: 1280x2048. */
public final class RewardDetector {
    private RewardDetector(){}
    public static boolean visible(MapDetector.Pixels p){
        int panel=0;
        for(int y:new int[]{1530,1580,1600,1700,1750,1790})
            for(int x:new int[]{220,350,500,640,800,930}){
                int c=p.get(x,y),r=(c>>16)&255,g=(c>>8)&255,b=c&255;
                if(r>=35&&r<=105&&g>=55&&g<=120&&b>=45&&b<=130&&Math.abs(g-b)<=35&&g>=r-5)panel++;
            }
        if(panel<29)return false;
        int bright=0;
        for(int y=1625;y<=1690;y+=3)for(int x=230;x<=1030;x+=3){
            int c=p.get(x,y),r=(c>>16)&255,g=(c>>8)&255,b=c&255;
            if(r>190&&g>170&&(b>170||r-b>50))bright++;
        }
        return bright>=100;
    }
}
