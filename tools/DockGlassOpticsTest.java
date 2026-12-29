package ink.pengfei.douyin.ui;

import java.util.Arrays;

public final class DockGlassOpticsTest {
    private static int checks;
    private static void check(boolean ok,String label) {
        if(!ok)throw new AssertionError(label);
        checks++;
    }
    static int[] render(DockGlassOptics.Plan p,int[] src,boolean dark) {
        int[] out=new int[p.outputLength()];
        DockGlassOptics.render(p,src,new int[src.length],new int[src.length],out,dark);
        return out;
    }
    public static void main(String[] args) {
        int[][] sizes={{1,1},{100,30},{280,64},{360,64},{1080,192},{1440,256},{3000,180},{600,700}};
        for(int[] size:sizes)for(float d:new float[]{1f,2f,3f,Float.NaN})for(boolean low:new boolean[]{false,true}) {
            DockGlassOptics.Plan p=new DockGlassOptics.Plan(size[0],size[1],d,low);
            check(p.width>=1 && p.height>=1 && p.width<=300 && p.height<=80,"bounded sample geometry");
            check(p.pad>=3 && p.pad<=16 && p.inputLength()<=332*112,"bounded memory");
            check(p.scaleX>0 && p.scaleY>0 && p.blurRadius>=1 && p.blurRadius<=5,"positive optical scales");
        }
        DockGlassOptics.Plan p=new DockGlassOptics.Plan(1080,192,3,false);
        check(p.width==180&&p.height==32,"density-independent capture");
        check(DockGlassOptics.displacement(p,p.width*.5f,p.height*.5f)<.001f,"neutral center");
        check(DockGlassOptics.displacement(p,p.width*.5f,1f)>1f,"edge refraction");
        check(Math.abs(DockGlassOptics.displacement(p,p.width*.5f,1f)-
                DockGlassOptics.displacement(p,p.width*.5f,p.height-1f))<.001f,"symmetric refraction");
        check(DockGlassOptics.interval(false,false)<DockGlassOptics.interval(true,false),"live slower");
        check(DockGlassOptics.interval(true,false)<DockGlassOptics.interval(true,true),"low memory slower");
        int[] c={0xFF000000,0xFFFFFFFF,0xFFFF0000,0xFF00FF00};
        check(DockGlassOptics.bilinear(c,2,2,-3,-4)==c[0],"sample clamp min");
        check(DockGlassOptics.bilinear(c,2,2,99,99)==c[3],"sample clamp max");
        check((DockGlassOptics.bilinear(c,2,2,.5f,0)&255)==128,"bilinear midpoint");
        int n=p.inputLength(),w=p.sourceWidth,h=p.sourceHeight;
        int[] source=new int[n],tmp=new int[n],blur=new int[n];
        Arrays.fill(source,0xFF537D91);
        DockGlassOptics.blur(source,tmp,blur,w,h,p.blurRadius);
        check(Arrays.equals(source,blur),"constant blur identity");
        for(boolean dark:new boolean[]{false,true}) {
            int[] flat=render(p,source,dark);
            check(flat[0]==flat[flat.length-1],"flat scene uniform");
            check(DockGlassOptics.contrast(flat[0],dark)>=5.48,"readable backdrop");
        }
        // Real moving page pattern, including the padding beyond the capsule.
        for(int y=0;y<h;y++)for(int x=0;x<w;x++) source[y*w+x]=
                0xff000000 | ((x*11+y*7)%256)<<16 | ((x*3+y*17)%256)<<8 | ((x*7+y*5)%256);
        DockGlassOptics.blur(source,tmp,blur,w,h,p.blurRadius);
        check(!Arrays.equals(source,blur),"actual blur, not color swatch");
        int[] darkOut=render(p,source,true),lightOut=render(p,source,false);
        check(!Arrays.equals(darkOut,lightOut),"theme-specific face");
        check(darkOut[4]!=darkOut[darkOut.length/2],"spatial variation");
        int changedEdge=0,stableCenter=0;
        for(int y=0;y<p.height;y++)for(int x=0;x<p.width;x++){
            int index=y*p.width+x;
            int plain=DockGlassOptics.face(blur[(y+p.pad)*w+x+p.pad],true);
            float dis=DockGlassOptics.displacement(p,x+.5f,y+.5f);
            if(dis>1f&&darkOut[index]!=plain)changedEdge++;
            if(dis==0&&darkOut[index]==plain)stableCenter++;
            if(DockGlassOptics.contrast(darkOut[index],true)<5.45 ||
                DockGlassOptics.contrast(lightOut[index],false)<5.45)
                throw new AssertionError("contrast bound");
        }
        check(changedEdge>10,"nontrivial refraction physically changes edge samples");
        check(stableCenter>10,"center preserves its undistorted frost");
        check(true,"all output pixels meet contrast bound");
        int[] shifted=new int[n];
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)shifted[y*w+x]=source[y*w+Math.max(0,x-7)];
        check(!Arrays.equals(darkOut,render(p,shifted,true)),"responds to background scroll");
        for(int color:new int[]{0,0xffffff,0xff0000,0x00ff00,0x0000ff,0x777777}) {
            for(boolean dark:new boolean[]{false,true}) {
                check(DockGlassOptics.contrast(DockGlassOptics.face(color,dark),dark)>=5.45,"light/dark text contrast");
            }
        }
        System.out.println("PASS: "+checks+" dock optical, sampling, scroll response, contrast and bounds checks.");
    }
}
