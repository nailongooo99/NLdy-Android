package ink.pengfei.douyin.ui;

/** JVM regression tests for shared gesture threshold and seek-position logic. */
public class PlaybackGestureTest {
    private static int checks;
    private static void check(boolean condition, String label) {
        checks++;
        if (!condition) throw new AssertionError(label);
    }

    public static void main(String[] args) {
        for (int w : new int[]{320, 360, 412, 1080}) {
            check(PlaybackGesture.side(0, w), "left edge " + w);
            check(PlaybackGesture.side(w * .25f, w), "left quarter " + w);
            check(!PlaybackGesture.side(w * .5f, w), "center " + w);
            check(PlaybackGesture.side(w * .75f, w), "right quarter " + w);
            check(PlaybackGesture.side(w, w), "right edge " + w);
            check(!PlaybackGesture.side(w + 1, w), "outside " + w);
        }
        check(!PlaybackGesture.side(0, 0), "zero width");
        check(PlaybackGesture.pinch(100, 125, 24) == 1, "spread enters clear screen");
        check(PlaybackGesture.pinch(150, 120, 24) == -1, "pinch restores controls");
        check(PlaybackGesture.pinch(100, 117, 10) == 0, "ratio dead zone");
        check(PlaybackGesture.pinch(20, 25, 24) == 0, "absolute dead zone");
        check(PlaybackGesture.pinch(0, 100, 24) == 0, "invalid span");
        check(PlaybackGesture.progress(-50, 0, 300, 1000) == 0, "clamp start");
        check(PlaybackGesture.progress(150, 0, 300, 1000) == 500, "middle");
        check(PlaybackGesture.progress(350, 0, 300, 1000) == 1000, "clamp end");
        check(PlaybackGesture.progress(10, 10, 10, 1000) == 0, "zero track");
        check(PlaybackGesture.seekPosition(0, 1000, 60000) == 0, "seek start");
        check(PlaybackGesture.seekPosition(500, 1000, 60000) == 30000, "seek midpoint");
        check(PlaybackGesture.seekPosition(1000, 1000, 60000) == 59999, "seek just before end");
        check(PlaybackGesture.seekPosition(1100, 1000, 60000) == 59999, "overflow clamp");
        check(PlaybackGesture.seekPosition(-10, 1000, 60000) == 0, "negative clamp");
        check(PlaybackGesture.seekPosition(500, 1000, 0) == 0, "unknown duration");
        check(PlaybackGesture.seekPosition(500, 1000, 1) == 0, "very short video");
        check(PlaybackGesture.seekPosition(250, 1000, 86400000L) == 21600000L, "long duration");
        for (boolean locked : new boolean[]{false,true}) {
            check(PlaybackGesture.nextSpeedLock(locked,PlaybackGesture.speedIntent(5,-80,64),false),"up locks");
            check(!PlaybackGesture.nextSpeedLock(locked,PlaybackGesture.speedIntent(5,80,64),false),"down unlocks");
            check(PlaybackGesture.nextSpeedLock(locked,PlaybackGesture.speedIntent(100,-80,64),false)==locked,"horizontal keeps");
            check(PlaybackGesture.nextSpeedLock(locked,PlaybackGesture.speedIntent(0,-64,64),false)==locked,"threshold keeps");
            check(PlaybackGesture.nextSpeedLock(locked,PlaybackGesture.speedIntent(0,80,64),true)==locked,"cancel keeps");
            check(PlaybackGesture.nextSpeedLock(locked,PlaybackGesture.speedIntent(Float.NaN,80,64),false)==locked,"invalid keeps");
        }
        check(PlaybackGesture.showPrimaryChrome(true,true,false,false,false),"current item always visible");
        check(!PlaybackGesture.showPrimaryChrome(false,true,false,false,false),"inactive slot");
        check(!PlaybackGesture.showPrimaryChrome(true,false,false,false,false),"empty item");
        check(!PlaybackGesture.showPrimaryChrome(true,true,true,false,false),"standby");
        check(!PlaybackGesture.showPrimaryChrome(true,true,false,true,false),"released");
        check(!PlaybackGesture.showPrimaryChrome(true,true,false,false,true),"overlay");
        System.out.println("PASS: " + checks + " playback gesture and seek checks.");
    }
}
