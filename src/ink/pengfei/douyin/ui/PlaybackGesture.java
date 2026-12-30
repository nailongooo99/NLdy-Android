package ink.pengfei.douyin.ui;

/** Pure gesture rules shared by touch handling and the JVM regression test. */
public final class PlaybackGesture {
    private PlaybackGesture() {}

    public enum SpeedIntent { KEEP, LOCK, UNLOCK }
    public static SpeedIntent speedIntent(float dx,float dy,float threshold) {
        if (Float.isNaN(dx) || Float.isInfinite(dx) || Float.isNaN(dy) || Float.isInfinite(dy) || Math.abs(dy) <= Math.max(1f,threshold)
                || Math.abs(dy) <= Math.abs(dx)) return SpeedIntent.KEEP;
        return dy < 0 ? SpeedIntent.LOCK : SpeedIntent.UNLOCK;
    }
    public static boolean nextSpeedLock(boolean locked,SpeedIntent intent,boolean cancelled) {
        if (cancelled || intent == SpeedIntent.KEEP) return locked;
        return intent == SpeedIntent.LOCK;
    }
    public static boolean showPrimaryChrome(boolean active,boolean item,boolean standby,boolean released,boolean overlay) {
        return active && item && !standby && !released && !overlay;
    }

    static boolean side(float x, float width) {
        return width > 0 && x >= 0 && x <= width && (x <= width * .25f || x >= width * .75f);
    }

    static int pinch(float initial, float current, float minChange) {
        if (initial <= 0 || current <= 0) return 0;
        float change = current - initial;
        if (change >= minChange && current >= initial * 1.18f) return 1;
        if (change <= -minChange && current <= initial * .82f) return -1;
        return 0;
    }

    static long seekPosition(int progress, int max, long duration) {
        if (duration <= 0 || max <= 0) return 0;
        return Math.min(duration - 1, Math.max(0L,
                Math.round(duration * (Math.max(0, Math.min(max, progress)) / (double) max))));
    }

    static int progress(float x, float left, float right, int max) {
        if (right <= left || max <= 0) return 0;
        return Math.round(Math.max(0f, Math.min(1f, (x - left) / (right - left))) * max);
    }
}
