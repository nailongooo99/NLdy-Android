package ink.pengfei.douyin.util;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

public final class Theme {
    public static final int RED = 0xFFFF4245;
    public static final int CYAN = 0xFF25F4EE;
    public static final int DARK_BG = 0xFF0B0B0F;
    public static final int DARK_CARD = 0xFF17171E;
    public static final int DARK_TEXT = 0xFFF4F4F7;
    public static final int DARK_SUB = 0xFF9B9BA5;
    private static final int BG = 0xFF0E0E12;
    private static final int LINE = 0xFF2A2A33;
    private static final int SOFT = 0xFF23232C;

    private Theme() {}

    public static int bg(Context c) { return ink.pengfei.douyin.ui.Ui.BG; }
    public static int card(Context c) { return ink.pengfei.douyin.ui.Ui.SURFACE; }
    public static int text(Context c) { return ink.pengfei.douyin.ui.Ui.TEXT; }
    public static int sub(Context c) { return ink.pengfei.douyin.ui.Ui.TEXT_2; }
    public static int line(Context c) { return ink.pengfei.douyin.ui.Ui.SEPARATOR; }
    public static int soft(Context c) { return ink.pengfei.douyin.ui.Ui.SURFACE_2; }

    public static void applyWindow(Activity a) {
        ink.pengfei.douyin.ui.Ui.applyTheme(a);
        Window w = a.getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        w.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        w.setStatusBarColor(ink.pengfei.douyin.ui.Ui.BG);
        w.setNavigationBarColor(ink.pengfei.douyin.ui.Ui.BG);
        w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(ink.pengfei.douyin.ui.Ui.BG));
        boolean light = Color.red(ink.pengfei.douyin.ui.Ui.BG) > 180;
        int flags = light ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR : 0;
        if (light && Build.VERSION.SDK_INT >= 26) {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        } else if (light) {
            // API 23–25 cannot render dark navigation-button icons.
            w.setNavigationBarColor(0xFF090A0D);
        }
        w.getDecorView().setSystemUiVisibility(flags);
    }

    public static GradientDrawable round(int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    public static GradientDrawable stroke(int fill, int strokeColor, float radius, int width) {
        GradientDrawable d = round(fill, radius);
        d.setStroke(width, strokeColor);
        return d;
    }
}
