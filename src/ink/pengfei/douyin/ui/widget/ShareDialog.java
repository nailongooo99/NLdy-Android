package ink.pengfei.douyin.ui.widget;

import android.app.Activity;
import android.content.Intent;
import android.widget.Toast;
import ink.pengfei.douyin.model.Aweme;

/** 手机端使用 Android 原生分享面板分享当前视频链接。 */
public final class ShareDialog {
    private ShareDialog() { }

    public static void show(Activity activity, Aweme video) {
        if (activity == null || activity.isFinishing() || video == null
                || video.id == null || video.id.isEmpty()) return;
        String url = (video.images ? "https://www.douyin.com/note/" : "https://www.douyin.com/video/") + video.id;
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, url);
        try {
            activity.startActivity(Intent.createChooser(send, "分享视频"));
        } catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(activity, "没有可用的分享应用", Toast.LENGTH_SHORT).show();
        }
    }
}
