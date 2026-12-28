package ink.pengfei.douyin.ui;

/** Pure gesture rules shared by touch handling and the JVM regression test. */
final class PlaybackGesture {
    private PlaybackGesture() {}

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
