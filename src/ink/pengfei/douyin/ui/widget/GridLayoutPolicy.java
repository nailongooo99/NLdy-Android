package ink.pengfei.douyin.ui.widget;

/** Pure responsive grid sizing. Requested columns are retained whenever they physically fit. */
public final class GridLayoutPolicy {
    public static final int DEFAULT = 3;
    private GridLayoutPolicy() {}
    public static int normalize(int value) { return Math.max(2, Math.min(5,value)); }
    public static int columns(int widthPx,float density,int requested) {
        float d = density > 0 && !Float.isInfinite(density) ? density : 1f;
        int n = normalize(requested);
        while (n > 1 && widthPx < n * Math.max(1,Math.round(36*d))) n--;
        return n;
    }
    public static int gap(int widthPx,float density,int columns) {
        if (columns <= 1) return 0;
        return Math.min(Math.round((columns>=4?4:8)*density),
            Math.max(0,(widthPx-columns*Math.round(8*density))/(columns-1)));
    }
    public static int cardDp(int widthPx,float density,int columns,int gap) {
        float d = density > 0 && !Float.isInfinite(density) ? density : 1f;
        int w = Math.max(1,(int)Math.floor((widthPx-gap*(columns-1))/(columns*d)-4));
        while (w>1 && columns*Math.round((w+4)*d)+gap*(columns-1)>widthPx) w--;
        return w;
    }
}
