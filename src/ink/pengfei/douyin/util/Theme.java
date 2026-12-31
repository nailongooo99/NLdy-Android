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
    private Theme() {}

    public static int bg(Context c) { return ink.pengfei.douyin.ui.Ui.BG; }
    public static int card(Context c) { return ink.pengfei.douyin.ui.Ui.SURFACE; }
    public static int text(Context c) { return ink.pengfei.douyin.ui.Ui.TEXT; }
    public static int sub(Context c) { return ink.pengfei.douyin.ui.Ui.TEXT_2; }
    public static int line(Context c) { return ink.pengfei.douyin.ui.Ui.SEPARATOR; }
    public static int soft(Context c) { return ink.pengfei.douyin.ui.Ui.SURFACE_2; }

    /** Apply before onCreate inflates framework controls; called again when appearance changes. */
    public static void prepareTheme(Activity a) {
        ink.pengfei.douyin.ui.Ui.applyTheme(a);
        a.setTheme(ink.pengfei.douyin.ui.Ui.dark()
                ? ink.pengfei.douyin.R.style.AppTheme : ink.pengfei.douyin.R.style.AppThemeLight);
    }

    public static void applyWindow(Activity a) {
        prepareTheme(a);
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
            w.setNavigationBarColor(android.graphics.Color.BLACK);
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
