package ink.pengfei.douyin.ui;

/** Pure bounded sampling policy for the native View-to-COUI backdrop bridge. */
public final class DockCapturePolicy {
    private DockCapturePolicy() {}
    public static final class Plan {
        public final int width,height;
        public final float scaleX,scaleY;
        public Plan(int physicalWidth,int physicalHeight,boolean lowRam) {
            int w=Math.max(1,physicalWidth),h=Math.max(1,physicalHeight);
            float scale=Math.min(1f,Math.min((lowRam?360f:540f)/w,(lowRam?100f:150f)/h));
            width=Math.max(1,Math.round(w*scale));
            height=Math.max(1,Math.round(h*scale));
            scaleX=width/(float)w;
            scaleY=height/(float)h;
        }
    }
    public static int interval(boolean live,boolean lowRam) {
        return live?(lowRam?300:170):(lowRam?84:42);
    }
}
