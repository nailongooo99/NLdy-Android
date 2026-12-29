package ink.pengfei.douyin.ui;

/** Pure calculation layer for adaptive Sheet geometry and material contrast. */
public final class GlassPolicy {
    private GlassPolicy() {}
    public static final class SheetSize {
        public final int width, height;
        public final boolean side;
        private SheetSize(int w, int h, boolean side) {
            width=w; height=h; this.side=side;
        }
    }
    public static SheetSize sheet(int width, int height, float density) {
        if (!(density > 0) || Float.isInfinite(density)) density=1f;
        int margin = Math.round(8*density);
        int availableWidth = Math.max(1,width-2*margin);
        int availableHeight = Math.max(1,height-2*margin);
        boolean side = width >= Math.round(600*density) && width > height;
        int w = side ? Math.min(Math.round(440*density), Math.min(availableWidth, Math.max(1,width/2))) : availableWidth;
        int h = side ? availableHeight : Math.min(availableHeight,
                Math.max(Math.round(220*density), Math.round(height*.66f)));
        return new SheetSize(Math.max(1,w),Math.max(1,h),side);
    }
    public static int blendChannel(int from, int to, float ratio) {
        float t = Float.isNaN(ratio) ? 0f : Math.min(1,Math.max(0,ratio));
        return Math.max(0, Math.min(255, Math.round(from*(1-t)+to*t)));
    }
    public static int pixel(float fraction, int dimension) {
        return dimension <= 1 ? 0 : Math.max(0, Math.min(dimension-1, Math.round(fraction*(dimension-1))));
    }
}
