package ink.pengfei.douyin.ui;

import android.content.Context;
import android.graphics.Color;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.SurfaceView;
import android.view.TextureView;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.VideoSize;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.exoplayer.DefaultRenderersFactory;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.analytics.AnalyticsListener;
import androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy;

import ink.pengfei.douyin.App;
import ink.pengfei.douyin.model.Aweme;
import ink.pengfei.douyin.net.DouyinApi;
import ink.pengfei.douyin.ui.compose.WatchChromeView;
import ink.pengfei.douyin.ui.compose.WatchAmbientView;
import ink.pengfei.douyin.util.Async;
import ink.pengfei.douyin.util.Diag;
import ink.pengfei.douyin.util.Images;
import ink.pengfei.douyin.util.PlayProbe;
import ink.pengfei.douyin.util.PlayRoute;
import ink.pengfei.douyin.util.PlaybackMemory;
import ink.pengfei.douyin.util.VideoCache;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/** 全屏视频页：Media3 ExoPlayer (TextureView 无感切集预热 + SimpleCache) + 自动隐藏控制层。 */
public class VideoPage extends FrameLayout {
    public interface Listener {
        void onProgress(VideoPage page, long positionMs, long durationMs);
    }

    public interface Actions {
        void onLike();
        default void onFollow() {}
        default void onUserSeek() {}
        default void onVideoColors(int bottom, boolean lightTop) {}
        void onCollect();
        void onComments();
        void onShare();
        void onProfile();
        void onControls();
        default void onExitClean() {}
        default void onSpeedPicker() { onPlaybackSettings(); }
        void onPlaybackSettings();
        void onDanmakuSettings();
        void onSeek(int seconds);
        void onPlayPause();
        void onRotate();
        void onToggleFullscreen();
        void onExitToNavigation();
        void onPlaybackError(Aweme a);
        void onVideoPlaying();
        default void onQueuedNextAutoAdvanced(String mediaId, long oldPosMs) {}
        void onChromeHidden();
        void onChromeVisibilityChanged(boolean visible);
    }

    /** 抖音原生标志点赞红与收藏金星色。 */
    public static final int DOUYIN_RED = 0xFFFF4245;
    public static final int DOUYIN_GOLD = 0xFFFFD60A;

    private static final long CHROME_TIMEOUT_MS = 4500L;
    private static final long INFO_PREVIEW_TIMEOUT_MS = 4500L;
    private static final long LONG_LOADING_DELAY_MS = 1500L;
    /** 起播首次零流量死链快检窗口；若完全无字节返回则立即切源，有数据增长则按 STARTUP_WATCHDOG_MS 续期。 */
    private static final long STARTUP_FAST_FAIL_MS = 4500L;
    private static final long STARTUP_WATCHDOG_MS = 5500L;
    private static final long STARTUP_MAX_WAIT_MS = 25000L;
    /** 已起播后重新缓冲：真实字节与缓冲时长均无有效进展时才换源。 */
    private static final long REBUFFER_WATCHDOG_MS = 8500L;
    /** READY 但迟迟不出首帧（解码器/TextureView 异常）的兜底。 */
    private static final long FIRST_FRAME_WATCHDOG_MS = 8000L;
    private static final long MIN_BYTE_PROGRESS = 96L * 1024L;
    private static final long MIN_BUFFER_MS_PROGRESS = 1500L;
    /** 抖音 Web 时间轴弹幕按 32 秒分片，播放至分片末尾前 8 秒自动预取下一分片。 */
    private static final long DANMAKU_SEGMENT_MS = 32000L;
    private static final long DANMAKU_PREFETCH_AHEAD_MS = 8000L;

    /** 双解码器预热自适应开关：若老电视仅支持单路硬解导致后台预热失败，自动降级为仅磁盘缓存预载。 */
    private static boolean standbyDecoderAllowed = true;
    private static int standbyDecoderErrors = 0;

    private static void disableStandbyPermanently(String reason) {
        standbyDecoderAllowed = false;
        try {
            if (App.get() != null) App.get().store().setStandbyPreload(false);
        } catch (Throwable ignored) {}
        Diag.w("player", "standby-disabled-permanently reason=" + reason);
    }

    /** 双播放器预热：非低内存设备默认开启，遇到单路硬解报错或软解降级时自动永久关闭。 */
    public static boolean canUseStandbyDecoder() {
        if (!standbyDecoderAllowed || App.isLowRamDevice()) return false;
        try {
            return App.get() != null && App.get().store().standbyPreload();
        } catch (Throwable t) {
            return false;
        }
    }

    public Aweme item;
    private final android.widget.ImageView coverView;
    private final SurfaceView surfaceView;
    private final TextureView textureView;
    private final ProgressBar spinner;
    // Actual playback controls are now Kotlin / Compose. Decoder & lifecycle stay here.
    private final WatchChromeView watchChrome;
    private final WatchAmbientView ambient;
    private int rotationDegrees = 0;
    private int videoW = 0, videoH = 0;
    private int panelViewportWidth, panelViewportHeight;
    private TextView errorTitle;
    private TextView errorHint;
    private boolean clearScreen;
    private boolean overlayPinned;
    private boolean activeChromePage;
    private boolean temporarySpeed;
    private boolean sessionSpeedLocked;
    private ExoPlayer dragPlayer;
    private long dragGeneration, dragDuration;
    private boolean dragResume;
    private long lastColorSample;
    private boolean colorSamplePending;
    private final View errorBox;
    private final DanmakuView danmaku;
    private final List<DouyinApi.DanmakuEntry> timelineDanmaku = new ArrayList<>();
    private final Set<String> loadedDanmakuIds = new HashSet<>();
    private final Set<Integer> loadedDanmakuBuckets = new HashSet<>();
    private final Set<String> emittedDanmakuKeys = new HashSet<>();
    private final ArrayDeque<String> recentDanmakuTexts = new ArrayDeque<>(8);
    private int danmakuCursor;
    private long lastDanmakuMediaPos = -1L;
    private long danmakuServerTotal = -1L;
    private long danmakuGeneration;

    private ExoPlayer player;
    private List<String> urls = new ArrayList<>();
    private int urlIndex = 0;
    private String queuedNextId = "";
    private Aweme queuedNextAweme;
    private List<String> queuedNextUrls;
    private boolean prepared;
    private volatile boolean playingState;
    private boolean renderedFirstFrame;
    private boolean firstFrameReported;
    private boolean failed;
    private boolean wantPlay;
    private boolean userPaused;
    private boolean standbyMode;
    private boolean detailRefreshed;
    private boolean auto4kDowngraded;
    private int playbackRebuffers;
    private long itemGeneration;
    /** 播放地址预探测的代次：快速滑动时用来丢弃过期结果。 */
    private int probeGeneration;
    /** 预探测进行中：此时先不开播，避免 play() 抢跑后又按探测结果重建一次。 */
    private boolean probePending;
    private long restorePosition;
    private boolean released;
    private long attemptStarted;
    private final AtomicLong transferredBytes = new AtomicLong();
    private long lastStartupBytes;
    private long lastBufferedPosition;
    private long rebufferStartBytes;
    private long rebufferStartPosition;
    private long lastTickSec = -1;
    private boolean tickerRunning;
    private boolean chromeVisible = false;
    private boolean infoPreviewVisible = false;
    private boolean topBarVisible = false;
    private boolean spinnerScheduled;
    public boolean liked;
    public boolean collected;

    private Listener listener;
    private Actions actions;
    private Runnable ended;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable hideChromeTask = () -> {
        if (chromeVisible && !userPaused && wantPlay) hideChrome();
    };
    private final Runnable hideInfoPreviewTask = () -> {
        if (infoPreviewVisible && !chromeVisible && !userPaused) hideInfoPreview();
    };
    private final Runnable delayedSpinner = this::showDelayedSpinner;

    private void showCoverMask() {
        coverView.animate().cancel();
        coverView.setTranslationY(0f);
        coverView.setAlpha(1f);
        coverView.setVisibility(VISIBLE);
    }

    private void hideCoverMask() {
        coverView.animate().cancel();
        coverView.setTranslationY(0f);
        coverView.setAlpha(1f);
        coverView.setVisibility(GONE);
    }

    private void scheduleLoadingSpinner() {
        if (released || standbyMode || !wantPlay || failed
                || spinnerScheduled || spinner.getVisibility() == VISIBLE) return;
        spinnerScheduled = true;
        handler.postDelayed(delayedSpinner, LONG_LOADING_DELAY_MS);
    }

    private void showDelayedSpinner() {
        spinnerScheduled = false;
        if (released || standbyMode || !wantPlay || failed) return;
        if (!renderedFirstFrame || (player != null && player.getPlaybackState() == Player.STATE_BUFFERING)) {
            spinner.setVisibility(VISIBLE);
        }
    }

    private void hideLoadingSpinner() {
        spinnerScheduled = false;
        handler.removeCallbacks(delayedSpinner);
        spinner.setVisibility(GONE);
    }

    private final Runnable startupTimeout = () -> {
        if (player == null || released || standbyMode || !wantPlay || failed) return;
        if (prepared) return; // READY 后交给首帧 watchdog
        long now = SystemClock.elapsedRealtime();
        long elapsed = now - attemptStarted;
        long buffered = safeBufferedPosition(player);
        long bytes = transferredBytes.get();
        boolean zeroTraffic = bytes == 0L && buffered == 0L;
        boolean progressing = (bytes - lastStartupBytes >= MIN_BYTE_PROGRESS)
                || (buffered - lastBufferedPosition >= MIN_BUFFER_MS_PROGRESS);
        if (!zeroTraffic && progressing && elapsed < STARTUP_MAX_WAIT_MS) {
            lastStartupBytes = bytes;
            lastBufferedPosition = buffered;
            scheduleStartupWatchdog(STARTUP_WATCHDOG_MS);
            return;
        }
        Diag.w("player", "startup-watchdog buffered=" + buffered + "ms bytes=" + bytes
                + " idx=" + urlIndex + " elapsed=" + elapsed);
        PlayRoute.recordFailure(currentUrl());
        tryNextUrl();
    };
    private final Runnable bufferTimeout = () -> {
        if (player == null || !wantPlay || released || standbyMode || failed) return;
        if (player.getPlaybackState() != Player.STATE_BUFFERING) return;
        long buffered = safeBufferedPosition(player);
        long bytes = transferredBytes.get();
        if ((bytes - rebufferStartBytes >= MIN_BYTE_PROGRESS)
                || (buffered - rebufferStartPosition >= MIN_BUFFER_MS_PROGRESS)) {
            rebufferStartBytes = bytes;
            rebufferStartPosition = buffered;
            scheduleRebufferWatchdog();
            return;
        }
        Diag.w("player", "rebuffer-watchdog buffered=" + buffered + "ms bytes=" + bytes + " idx=" + urlIndex);
        PlayRoute.recordFailure(currentUrl());
        restorePosition = Math.max(restorePosition, position());
        tryNextUrl();
    };
    private final Runnable firstFrameTimeout = () -> {
        if (player == null || released || standbyMode || !wantPlay || renderedFirstFrame || failed) return;
        int state = player.getPlaybackState();
        if (state != Player.STATE_READY && state != Player.STATE_BUFFERING) return;
        Diag.w("player", "first-frame-watchdog state=" + state
                + " prepared=" + prepared + " idx=" + urlIndex);
        if (prepared) restorePosition = Math.max(restorePosition, position());
        tryNextUrl();
    };

    private void scheduleStartupWatchdog(long delayMs) {
        handler.removeCallbacks(startupTimeout);
        handler.postDelayed(startupTimeout, delayMs);
    }

    private void scheduleRebufferWatchdog() {
        handler.removeCallbacks(bufferTimeout);
        handler.postDelayed(bufferTimeout, REBUFFER_WATCHDOG_MS);
    }

    private void scheduleFirstFrameWatchdog() {
        handler.removeCallbacks(firstFrameTimeout);
        if (released || standbyMode || !wantPlay || renderedFirstFrame || failed) return;
        handler.postDelayed(firstFrameTimeout, FIRST_FRAME_WATCHDOG_MS);
    }

    private static long safeBufferedPosition(ExoPlayer p) {
        try {
            long v = p.getBufferedPosition();
            return v == C.TIME_UNSET || v < 0 ? 0 : v;
        } catch (Throwable t) {
            return 0;
        }
    }

    private static boolean isSoftwareDecoder(String decoderName) {
        if (decoderName == null) return false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                MediaCodecList list = new MediaCodecList(MediaCodecList.ALL_CODECS);
                for (MediaCodecInfo info : list.getCodecInfos()) {
                    if (decoderName.equals(info.getName())) return !info.isHardwareAccelerated();
                }
            } catch (Throwable ignored) {
            }
        }
        String n = decoderName.toLowerCase(Locale.US);
        return n.startsWith("c2.android.") || n.contains(".sw.") || n.contains("software");
    }

    private static boolean isDecoderError(PlaybackException error) {
        if (error == null) return false;
        int code = error.errorCode;
        return code == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED
                || code == PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED
                || code == PlaybackException.ERROR_CODE_DECODING_FAILED;
    }

    public static final float[] SPEEDS = {1f, 1.25f, 1.5f, 2f, 0.5f, 0.75f, 3f};
    public static final String[] SPEED_LABELS = {"1.0x", "1.25x", "1.5x", "2.0x", "0.5x", "0.75x", "3.0x"};
    public static final int[] ROTATIONS = {0, 90, 180, 270};
    public static final String[] ROTATION_LABELS = {"默认 (0°)", "顺时针 90°", "翻转 180°", "逆时针 270°"};

    public static String rotationLabel(int deg) {
        int norm = ((deg % 360) + 360) % 360;
        for (int i = 0; i < ROTATIONS.length; i++) {
            if (ROTATIONS[i] == norm) return ROTATION_LABELS[i];
        }
        return ROTATION_LABELS[0];
    }

    public static int speedIndex() {
        int v = App.get().store().speedIndex();
        return Math.max(0, Math.min(SPEEDS.length - 1, v));
    }

    public static String speedLabel() {
        return SPEED_LABELS[speedIndex()];
    }

    public VideoPage(Context c) {
        super(c);
        setBackgroundColor(Color.BLACK);
        setClipChildren(false);

        ambient = new WatchAmbientView(c);
        addView(ambient,new LayoutParams(-1,-1));
        surfaceView = new SurfaceView(c);
        surfaceView.setVisibility(GONE);
        addView(surfaceView, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT, Gravity.CENTER));

        textureView = new TextureView(c);
        textureView.setVisibility(GONE);
        addView(textureView, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT, Gravity.CENTER));

        // 封面层放在 TextureView 之上：
        // 1) TextureView 始终 VISIBLE + alpha=1，保证后台预热也能正常分配 SurfaceTexture 并渲染首帧；
        // 2) 首帧就绪前由不透明黑底+当前视频封面遮住旧帧，既不黑屏也不闪旧画面；
        // 3) 预热完成触发 onRenderedFirstFrame() 后立刻隐藏封面，切入时 0ms 直出真画面、不闪封面。
        coverView = new android.widget.ImageView(c);
        coverView.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        coverView.setBackgroundColor(Color.BLACK);
        coverView.setVisibility(VISIBLE);
        addView(coverView, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT, Gravity.CENTER));

        danmaku = new DanmakuView(c);
        danmaku.setTopInsetPx(Ui.dp(c, 6));
        addView(danmaku, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        spinner = Ui.progress(c, Ui.VIDEO_TEXT);
        LayoutParams sp = new LayoutParams(Ui.dp(c, 36), Ui.dp(c, 36));
        sp.gravity = Gravity.CENTER;

        spinner.setVisibility(GONE);
        addView(spinner, sp);

        watchChrome = new WatchChromeView(c, new WatchChromeView.Actions() {
            @Override public void profile() { if (actions != null) actions.onProfile(); }
            @Override public void like() { if (actions != null) actions.onLike(); }
            @Override public void details() { if (actions != null) actions.onComments(); }
            @Override public void tools() { if (actions != null) actions.onControls(); }
            @Override public void exitClean() { if (actions != null) actions.onExitClean(); }
            @Override public void togglePlay() { if (actions != null) actions.onPlayPause(); }
            @Override public void chooseSpeed() { if (actions != null) actions.onSpeedPicker(); }
            @Override public boolean beginSeek() { return beginSeekDrag(); }
            @Override public void previewSeek(int progress) {
                showGestureHud(fmt(PlaybackGesture.seekPosition(progress, 1000, dragDuration))
                        + " / " + fmt(dragDuration));
            }
            @Override public void finishSeek(int progress, boolean cancelled) {
                finishSeekDrag(progress, cancelled);
            }
        });
        addView(watchChrome, new LayoutParams(-1,-1));
        errorBox = buildError();
        LayoutParams ep = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        errorBox.setVisibility(GONE);
        addView(errorBox,ep);
        applyChromeVisibilityNow(false, false);
    }

    private void paintCenterToggle() {
        if (watchChrome == null) return;
        String speed = sessionSpeedLocked ? "2×" : speedIndex()==0 ? "1×" : SPEED_LABELS[speedIndex()].replace("x","×");
        watchChrome.updatePlayback(userPaused || !wantPlay, speed);
    }

    private View buildError() {
        LinearLayout col = new LinearLayout(getContext());
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(Ui.dp(getContext(), 32), Ui.dp(getContext(), 24),
                Ui.dp(getContext(), 32), Ui.dp(getContext(), 24));
        col.setBackground(Ui.glass(getContext(), 26, true, false));
        errorTitle = Ui.bold(getContext(), "这段视频暂时播不了", 17, Ui.VIDEO_TEXT);
        errorHint = Ui.text(getContext(), "上下滑动切换视频", 13, Ui.VIDEO_MUTED, false);
        errorHint.setPadding(0, Ui.dp(getContext(), 8), 0, Ui.dp(getContext(), 16));
        TextView retry = Ui.text(getContext(), "重新加载", 15, Ui.VIDEO_ACCENT, true);
        retry.setGravity(Gravity.CENTER);
        retry.setPadding(Ui.dp(getContext(), 22), Ui.dp(getContext(), 9),
                Ui.dp(getContext(), 22), Ui.dp(getContext(), 9));
        retry.setBackground(Ui.pill(getContext(), Ui.VIDEO_FILL));
        retry.setClickable(true);
        retry.setFocusable(false);
        retry.setOnClickListener(v -> retryCurrent());
        col.addView(errorTitle);
        col.addView(errorHint);
        col.addView(retry);
        return col;
    }

    private void retryCurrent() {
        if (item == null) return;
        failed = false;
        errorBox.setVisibility(GONE);
        hideLoadingSpinner();
        detailRefreshed = false;
        standbyMode = false;
        urlIndex = 0;
        urls = item.playCandidates(App.get().store().quality());
        if (urls.size() > 1) urls = PlayRoute.sort(urls);
        if (wantPlay) {
            scheduleLoadingSpinner();
            if (!urls.isEmpty()) probeThenOpen(itemGeneration);
            else refreshDetailOrFail();
        }
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setActions(Actions a) {
        actions = a;
    }

    public void setOnEnded(Runnable r) {
        ended = r;
    }

    /** 倍速在播放中即时生效，暂停时等下一次起播应用。 */
    public void applySpeedSetting() {
        applySpeed();
        paintCenterToggle();
    }

    private void applySpeed() {
        if (player == null) return;
        try {
            player.setPlaybackSpeed((temporarySpeed || sessionSpeedLocked) ? 2f : SPEEDS[speedIndex()]);
        } catch (Exception ignored) {}
    }

    private void showGestureHud(String label) {
        watchChrome.showTransient(label);
    }

    /** 临时倍速不修改用户保存的倍速。仅在当前视频有播放意图时生效。 */
    public boolean beginTemporarySpeed() {
        if (player == null || !wantPlay || standbyMode || released || failed || dragPlayer != null) return false;
        try {
            player.setPlaybackSpeed(2f);
            temporarySpeed = true;
            showGestureHud(sessionSpeedLocked ? "2× 已锁定 · 下滑解锁" : "2× · 上滑锁定");
            return true;
        } catch (Exception ignored) { return false; }
    }

    // Session-local override; ordinary hold still restores the saved preference on release.
    public void previewSpeedLock(PlaybackGesture.SpeedIntent intent) {
        if (!temporarySpeed) return;
        switch (intent) {
            case LOCK: showGestureHud("松手锁定 2×"); break;
            case UNLOCK: showGestureHud(sessionSpeedLocked ? "松手解除锁定" : "松手恢复原倍速"); break;
            default: showGestureHud(sessionSpeedLocked ? "2× 已锁定 · 下滑解锁" : "2× · 上滑锁定");
        }
    }
    public void setSessionSpeedLocked(boolean locked) {
        sessionSpeedLocked=locked;
        applySpeed();
        paintCenterToggle();
    }

    public void endTemporarySpeed() {
        if (!temporarySpeed) return;
        temporarySpeed = false;
        applySpeed();
        watchChrome.clearTransient();
    }

    private boolean beginSeekDrag() {
        if (!isPrepared() || standbyMode || failed || dragPlayer != null
                || !player.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                || !player.isCurrentMediaItemSeekable()) return false;
        long dur = duration();
        if (dur <= 0 || dur == C.TIME_UNSET) return false;
        endTemporarySpeed();
        dragPlayer = player;
        dragGeneration = itemGeneration;
        dragDuration = dur;
        dragResume = wantPlay && player.getPlayWhenReady();
        try {
            if (dragResume) player.setPlayWhenReady(false);
        } catch (Exception ignored) {
            dragPlayer = null;
            return false;
        }
        handler.removeCallbacks(hideChromeTask);
        return true;
    }

    private void finishSeekDrag(int progress, boolean cancelled) {
        ExoPlayer target = dragPlayer;
        boolean resume = dragResume;
        long dur = dragDuration;
        dragPlayer = null;
        watchChrome.clearTransient();
        if (target == null || player != target || dragGeneration != itemGeneration || released || standbyMode) return;
        try {
            if (!cancelled && target.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)) {
                long pos = PlaybackGesture.seekPosition(progress, 1000, dur);
                long old = Math.max(0, target.getCurrentPosition());
                target.seekTo(pos);
                if (actions != null) actions.onUserSeek();
                lastTickSec = -1;
                onDanmakuUserSeek(pos, pos - old);
                updateProgress(pos, dur);
            }
            if (resume && wantPlay) {
                target.setPlayWhenReady(true);
                startTicker();
            }
        } catch (Exception ignored) {
            if (resume && wantPlay) {
                try { target.setPlayWhenReady(true); startTicker(); } catch (Exception ignoredAgain) {}
            }
        }
        resetChromeTimeout();
    }

    private void cancelPlaybackGestures() {
        endTemporarySpeed();
        dragPlayer = null; // releasing/switching must not resume the old player
        watchChrome.cancelPlaybackGesture();
        watchChrome.clearTransient();
    }

    public void setClearScreen(boolean clear) {
        if (clearScreen == clear) return;
        clearScreen = clear;
        if (clear) {
            hideChromeImmediately(false);
            if (!standbyMode && !released && item != null && getVisibility() == VISIBLE) showInfoPreview();
        } else if (item != null && !standbyMode && !released && getVisibility() == VISIBLE) showInfoPreview();
    }

    public synchronized void setAweme(Aweme a, boolean autoPlay) {
        cancelPlaybackGestures();
        lastColorSample = 0;
        ambient.reset();
        panelViewportWidth = panelViewportHeight = 0;
        overlayPinned = false;
        if (a != null) App.get().api().applyKnownInteractions(a);
        boolean sameItem = item != null && a != null && item.id.equals(a.id);
        item = a;
        itemGeneration++;
        probeGeneration++;
        probePending = false;
        detailRefreshed = false;
        if (!sameItem) {
            rotationDegrees = 0;
            auto4kDowngraded = false;
        }
        videoW = a == null ? 0 : a.videoWidth;
        videoH = a == null ? 0 : a.videoHeight;
        wantPlay = autoPlay;
        userPaused = false;
        standbyMode = false;
        lastTickSec = -1;
        long savedPos = a == null ? 0L : PlaybackMemory.get(a.id);
        long initDur = a == null ? 0L : a.durationMs;
        if (initDur > 0L && savedPos >= initDur) savedPos = 0L;
        restorePosition = savedPos;
        liked = a != null && a.userDigged == 1;
        collected = a != null && a.userCollected == 1;
        prepared = false;
        renderedFirstFrame = false;
        firstFrameReported = false;
        playbackRebuffers = 0;
        failed = false;
        urlIndex = 0;
        errorBox.setVisibility(GONE);
        handler.removeCallbacks(hideChromeTask);
        handler.removeCallbacks(hideInfoPreviewTask);
        applyChromeVisibilityNow(false, false);
        hideLoadingSpinner();
        fitMedia(videoW, videoH);
        bindAwemeMetadata(a);
        watchChrome.updateClock(restorePosition, initDur, fmt(restorePosition));
        if (!sameItem) {
            danmakuGeneration++;
            timelineDanmaku.clear();
            loadedDanmakuIds.clear();
            loadedDanmakuBuckets.clear();
            emittedDanmakuKeys.clear();
            recentDanmakuTexts.clear();
            danmakuCursor = 0;
            lastDanmakuMediaPos = -1L;
            danmakuServerTotal = -1L;
            danmaku.clear();
        } else {
            lastDanmakuMediaPos = -1L;
            recentDanmakuTexts.clear();
            if (restorePosition <= 0L) {
                emittedDanmakuKeys.clear();
                danmakuCursor = 0;
                danmaku.clear();
            }
        }
        danmaku.setTopInsetPx(Ui.dp(getContext(), topBarVisible ? 56 : 6), false);
        danmaku.applySettings();
        danmaku.setPaused(!autoPlay);
        handler.removeCallbacks(danmakuPump);
        releasePlayer();
        watchChrome.resetSample();
        coverView.setTag(null);
        coverView.setImageDrawable(null);
        showCoverMask();
        if (a != null && a.cover != null && !a.cover.isEmpty()) {
            ink.pengfei.douyin.util.Images.load(a.cover, coverView, 1280, 0);
        }
        String q = a == null ? "720p" : App.get().store().quality();
        urls = a != null ? a.playCandidates(q) : new ArrayList<>();
        if (urls.size() > 1) urls = PlayRoute.sort(urls);
        paintCenterToggle();
        if (!autoPlay) return;
        if (a != null) showInfoPreview();
        scheduleLoadingSpinner();
        if (!urls.isEmpty()) {
            probeThenOpen(itemGeneration);
        } else if (a != null) {
            refreshDetailOrFail();
        }
    }

    private String currentUrl() {
        return urlIndex >= 0 && urlIndex < urls.size() ? urls.get(urlIndex) : null;
    }

    /**
     * 先并行探测候选地址，把真正可达的排到前面再起播。
     * 首页、我的、历史、收藏都走同一套候选与顺序，不再出现某个入口快、另一个入口慢。
     */
    private void probeThenOpen(final long gen) {
        // 记住过的好线路：直接开播，不再等探测；它变慢/失败时分数会自然变差，下次重新探测。
        if (!urls.isEmpty() && PlayRoute.isTrusted(urls.get(0))) {
            probeGeneration++;
            probePending = false;
            Diag.i("player", "route hit host=" + Diag.host(urls.get(0))
                    + " score=" + PlayRoute.scoreOf(urls.get(0)));
            openUrl();
            return;
        }
        final int pg = ++probeGeneration;
        probePending = true;
        final java.util.List<String> snapshot = new java.util.ArrayList<>(urls);
        PlayProbe.probe(snapshot, "", 900L, good -> handler.post(() -> {
            if (released || pg != probeGeneration || gen != itemGeneration) return;
            probePending = false;
            if (good != null && !good.isEmpty()) urls = PlayProbe.reorder(urls, good);
            Diag.i("player", "probe good=" + (good == null ? 0 : good.size())
                    + " first=" + (urls.isEmpty() ? "?" : Diag.host(urls.get(0))));
            openUrl();
        }));
    }

    /** 后台预热下一条视频的首帧与缓冲，切入时直接起播实现无感切换。 */
    public synchronized void prepareStandby() {
        if (released || !canUseStandbyDecoder() || item == null || player != null || failed) return;
        if (urls.isEmpty()) urls = item.playCandidates(App.get().store().quality());
        if (urls.isEmpty()) return;
        if (urls.size() > 1) urls = PlayRoute.sort(urls);
        standbyMode = true;
        refreshPrimaryChrome();
        wantPlay = false;
        urlIndex = 0;
        openUrl();
    }

    public void setStandby(boolean value) {
        if (value) {
            standbyMode = false;
            hideLoadingSpinner();
            releasePlayer();
        }
    }

    private synchronized void openUrl() {
        if (item == null || urlIndex >= urls.size() || released) return;
        final String url = urls.get(urlIndex);
        final long gen = itemGeneration;
        if (standbyMode) VideoCache.cancelPreloadFor(url);
        else VideoCache.cancelPreload();
        releasePlayer();
        attemptStarted = SystemClock.elapsedRealtime();
        transferredBytes.set(0L);
        lastStartupBytes = 0L;
        lastBufferedPosition = 0L;
        rebufferStartBytes = 0L;
        rebufferStartPosition = 0L;
        firstFrameReported = false;
        playbackRebuffers = 0;
        Diag.i("player", "open idx=" + urlIndex + "/" + urls.size()
                + " host=" + Diag.host(url) + " standby=" + standbyMode
                + " quality=" + App.get().store().quality());

        try {
            DefaultRenderersFactory renderers = new DefaultRenderersFactory(getContext())
                    .setEnableDecoderFallback(true)
                    .setMediaCodecSelector((mime, secure, tunneling) -> {
                        List<androidx.media3.exoplayer.mediacodec.MediaCodecInfo> codecs =
                                new ArrayList<>(androidx.media3.exoplayer.mediacodec.MediaCodecSelector.DEFAULT
                                        .getDecoderInfos(mime, secure, tunneling));
                        if (!androidx.media3.common.MimeTypes.VIDEO_H265.equals(mime)) return codecs;
                        List<androidx.media3.exoplayer.mediacodec.MediaCodecInfo> hw = new ArrayList<>();
                        for (androidx.media3.exoplayer.mediacodec.MediaCodecInfo c : codecs) {
                            if (c.hardwareAccelerated && !c.softwareOnly && !isSoftwareDecoder(c.name)) {
                                hw.add(c);
                            }
                        }
                        return hw.isEmpty() ? codecs : hw;
                    });
            boolean lowRam = App.isLowRamDevice();
            DefaultLoadControl loadControl = standbyMode
                    ? new DefaultLoadControl.Builder()
                            .setBufferDurationsMs(2000, 4000, 300, 500)
                            .setTargetBufferBytes(3 * 1024 * 1024)
                            .setPrioritizeTimeOverSizeThresholds(true)
                            .build()
                    : lowRam
                            ? new DefaultLoadControl.Builder()
                                    .setBufferDurationsMs(6000, 12000, 1500, 3000)
                                    .setTargetBufferBytes(8 * 1024 * 1024)
                                    .setPrioritizeTimeOverSizeThresholds(false)
                                    .build()
                            : new DefaultLoadControl.Builder()
                                    .setBufferDurationsMs(5000, 10000, 400, 800)
                                    .setTargetBufferBytes(10 * 1024 * 1024)
                                    .setPrioritizeTimeOverSizeThresholds(true)
                                    .build();
            AudioAttributes audioAttributes = new AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build();

            final ExoPlayer exo = new ExoPlayer.Builder(getContext(), renderers)
                    .setMediaSourceFactory(new DefaultMediaSourceFactory(
                            VideoCache.dataSourceFactory(getContext(), transferredBytes))
                            .setLoadErrorHandlingPolicy(new DefaultLoadErrorHandlingPolicy(1)))
                    .setLoadControl(loadControl)
                    .setAudioAttributes(audioAttributes, !standbyMode)
                    .build();
            player = exo;
            attachVideoSurface(exo);
            exo.setVolume(standbyMode ? 0f : 1f);
            exo.setRepeatMode((!overlayPinned && App.get().store().autoNext()) ? Player.REPEAT_MODE_OFF : Player.REPEAT_MODE_ONE);
            exo.setPlaybackSpeed((temporarySpeed || sessionSpeedLocked) ? 2f : SPEEDS[speedIndex()]);
            exo.addAnalyticsListener(new AnalyticsListener() {
                @Override public void onVideoDecoderInitialized(EventTime eventTime, String decoderName,
                                                                long initializedTimestampMs,
                                                                long initializationDurationMs) {
                    Diag.i("player", "decoder=" + decoderName);
                    if (isSoftwareDecoder(decoderName)) {
                        disableStandbyPermanently("software-decoder:" + decoderName);
                    }
                }

                @Override public void onDroppedVideoFrames(EventTime eventTime, int droppedFrames, long elapsedMs) {
                    if (droppedFrames >= 5) {
                        Diag.w("player", "dropped-frames=" + droppedFrames + " elapsed=" + elapsedMs + "ms");
                    }
                    if (!standbyMode && wantPlay && droppedFrames >= 25 && !auto4kDowngraded
                            && "auto".equals(App.get().store().quality())
                            && (videoW >= 2560 || videoH >= 2560)) {
                        auto4kDowngraded = true;
                        Aweme.markAuto4kCongested();
                        Diag.w("player", "auto-4k heavy frame drop -> downgrade to 1080p");
                        handler.post(() -> {
                            if (!released && player == exo) reloadQuality();
                        });
                    }
                }
            });
            exo.addListener(new Player.Listener() {
                @Override public void onPlaybackStateChanged(int playbackState) {
                    if (player != exo || released) return;
                    if (playbackState == Player.STATE_BUFFERING && wantPlay && !standbyMode) {
                        if (prepared && renderedFirstFrame) {
                            VideoCache.cancelPreload();
                            spinner.setVisibility(VISIBLE);
                            playbackRebuffers++;
                            if (playbackRebuffers >= 2 && !auto4kDowngraded
                                    && "auto".equals(App.get().store().quality())
                                    && (videoW >= 2560 || videoH >= 2560)) {
                                auto4kDowngraded = true;
                                Aweme.markAuto4kCongested();
                                Diag.w("player", "auto-4k rebuffered twice -> downgrade to 1080p");
                                handler.post(() -> {
                                    if (!released && player == exo) reloadQuality();
                                });
                                return;
                            }
                        } else {
                            scheduleLoadingSpinner();
                        }
                        rebufferStartPosition = safeBufferedPosition(exo);
                        rebufferStartBytes = transferredBytes.get();
                        scheduleRebufferWatchdog();
                        Diag.i("player", "state=buffering buffered=" + rebufferStartPosition
                                + " bytes=" + rebufferStartBytes + " idx=" + urlIndex);
                    } else if (playbackState == Player.STATE_READY) {
                        prepared = true;
                        handler.removeCallbacks(startupTimeout);
                        handler.removeCallbacks(bufferTimeout);
                        Diag.i("player", "state=ready elapsed=" + (SystemClock.elapsedRealtime() - attemptStarted)
                                + " idx=" + urlIndex + " frame=" + renderedFirstFrame);
                        if (!standbyMode && wantPlay && !renderedFirstFrame) scheduleFirstFrameWatchdog();
                        if (renderedFirstFrame && !standbyMode) hideLoadingSpinner();
                        applyVideoSize(exo.getVideoSize());
                        if (restorePosition > 0) {
                            long target = restorePosition;
                            if (!standbyMode) restorePosition = 0;
                            long dur = exo.getDuration();
                            if (dur > 0 && dur != C.TIME_UNSET && target >= dur - 1000L) {
                                if (item != null) PlaybackMemory.clear(item.id);
                                exo.seekTo(0);
                            } else if (exo.getCurrentPosition() + 5000L < target) {
                                exo.seekTo(target);
                            }
                            if (!standbyMode && dur > 0 && dur != C.TIME_UNSET) {
                                updateProgress(Math.max(0, exo.getCurrentPosition()), dur);
                            }
                        }
                        if (!standbyMode && (exo.isPlaying() || (wantPlay && exo.getPlayWhenReady()))) {
                            startTicker();
                        }
                    } else if (playbackState == Player.STATE_ENDED) {
                        stopTicker();
                        if (!standbyMode && item != null) {
                            PlaybackMemory.clear(item.id);
                        }
                        Diag.i("player", "state=ended idx=" + urlIndex);
                        if (!standbyMode && wantPlay && App.get().store().autoNext() && ended != null) {
                            ended.run();
                        }
                    }
                }

                @Override public void onIsPlayingChanged(boolean isPlaying) {
                    if (player != exo || released) return;
                    playingState = isPlaying && !standbyMode;
                    if (isPlaying && !standbyMode) {
                        if (renderedFirstFrame) hideLoadingSpinner();
                        startTicker();
                    } else {
                        stopTicker();
                    }
                }

                @Override public void onVideoSizeChanged(VideoSize videoSize) {
                    if (player == exo && !released && videoSize != null) {
                        androidx.media3.common.Format vf = exo.getVideoFormat();
                        String mime = vf != null && vf.sampleMimeType != null ? vf.sampleMimeType : "?";
                        String color = vf != null && vf.colorInfo != null ? vf.colorInfo.toLogString() : "sdr";
                        Diag.i("player", "video-size=" + videoSize.width + "x" + videoSize.height
                                + " mime=" + mime + " color=" + color);
                        applyVideoSize(videoSize);
                    }
                }

                @Override public void onRenderedFirstFrame() {
                    if (player != exo || released) return;
                    if (standbyMode) {
                        renderedFirstFrame = true;
                        handler.removeCallbacks(firstFrameTimeout);
                        hideCoverMask();
                        standbyDecoderErrors = 0;
                        return;
                    }
                    markFirstFrameReady("callback");
                }

                @Override public void onPositionDiscontinuity(Player.PositionInfo oldPos,
                                                              Player.PositionInfo newPos, int reason) {
                    if (player != exo || released || standbyMode) return;
                    if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION
                            && oldPos.mediaItemIndex != newPos.mediaItemIndex
                            && newPos.mediaItem != null
                            && newPos.mediaItem.mediaId != null
                            && newPos.mediaItem.mediaId.equals(queuedNextId)) {
                        String mid = newPos.mediaItem.mediaId;
                        long oldMs = Math.max(0L, oldPos.positionMs);
                        Diag.i("player", "auto-transition -> " + mid);
                        if (actions != null) actions.onQueuedNextAutoAdvanced(mid, oldMs);
                    }
                }

                @Override public void onPlayerError(PlaybackException error) {
                    if (player != exo || released) return;
                    if (standbyMode) {
                        Diag.w("player", "standby-error " + error.getErrorCodeName());
                        standbyMode = false;
                        if (isDecoderError(error)) {
                            disableStandbyPermanently("standby-" + error.getErrorCodeName());
                        } else {
                            standbyDecoderErrors++;
                            if (standbyDecoderErrors >= 2) standbyDecoderAllowed = false;
                        }
                        handler.post(() -> { if (player == exo) releasePlayer(); });
                        return;
                    }
                    String failedUrl = currentUrl();
                    final long errGen = itemGeneration;
                    Diag.e("player", "error=" + error.getErrorCodeName()
                            + " idx=" + urlIndex + " host=" + Diag.host(failedUrl));
                    String code = error.getErrorCodeName();
                    if (code.startsWith("ERROR_CODE_IO_") || code.startsWith("ERROR_CODE_PARSING_")) {
                        PlayRoute.recordFailure(failedUrl);
                    }
                    if (isDecoderError(error)) {
                        disableStandbyPermanently("decoder-" + error.getErrorCodeName());
                    }
                    if (prepared) restorePosition = Math.max(0, exo.getCurrentPosition());
                    handler.post(() -> {
                        if (!released && itemGeneration == errGen && player == exo) tryNextUrl();
                    });
                }
            });

            MediaItem mi = new MediaItem.Builder()
                    .setUri(url)
                    .setMediaId(item != null && item.id != null ? item.id : url)
                    .build();
            if (restorePosition > 0) {
                exo.setMediaItem(mi, restorePosition);
            } else {
                exo.setMediaItem(mi);
            }
            exo.setPlayWhenReady(!standbyMode && wantPlay);
            exo.prepare();
            if (!standbyMode) scheduleStartupWatchdog(STARTUP_FAST_FAIL_MS);
        } catch (Throwable e) {
            Diag.e("player", "openUrl-failed " + e.getClass().getSimpleName()
                    + " host=" + Diag.host(url), e);
            PlayRoute.recordFailure(url);
            if (standbyMode) {
                standbyMode = false;
                disableStandbyPermanently("standby-init:" + e.getClass().getSimpleName());
                releasePlayer();
            } else {
                handler.post(() -> {
                    if (!released && itemGeneration == gen) tryNextUrl();
                });
            }
        }
    }

    private void tryNextUrl() {
        urlIndex++;
        releasePlayer();
        if (item != null && urlIndex < urls.size() && !released) {
            if (wantPlay) scheduleLoadingSpinner();
            openUrl();
            return;
        }
        refreshDetailOrFail();
    }

    private void refreshDetailOrFail() {
        final Aweme target = item;
        if (target == null || released) {
            markPlaybackFailed(target);
            return;
        }
        if (detailRefreshed || target.id == null || target.id.isEmpty()) {
            markPlaybackFailed(target);
            return;
        }
        detailRefreshed = true;
        final long gen = itemGeneration;
        final String q = App.get().store().quality();
        if (wantPlay) scheduleLoadingSpinner();
        Async.run(() -> App.get().api().detail(target.id), (fresh, err) -> {
            if (released || item != target || itemGeneration != gen) return;
            if (fresh != null) {
                List<String> refreshed = fresh.playCandidates(q);
                if (!refreshed.isEmpty()) {
                    target.copyStreamsFrom(fresh);
                    urls = refreshed;
                    if (urls.size() > 1) urls = PlayRoute.sort(urls);
                    urlIndex = 0;
                    failed = false;
                    errorBox.setVisibility(GONE);
                    if (wantPlay) probeThenOpen(itemGeneration);
                    else hideLoadingSpinner();
                    return;
                }
            }
            markPlaybackFailed(target);
        });
    }

    private void markPlaybackFailed(final Aweme target) {
        Diag.e("player", "give-up id=" + (target == null ? "?" : target.id)
                + " idx=" + urlIndex + "/" + urls.size());
        failed = true;
        standbyMode = false;
        hideLoadingSpinner();
        errorTitle.setText("当前视频暂时无法播放");
        errorHint.setText("上下滑动切换视频");
        errorBox.setVisibility(VISIBLE);
        if (actions != null && item == target && target != null) {
            post(() -> {
                if (item == target && actions != null) actions.onPlaybackError(target);
            });
        }
    }

    private void applyVideoSize(VideoSize size) {
        if (size == null || size.width <= 0 || size.height <= 0) return;
        int vw = size.pixelWidthHeightRatio != 1f
                ? Math.max(1, Math.round(size.width * size.pixelWidthHeightRatio))
                : size.width;
        int vh = size.height;
        post(() -> fitMedia(vw, vh));
    }

    private boolean shouldUseSurfaceView() {
        return rotationDegrees == 0 && !standbyMode && !canUseStandbyDecoder();
    }

    private void attachVideoSurface(ExoPlayer exo) {
        if (exo == null) return;
        if (shouldUseSurfaceView()) {
            textureView.setVisibility(GONE);
            surfaceView.setVisibility(VISIBLE);
            try { exo.clearVideoTextureView(textureView); } catch (Throwable ignored) {}
            exo.setVideoSurfaceView(surfaceView);
            Diag.i("player", "surface=SurfaceView");
        } else {
            surfaceView.setVisibility(GONE);
            textureView.setVisibility(VISIBLE);
            try { exo.clearVideoSurfaceView(surfaceView); } catch (Throwable ignored) {}
            exo.setVideoTextureView(textureView);
            Diag.i("player", "surface=TextureView rot=" + rotationDegrees + " standby=" + standbyMode);
        }
    }

    public int getRotationDegrees() {
        return rotationDegrees;
    }

    public void setRotationDegrees(int deg) {
        rotationDegrees = ((deg % 360) + 360) % 360;
        if (player != null) attachVideoSurface(player);
        fitMedia(videoW, videoH);
    }

    public int rotateNext() {
        setRotationDegrees(rotationDegrees + 90);
        return rotationDegrees;
    }

    /** Media viewport changes only on sheet open/close or actual window size changes. */
    public void setPanelViewport(int width, int height) {
        panelViewportWidth=Math.max(0,width);
        panelViewportHeight=Math.max(0,height);
        fitMedia(videoW,videoH);
    }

    private void fitMedia(int vw, int vh) {
        if (vw > 0 && vh > 0) { videoW=vw; videoH=vh; }
        textureView.setRotation(rotationDegrees);
        int pw = panelViewportWidth > 0 ? Math.min(getWidth(),panelViewportWidth) : getWidth();
        int ph = panelViewportHeight > 0 ? Math.min(getHeight(),panelViewportHeight) : getHeight();
        if (pw<=0 || ph<=0) return;
        int width=pw, height=ph;
        if (videoW > 0 && videoH > 0) {
            boolean swapped = (rotationDegrees % 180) != 0;
            float scale = swapped ? Math.min(pw/(float)videoH,ph/(float)videoW)
                    : Math.min(pw/(float)videoW,ph/(float)videoH);
            width=Math.max(1,Math.round(videoW*scale));
            height=Math.max(1,Math.round(videoH*scale));
        }
        stageLayout(surfaceView,width,height,(pw-width)/2,(ph-height)/2);
        stageLayout(textureView,width,height,(pw-width)/2,(ph-height)/2);
        stageLayout(coverView,pw,ph,0,0);
        stageLayout(danmaku,pw,ph,0,0);
    }

    private void stageLayout(View view,int width,int height,int left,int top) {
        LayoutParams lp=(LayoutParams)view.getLayoutParams();
        if (lp!=null && lp.width==width && lp.height==height && lp.leftMargin==left && lp.topMargin==top
                && lp.gravity==(Gravity.TOP|Gravity.LEFT)) return;
        LayoutParams next=new LayoutParams(width,height,Gravity.TOP|Gravity.LEFT);
        next.leftMargin=left; next.topMargin=top;
        view.setLayoutParams(next);
    }

    public boolean hasRenderedFrame() {
        return renderedFirstFrame && !released;
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (player != null) applyVideoSize(player.getVideoSize());
        else if (item != null) fitMedia(item.videoWidth, item.videoHeight);
    }

    @Override protected void onDetachedFromWindow() {
        cancelPlaybackGestures();
        super.onDetachedFromWindow();
        stopTicker();
    }

    private void bindAwemeMetadata(Aweme a) {
        String authorStr = (a == null || a.authorName == null || a.authorName.trim().isEmpty())
                ? "抖音作者" : a.authorName.trim();
        liked = a != null && a.userDigged == 1;
        collected = a != null && a.userCollected == 1;
        watchChrome.bind(a == null || a.id == null ? "" : a.id, authorStr, buildMetadataLine(a),
                a == null ? "" : a.authorAvatar == null ? "" : a.authorAvatar,
                liked, a == null ? 0L : a.diggCount);
    }

    private static String buildMetadataLine(Aweme a) {
        if (a == null) return "";
        StringBuilder sb = new StringBuilder();
        String pub = Aweme.formatPublishDate(a.createTime);
        if (!pub.isEmpty()) {
            sb.append(pub);
        }
        if (a.ipAttribution != null && !a.ipAttribution.isEmpty()) {
            if (sb.length() > 0) sb.append("  ·  ");
            sb.append("IP属地 ").append(a.ipAttribution);
        }
        if (a.musicTitle != null && !a.musicTitle.isEmpty()) {
            String mt = a.musicTitle;
            if (mt.length() > 18) mt = mt.substring(0, 18) + "…";
            if (sb.length() > 0) sb.append("  ·  ");
            sb.append("♪ ").append(mt);
        }
        return sb.toString();
    }

    public void setFollowed(boolean value) {
        // Follow lives in the detail panel; Aweme mutations are still managed by FeedView.
    }

    public void setLiked(boolean value) { setLiked(value, false); }
    public void setLiked(boolean value, boolean animate) {
        setDigg(item == null ? 0 : item.diggCount, value, animate);
    }
    public void setDigg(long count, boolean value) { setDigg(count, value, false); }
    public void setDigg(long count, boolean value, boolean animate) {
        liked = value;
        watchChrome.setLiked(value, count);
    }
    public void setCollect(long count, boolean value, boolean animate) { collected = value; }

    private void startTimelineDanmaku() {
        if (released || standbyMode || !wantPlay || item == null || !App.get().store().danmakuOn()) return;
        long pos = prepared ? position() : Math.max(0L, restorePosition);
        ensureDanmakuBucketsAround(pos);
        handler.removeCallbacks(danmakuPump);
        handler.postDelayed(danmakuPump, 120L);
    }

    private void ensureDanmakuBucketsAround(long posMs) {
        final Aweme a = item;
        if (a == null || a.id == null || a.id.isEmpty() || released || standbyMode) return;
        if (danmakuServerTotal == 0L) return;
        long dur = duration();
        if (dur <= 0) dur = a.durationMs;
        int bucket = (int) (Math.max(0L, posMs) / DANMAKU_SEGMENT_MS);
        requestDanmakuBucket(a, bucket, dur);
        long offsetInBucket = Math.max(0L, posMs) % DANMAKU_SEGMENT_MS;
        if (offsetInBucket >= DANMAKU_SEGMENT_MS - DANMAKU_PREFETCH_AHEAD_MS) {
            long nextStart = (bucket + 1L) * DANMAKU_SEGMENT_MS;
            if (dur <= 0 || nextStart < dur) {
                requestDanmakuBucket(a, bucket + 1, dur);
            }
        }
    }

    private void requestDanmakuBucket(final Aweme a, final int bucket, final long knownDur) {
        if (bucket < 0 || bucket > 120 || !loadedDanmakuBuckets.add(bucket)) return;
        final long gen = danmakuGeneration;
        final long startMs = bucket * DANMAKU_SEGMENT_MS;
        final long endMs = startMs + DANMAKU_SEGMENT_MS;
        final long dur = Math.max(endMs, knownDur > 0 ? knownDur : a.durationMs);
        Async.runBg(() -> App.get().api().danmakuSegment(a.id, dur, startMs, endMs), (seg, err) -> {
            if (released || gen != danmakuGeneration || item != a) return;
            if (seg == null) {
                loadedDanmakuBuckets.remove(bucket);
                return;
            }
            danmakuServerTotal = seg.total;
            if (!seg.entries.isEmpty()) {
                boolean added = false;
                for (DouyinApi.DanmakuEntry e : seg.entries) {
                    String key = !e.id.isEmpty() ? e.id : (e.offsetMs + "|" + e.text);
                    if (loadedDanmakuIds.add(key)) {
                        timelineDanmaku.add(e);
                        added = true;
                    }
                }
                if (added) {
                    Collections.sort(timelineDanmaku);
                    long curPos = prepared ? position() : Math.max(0L, restorePosition);
                    long anchor = lastDanmakuMediaPos >= 0L
                            ? Math.min(lastDanmakuMediaPos, curPos)
                            : Math.max(0L, curPos - 800L);
                    danmakuCursor = lowerBoundDanmaku(timelineDanmaku, anchor);
                }
            }
            if (App.get().store().danmakuOn() && wantPlay && !timelineDanmaku.isEmpty()) {
                handler.removeCallbacks(danmakuPump);
                handler.post(danmakuPump);
            }
        });
    }

    private static int lowerBoundDanmaku(List<DouyinApi.DanmakuEntry> list, long targetMs) {
        int lo = 0, hi = list.size();
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (list.get(mid).offsetMs < targetMs) lo = mid + 1;
            else hi = mid;
        }
        return lo;
    }

    private static String normalizeDanmakuText(String raw) {
        if (raw == null) return "";
        return raw.replaceAll("\\[[^\\]]{1,6}\\]", "")
                .replaceAll("\\s+", "")
                .trim();
    }

    private void onDanmakuUserSeek(long targetPosMs, long deltaMs) {
        if (Math.abs(deltaMs) >= 3000L) danmaku.clear();
        if (deltaMs < 0) {
            emittedDanmakuKeys.clear();
            recentDanmakuTexts.clear();
        }
        lastDanmakuMediaPos = -1L;
        if (!timelineDanmaku.isEmpty()) {
            danmakuCursor = lowerBoundDanmaku(timelineDanmaku, Math.max(0L, targetPosMs - 300L));
        }
        if (wantPlay && !standbyMode && App.get().store().danmakuOn()) {
            ensureDanmakuBucketsAround(targetPosMs);
        }
    }

    private final Runnable danmakuPump = new Runnable() {
        @Override public void run() {
            if (!wantPlay || released || standbyMode || !App.get().store().danmakuOn()) return;
            if (!isPlaying()) {
                handler.postDelayed(this, 300L);
                return;
            }
            long pos = position();
            ensureDanmakuBucketsAround(pos);
            if (!timelineDanmaku.isEmpty()) {
                boolean jumpedBackward = lastDanmakuMediaPos >= 0L && pos + 800L < lastDanmakuMediaPos;
                boolean jumpedForward = lastDanmakuMediaPos >= 0L && pos > lastDanmakuMediaPos + 2800L;
                if (lastDanmakuMediaPos < 0L || jumpedBackward || jumpedForward) {
                    if (jumpedBackward) {
                        emittedDanmakuKeys.clear();
                        recentDanmakuTexts.clear();
                    }
                    if ((jumpedBackward || jumpedForward) && Math.abs(pos - lastDanmakuMediaPos) >= 3500L) {
                        danmaku.clear();
                    }
                    danmakuCursor = lowerBoundDanmaku(timelineDanmaku, Math.max(0L, pos - 700L));
                }
                int emittedNow = 0;
                while (danmakuCursor < timelineDanmaku.size()) {
                    DouyinApi.DanmakuEntry e = timelineDanmaku.get(danmakuCursor);
                    if (e.offsetMs > pos + 150L) break;
                    danmakuCursor++;
                    if (e.offsetMs + 1500L < pos) continue;
                    String key = !e.id.isEmpty() ? e.id : (e.offsetMs + "|" + e.text);
                    if (!emittedDanmakuKeys.add(key)) continue;
                    String norm = normalizeDanmakuText(e.text);
                    if (norm.isEmpty() || recentDanmakuTexts.contains(norm)) continue;
                    if (emittedNow < 2 && danmaku.add(e.text, false)) {
                        emittedNow++;
                        if (recentDanmakuTexts.size() >= 8) recentDanmakuTexts.pollFirst();
                        recentDanmakuTexts.addLast(norm);
                    }
                }
            }
            lastDanmakuMediaPos = pos;
            handler.postDelayed(this, 200L);
        }
    };

    public void refreshDanmakuSettings() {
        danmaku.applySettings();
        if (App.get().store().danmakuOn() && item != null && wantPlay && renderedFirstFrame) {
            lastDanmakuMediaPos = -1L;
            startTimelineDanmaku();
        } else if (!App.get().store().danmakuOn()) {
            handler.removeCallbacks(danmakuPump);
        }
    }

    public void play() {
        boolean wasStandby = standbyMode;
        standbyMode = false;
        wantPlay = true;
        userPaused = false;
        paintCenterToggle();
        if (item != null) {
            App.get().api().applyKnownInteractions(item);
            setDigg(item.diggCount, item.userDigged == 1, false);
            setCollect(item.collectCount, item.userCollected == 1, false);
        }
        danmaku.setPaused(false);
        if (chromeVisible) resetChromeTimeout();
        if (player == null) {
            if (urls.isEmpty() && item != null) {
                urls = item.playCandidates(App.get().store().quality());
                if (urls.size() > 1) urls = PlayRoute.sort(urls);
            }
            showCoverMask();
            scheduleLoadingSpinner();
            if (probePending) return;
            if (!urls.isEmpty()) {
                urlIndex = 0;
                failed = false;
                errorBox.setVisibility(GONE);
                probeThenOpen(itemGeneration);
            } else if (item != null) {
                refreshDetailOrFail();
            }
            return;
        }
        try {
            if (wasStandby && prepared) restorePosition = 0;
            if (wasStandby && shouldUseSurfaceView() && textureView.getVisibility() != VISIBLE) {
                attachVideoSurface(player);
            }
            player.setVolume(1f);
            player.setPlayWhenReady(true);
            player.play();
            applySpeed();
            if (renderedFirstFrame) {
                if (wasStandby) {
                    Diag.i("player", "standby-promote-instant id=" + (item == null ? "?" : item.id));
                }
                hideCoverMask();
                hideLoadingSpinner();
                if (item != null && App.get().store().danmakuOn()) {
                    startTimelineDanmaku();
                }
                if (!firstFrameReported) {
                    firstFrameReported = true;
                    if (actions != null) actions.onVideoPlaying();
                } else if (wasStandby && actions != null) {
                    actions.onVideoPlaying();
                }
                startTicker();
            } else {
                showCoverMask();
                scheduleLoadingSpinner();
                attemptStarted = SystemClock.elapsedRealtime();
                lastStartupBytes = transferredBytes.get();
                lastBufferedPosition = safeBufferedPosition(player);
                scheduleStartupWatchdog(STARTUP_FAST_FAIL_MS);
                if (prepared) scheduleFirstFrameWatchdog();
            }
        } catch (Exception ignored) {}
    }

    public void pause() {
        pause(false);
    }

    public void pauseSilently() {
        pause(true);
    }

    private void pause(boolean silent) {
        cancelPlaybackGestures();
        wantPlay = false;
        userPaused = !silent;
        stopTicker();
        paintCenterToggle();
        danmaku.setPaused(true);
        handler.removeCallbacks(danmakuPump);
        hideLoadingSpinner();
        handler.removeCallbacks(startupTimeout);
        handler.removeCallbacks(bufferTimeout);
        handler.removeCallbacks(firstFrameTimeout);
        if (player != null) {
            try {
                player.setPlayWhenReady(false);
                player.pause();
            } catch (Exception ignored) {}
        }
        handler.removeCallbacks(hideChromeTask);
        if (!silent) {
            showChrome();
            if (!hasControlFocus()) focusCenterToggle();
        }
    }

    /** 退到后台或切换页面时保存当前进度并释放硬件解码器，防止多页面占用解码资源。 */
    public void saveAndReleasePlayer() {
        if (prepared && item != null) {
            long pos = position();
            long dur = duration();
            if (dur <= 0) dur = item.durationMs;
            PlaybackMemory.save(item.id, pos, dur);
            restorePosition = PlaybackMemory.get(item.id);
        }
        wantPlay = false;
        userPaused = false;
        standbyMode = false;
        stopTicker();
        handler.removeCallbacks(danmakuPump);
        handler.removeCallbacks(hideChromeTask);
        handler.removeCallbacks(hideInfoPreviewTask);
        danmaku.setPaused(true);
        applyChromeVisibilityNow(false, false);
        hideLoadingSpinner();
        releasePlayer();
    }

    public boolean wantsPlayback() {
        return wantPlay;
    }

    public void reloadQuality() {
        long pos = prepared ? position() : restorePosition;
        if (item != null && pos > 0) {
            long dur = duration();
            if (dur <= 0) dur = item.durationMs;
            PlaybackMemory.save(item.id, pos, dur);
        }
        setAweme(item, wantPlay);
        if (pos > 0) restorePosition = pos;
    }

    public void setOverlayPinned(boolean pinned) {
        overlayPinned=pinned;
        refreshPrimaryChrome();
        applyRepeatSetting();
    }

    public void applyRepeatSetting() {
        if (player == null) return;
        try {
            player.setRepeatMode((!overlayPinned && App.get().store().autoNext()) ? Player.REPEAT_MODE_OFF : Player.REPEAT_MODE_ONE);
        } catch (Exception ignored) {}
    }

    public void setFullscreenSupported(boolean supported) {
    }

    public void setFullscreen(boolean full) {
    }

    public void setTopBarVisible(boolean visible, boolean animate) {
        if (topBarVisible == visible) return;
        topBarVisible = visible;
        danmaku.setTopInsetPx(Ui.dp(getContext(), visible ? 56 : 6), animate);
    }

    // ------------------------------------------------------------ 控制层显示/隐藏

    private void syncProgressUi() {
        long pos = prepared ? position() : restorePosition;
        long dur = duration();
        if (dur <= 0 && item != null) dur = item.durationMs;
        watchChrome.updateClock(pos, dur, fmt(pos));
        paintCenterToggle();
    }

    public void setActiveChromePage(boolean active) {
        activeChromePage = active;
        if (!active) {
            handler.removeCallbacks(hideChromeTask);
            handler.removeCallbacks(hideInfoPreviewTask);
            chromeVisible = false;
            infoPreviewVisible = false;
        }
        refreshPrimaryChrome();
    }

    private void refreshPrimaryChrome() {
        watchChrome.setPresentation(PlaybackGesture.showPrimaryChrome(activeChromePage,item != null,
                standbyMode,released,overlayPinned), clearScreen);
    }

    public android.graphics.Rect toolAnchor() { return watchChrome.toolAnchor(); }
    public TextureView getToolBackdropTexture() {
        return textureView.getVisibility() == VISIBLE ? textureView : null;
    }

    private void applyChromeVisibilityNow(boolean visible, boolean notifyHost) {
        chromeVisible = visible;
        infoPreviewVisible = false;
        refreshPrimaryChrome();
        paintCenterToggle();
        if (notifyHost && actions != null) actions.onChromeVisibilityChanged(visible);
    }

    public void showInfoPreview() {
        if (released || standbyMode || item == null || !activeChromePage || overlayPinned) return;
        handler.removeCallbacks(hideInfoPreviewTask);
        infoPreviewVisible = !chromeVisible;
        syncProgressUi();
        refreshPrimaryChrome();
    }

    public void hideInfoPreview() { hideInfoPreviewImmediately(); }
    public void hideInfoPreviewImmediately() {
        handler.removeCallbacks(hideInfoPreviewTask);
        infoPreviewVisible = false;
        refreshPrimaryChrome();
    }

    public boolean isInfoPreviewVisible() { return infoPreviewVisible && !chromeVisible; }

    public void showChrome() { showChrome(true); }
    public void showChrome(boolean autoHide) {
        if (released || standbyMode || item == null || !activeChromePage || overlayPinned) return;
        handler.removeCallbacks(hideChromeTask);
        handler.removeCallbacks(hideInfoPreviewTask);
        chromeVisible = true;
        infoPreviewVisible = false;
        syncProgressUi();
        refreshPrimaryChrome();
        if (actions != null) actions.onChromeVisibilityChanged(true);
        if (autoHide) resetChromeTimeout();
    }

    public void hideChrome() {
        boolean wasVisible = chromeVisible;
        chromeVisible = false;
        infoPreviewVisible = false;
        handler.removeCallbacks(hideChromeTask);
        refreshPrimaryChrome();
        if (wasVisible && actions != null) actions.onChromeVisibilityChanged(false);
        // Auto-hide no longer removes the primary control area.
        showInfoPreview();
    }
    public void hideChromeImmediately() { hideChromeImmediately(true); }
    public void hideChromeImmediately(boolean restoreFocus) {
        handler.removeCallbacks(hideChromeTask);
        handler.removeCallbacks(hideInfoPreviewTask);
        boolean wasVisible = chromeVisible;
        applyChromeVisibilityNow(false, wasVisible);
        if (restoreFocus && actions != null) actions.onChromeHidden();
    }
    public void revealControls() { showChrome(); }
    public void revealRightRail() { showChrome(); }
    public void focusRewindToggle() { showChrome(); }
    public void focusCenterToggle() { showChrome(); }
    public void focusForwardToggle() { showChrome(); }
    public void focusRightRail() { showChrome(); }
    public void resetChromeTimeout() {
        handler.removeCallbacks(hideChromeTask);
        if (chromeVisible && !userPaused && wantPlay) handler.postDelayed(hideChromeTask, CHROME_TIMEOUT_MS);
    }
    public boolean isRewindFocused() { return false; }
    public boolean isCenterToggleFocused() { return false; }
    public boolean isForwardFocused() { return false; }
    public boolean isCenterControlsFocused() { return watchChrome.hasFocus(); }
    public boolean isRightRailFocused() { return watchChrome.hasFocus(); }
    public boolean hasControlFocus() { return watchChrome.hasFocus(); }
    public boolean isChromeVisible() { return chromeVisible; }

    public boolean isPrepared() {
        return player != null && prepared && !released;
    }

    public boolean isPlaying() {
        if (released) return false;
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            return playingState;
        }
        try {
            return player != null && player.isPlaying();
        } catch (Exception e) {
            return playingState;
        }
    }

    public long seekBy(long deltaMs) {
        if (player == null || !prepared) {
            if (item == null || item.durationMs <= 0 || released || failed) return -1;
            long dur = item.durationMs;
            long maxPos = deltaMs > 0 ? Math.max(0L, dur - 500L) : Math.max(0L, dur - 1L);
            long pos = Math.max(0L, Math.min(maxPos, restorePosition + deltaMs));
            restorePosition = pos;
            if (player != null) {
                try { player.seekTo(pos); } catch (Exception ignored) {}
            }
            lastTickSec = -1;
            onDanmakuUserSeek(pos, deltaMs);
            updateProgress(pos, dur);
            return pos;
        }
        try {
            long dur = player.getDuration();
            if (dur <= 0 || dur == C.TIME_UNSET) return -1;
            long maxPos = deltaMs > 0 ? Math.max(0L, dur - 500L) : Math.max(0L, dur - 1L);
            long cur = Math.max(0L, player.getCurrentPosition());
            long pos = Math.max(0L, Math.min(maxPos, cur + deltaMs));
            player.seekTo(pos);
            lastTickSec = -1;
            onDanmakuUserSeek(pos, pos - cur);
            updateProgress(pos, dur);
            if (wantPlay && !userPaused && !standbyMode) {
                if (!player.getPlayWhenReady()) player.setPlayWhenReady(true);
                startTicker();
            }
            return pos;
        } catch (Exception ignored) {
            return -1;
        }
    }

    public long position() {
        try {
            return player != null && prepared ? Math.max(0, player.getCurrentPosition()) : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    public long duration() {
        try {
            long dur = player != null && prepared ? player.getDuration() : 0;
            return dur == C.TIME_UNSET ? 0 : Math.max(0, dur);
        } catch (Exception e) {
            return 0;
        }
    }

    /** 当前是否持有存活的 ExoPlayer 实例（用于单解码器无黑屏原地换源）。 */
    public synchronized boolean hasLivePlayer() {
        return !released && !standbyMode && player != null;
    }

    /**
     * 参考 lvguo-core：将下一条视频直接追加到当前 ExoPlayer 播放队列中，
     * 由单解码器在后台提前缓冲头部与首帧，切集时 0ms 无黑屏切换且不占第二路硬解。
     */
    public synchronized boolean queueNext(Aweme next) {
        if (App.isLowRamDevice() || released || standbyMode || player == null || next == null
                || next.id == null || next.id.isEmpty()) return false;
        if (next.id.equals(queuedNextId)
                && player.getMediaItemCount() > player.getCurrentMediaItemIndex() + 1) {
            return true;
        }
        List<String> cand = next.playCandidates(App.get().store().quality());
        if (cand.isEmpty()) return false;
        if (cand.size() > 1) cand = PlayRoute.sort(cand);
        String nextUrl = cand.get(0);
        if (nextUrl == null || !nextUrl.startsWith("http")) return false;
        try {
            int curIdx = player.getCurrentMediaItemIndex();
            if (player.getMediaItemCount() > curIdx + 1) {
                player.removeMediaItems(curIdx + 1, player.getMediaItemCount());
            }
            MediaItem mi = new MediaItem.Builder()
                    .setUri(nextUrl)
                    .setMediaId(next.id)
                    .build();
            player.addMediaItem(mi);
            queuedNextId = next.id;
            queuedNextAweme = next;
            queuedNextUrls = cand;
            Diag.i("player", "queued-next id=" + next.id + " host=" + Diag.host(nextUrl));
            return true;
        } catch (Throwable t) {
            Diag.w("player", "queueNext failed: " + t.getClass().getSimpleName());
            return false;
        }
    }

    public synchronized boolean hasQueuedNext(String awemeId) {
        if (released || standbyMode || player == null
                || awemeId == null || awemeId.isEmpty()) return false;
        try {
            return awemeId.equals(queuedNextId)
                    && player.getMediaItemCount() > player.getCurrentMediaItemIndex() + 1;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** 无感切换到已入队的下一条视频（不销毁 ExoPlayer、不释放硬解、不黑屏）。 */
    public synchronized boolean advanceToQueuedNext(Aweme next, boolean alreadyAutoAdvanced) {
        if (released || standbyMode || player == null || next == null) return false;
        try {
            if (!alreadyAutoAdvanced) {
                if (player.getMediaItemCount() <= player.getCurrentMediaItemIndex() + 1) return false;
                player.seekToNextMediaItem();
            }
            int curIdx = player.getCurrentMediaItemIndex();
            if (curIdx > 0) {
                player.removeMediaItems(0, curIdx);
            }
            List<String> nextUrls = (next.id != null && next.id.equals(queuedNextId) && queuedNextUrls != null)
                    ? queuedNextUrls : next.playCandidates(App.get().store().quality());
            if (nextUrls.size() > 1) nextUrls = PlayRoute.sort(nextUrls);
            queuedNextId = "";
            queuedNextAweme = null;
            queuedNextUrls = null;

            resetStateForInPlaceSwitch(next, nextUrls, !alreadyAutoAdvanced);
            player.setRepeatMode((!overlayPinned && App.get().store().autoNext()) ? Player.REPEAT_MODE_OFF : Player.REPEAT_MODE_ONE);
            player.setVolume(1f);
            player.setPlayWhenReady(true);
            int st = player.getPlaybackState();
            if (st == Player.STATE_IDLE) {
                player.prepare();
                st = player.getPlaybackState();
            }
            prepared = (st == Player.STATE_READY);
            playingState = player.isPlaying();
            showInfoPreview();
            if (prepared) {
                applyVideoSize(player.getVideoSize());
                if (alreadyAutoAdvanced) {
                    markFirstFrameReady("auto");
                } else {
                    scheduleFirstFrameWatchdog();
                }
                startTicker();
            } else {
                scheduleStartupWatchdog(STARTUP_FAST_FAIL_MS);
                scheduleLoadingSpinner();
                if (playingState) startTicker();
            }
            Diag.i("player", "seamless-next id=" + next.id + " ready=" + prepared
                    + " playing=" + playingState + " auto=" + alreadyAutoAdvanced);
            return true;
        } catch (Throwable t) {
            Diag.w("player", "advanceToQueuedNext failed: " + t.getClass().getSimpleName());
            return false;
        }
    }

    /** 保活原地换源（上划或跳转时复用当前 ExoPlayer + SurfaceView，旧帧保底直至新首帧出画，避免黑屏与解码器重建）。 */
    public synchronized boolean replaceAwemeInPlace(Aweme a) {
        if (released || standbyMode || player == null || a == null) return false;
        String q = App.get().store().quality();
        List<String> cand = a.playCandidates(q);
        if (cand.isEmpty()) return false;
        if (cand.size() > 1) cand = PlayRoute.sort(cand);
        String url = cand.get(0);
        if (url == null || !url.startsWith("http")) return false;
        try {
            VideoCache.cancelPreload();
            queuedNextId = "";
            queuedNextAweme = null;
            queuedNextUrls = null;
            resetStateForInPlaceSwitch(a, cand, true);
            MediaItem mi = new MediaItem.Builder()
                    .setUri(url)
                    .setMediaId(a.id != null ? a.id : url)
                    .build();
            if (restorePosition > 0) {
                player.setMediaItem(mi, restorePosition);
            } else {
                player.setMediaItem(mi);
            }
            player.setRepeatMode((!overlayPinned && App.get().store().autoNext()) ? Player.REPEAT_MODE_OFF : Player.REPEAT_MODE_ONE);
            player.setVolume(1f);
            player.setPlayWhenReady(true);
            player.prepare();
            scheduleStartupWatchdog(STARTUP_FAST_FAIL_MS);
            scheduleLoadingSpinner();
            showInfoPreview();
            startTicker();
            Diag.i("player", "replace-in-place id=" + a.id + " host=" + Diag.host(url));
            return true;
        } catch (Throwable t) {
            Diag.w("player", "replaceAwemeInPlace failed: " + t.getClass().getSimpleName());
            return false;
        }
    }

    /** 单播放器原地切集时的轻量跟手滑入动效（只滑封面遮罩与信息层，不移动 SurfaceView）。 */
    public void playSlideInEffect(int dir) {
        float h = getHeight() > 0 ? getHeight() : Ui.dp(getContext(), 720);
        float shift = dir > 0 ? h * 0.28f : -h * 0.28f;
        if (coverView != null && coverView.getVisibility() == VISIBLE) {
            coverView.animate().cancel();
            coverView.setTranslationY(shift);
            coverView.setAlpha(0.75f);
            coverView.animate().translationY(0f).alpha(1f).setDuration(150)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator(1.8f)).start();
        }

    }

    private void markFirstFrameReady(String source) {
        if (released || standbyMode) return;
        renderedFirstFrame = true;
        handler.removeCallbacks(firstFrameTimeout);
        hideCoverMask();
        hideLoadingSpinner();
        restorePosition = 0;
        if (player != null) applyVideoSize(player.getVideoSize());
        if (infoPreviewVisible && !chromeVisible) {
            handler.removeCallbacks(hideInfoPreviewTask);
            // 手机端保留互动栏，中央播放控制层仍可自动隐藏。
        }
        sampleVideoColors();
        if (!firstFrameReported) {
            firstFrameReported = true;
            long firstFrameMs = SystemClock.elapsedRealtime() - attemptStarted;
            if (firstFrameMs <= 3200L) PlayRoute.recordSuccess(currentUrl(), firstFrameMs);
            else if (firstFrameMs >= 6500L) PlayRoute.recordFailure(currentUrl());
            Diag.i("player", "first-frame src=" + source + " elapsed=" + firstFrameMs + " idx=" + urlIndex);
            if (wantPlay && item != null && App.get().store().danmakuOn()) {
                startTimelineDanmaku();
            }
            if (actions != null) actions.onVideoPlaying();
        }
    }

    private void resetStateForInPlaceSwitch(Aweme a, List<String> newUrls, boolean showCover) {
        cancelPlaybackGestures();
        lastColorSample = 0;
        ambient.reset();
        panelViewportWidth = panelViewportHeight = 0;
        overlayPinned = false;
        App.get().api().applyKnownInteractions(a);
        item = a;
        itemGeneration++;
        probeGeneration++;
        probePending = false;
        detailRefreshed = false;
        rotationDegrees = 0;
        auto4kDowngraded = false;
        videoW = a.videoWidth;
        videoH = a.videoHeight;
        wantPlay = true;
        userPaused = false;
        standbyMode = false;
        lastTickSec = -1;
        long savedPos = PlaybackMemory.get(a.id);
        long initDur = a.durationMs;
        if (initDur > 0L && savedPos >= initDur) savedPos = 0L;
        restorePosition = savedPos;
        liked = a.userDigged == 1;
        collected = a.userCollected == 1;
        prepared = false;
        renderedFirstFrame = false;
        firstFrameReported = false;
        playbackRebuffers = 0;
        failed = false;
        urlIndex = 0;
        urls = newUrls != null ? newUrls : new ArrayList<>();
        attemptStarted = SystemClock.elapsedRealtime();
        transferredBytes.set(0L);
        lastStartupBytes = 0L;
        lastBufferedPosition = 0L;
        rebufferStartBytes = 0L;
        rebufferStartPosition = 0L;
        errorBox.setVisibility(GONE);
        handler.removeCallbacks(hideChromeTask);
        handler.removeCallbacks(hideInfoPreviewTask);
        handler.removeCallbacks(startupTimeout);
        handler.removeCallbacks(bufferTimeout);
        handler.removeCallbacks(firstFrameTimeout);
        applyChromeVisibilityNow(false, false);
        hideLoadingSpinner();
        if (showCover) {
            coverView.setTag(null);
            coverView.setTranslationY(0f);
            showCoverMask();
            if (a.cover != null && !a.cover.isEmpty()) {
                int cw = App.isLowRamDevice() ? 540 : 1280;
                ink.pengfei.douyin.util.Images.load(a.cover, coverView, cw, 0);
            }
        }
        fitMedia(videoW, videoH);
        bindAwemeMetadata(a);
        watchChrome.updateClock(restorePosition, initDur, fmt(restorePosition));
        danmakuGeneration++;
        timelineDanmaku.clear();
        loadedDanmakuIds.clear();
        loadedDanmakuBuckets.clear();
        emittedDanmakuKeys.clear();
        recentDanmakuTexts.clear();
        danmakuCursor = 0;
        lastDanmakuMediaPos = -1L;
        danmakuServerTotal = -1L;
        danmaku.clear();
        danmaku.setTopInsetPx(Ui.dp(getContext(), topBarVisible ? 56 : 6), false);
        danmaku.applySettings();
        danmaku.setPaused(false);
        handler.removeCallbacks(danmakuPump);
        paintCenterToggle();
    }

    public synchronized void releasePlayer() {
        cancelPlaybackGestures();
        stopTicker();
        queuedNextId = "";
        queuedNextAweme = null;
        queuedNextUrls = null;
        handler.removeCallbacks(startupTimeout);
        handler.removeCallbacks(bufferTimeout);
        handler.removeCallbacks(firstFrameTimeout);
        renderedFirstFrame = false;
        firstFrameReported = false;
        showCoverMask();
        if (player != null) {
            try { player.clearVideoSurfaceView(surfaceView); } catch (Throwable ignored) {}
            try { player.clearVideoTextureView(textureView); } catch (Throwable ignored) {}
            try { player.stop(); } catch (Throwable ignored) {}
            try { player.release(); } catch (Throwable ignored) {}
            player = null;
        }
        surfaceView.setVisibility(GONE);
        textureView.setVisibility(GONE);
        prepared = false;
    }

    public void releaseAll() {
        released = true;
        refreshPrimaryChrome();
        playingState = false;
        standbyMode = false;
        hideLoadingSpinner();
        handler.removeCallbacksAndMessages(null);
        releasePlayer();
        danmaku.clear();
    }

    /** Tiny, throttled frame samples; SurfaceView remains in use on low-memory devices. */
    private void sampleVideoColors() {
        if (actions == null || standbyMode || released || !renderedFirstFrame || colorSamplePending) return;
        long now = SystemClock.elapsedRealtime();
        if (now - lastColorSample < 2000L) return;
        lastColorSample = now;
        try {
            if (textureView.getVisibility() == VISIBLE && textureView.isAvailable()) {
                int sampleSize = watchChrome.materialSampleSize();
                android.graphics.Bitmap b = textureView.getBitmap(sampleSize, sampleSize);
                if (b != null) { try { publishVideoColors(b); } finally { b.recycle(); } return; }
            }
            if (Build.VERSION.SDK_INT >= 24 && surfaceView.getVisibility() == VISIBLE
                    && surfaceView.getHolder().getSurface().isValid()) {
                final int sampleSize = watchChrome.materialSampleSize();
                final android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(sampleSize, sampleSize,
                        android.graphics.Bitmap.Config.ARGB_8888);
                final long generation = itemGeneration;
                final ExoPlayer source = player;
                colorSamplePending = true;
                try {
                    android.view.PixelCopy.request(surfaceView, b, result -> {
                        colorSamplePending = false;
                        try {
                            if (generation == itemGeneration && source == player && !released && !standbyMode) {
                                if (result == android.view.PixelCopy.SUCCESS) publishVideoColors(b);
                                else sampleCoverColors();
                            }
                        } catch (Exception ignored) { /* retain current safe color */ }
                        finally { b.recycle(); }
                    }, new Handler(Looper.getMainLooper()));
                    return;
                } catch (Exception e) {
                    colorSamplePending = false;
                    b.recycle();
                }
            }
            sampleCoverColors();
        } catch (Exception ignored) { /* secure/unsupported surfaces: retain safe default color */ }
    }

    private void sampleCoverColors() {
        android.graphics.drawable.Drawable d = coverView.getDrawable();
        if (d instanceof android.graphics.drawable.BitmapDrawable) {
            android.graphics.Bitmap b = ((android.graphics.drawable.BitmapDrawable) d).getBitmap();
            if (b != null && !b.isRecycled()) publishVideoColors(b);
        }
    }

    private void publishVideoColors(android.graphics.Bitmap b) {
        if (actions == null || b.getWidth() <= 0 || b.getHeight() <= 0) return;
        int r = 0, g = 0, blue = 0, top = 0;
        int count = 0;
        for (int yi = 0; yi < 3; yi++) for (int xi = 0; xi < 8; xi++) {
            int x = Math.min(b.getWidth() - 1, (int) ((xi + .5f) * b.getWidth() / 8));
            int y = Math.min(b.getHeight() - 1, (int) ((.78f + yi * .09f) * b.getHeight()));
            int c = b.getPixel(x, y);
            r += Color.red(c); g += Color.green(c); blue += Color.blue(c);
            int t = b.getPixel(x, Math.min(b.getHeight() - 1, (int) ((.03f + yi * .05f) * b.getHeight())));
            top += (Color.red(t) * 299 + Color.green(t) * 587 + Color.blue(t) * 114) / 1000;
            count++;
        }
        // Darken just enough to preserve white dock labels on bright frames.
        int bottom = Color.rgb(r * 35 / (100 * count), g * 35 / (100 * count), blue * 35 / (100 * count));
        View video = textureView.getVisibility() == VISIBLE ? textureView : surfaceView;
        // Letterboxed/rotated frames generally leave the status area black.
        boolean lightTop = rotationDegrees == 0 && video.getTop() <= Ui.dp(getContext(), 2)
                && top / count > 160;
        watchChrome.setBackdrop(b, sampleTint(b,.28f,.92f),sampleTint(b,.88f,.88f));
        if (!App.isLowRamDevice()) ambient.update(sampleTint(b,.25f,.25f),sampleTint(b,.75f,.82f));
        actions.onVideoColors(bottom, lightTop);
    }

    /** Average a small neighbourhood of the existing throttled frame sample. */
    private static int sampleTint(android.graphics.Bitmap b, float fx, float fy) {
        int r=0, g=0, blue=0;
        for (int dy=-1;dy<=1;dy++) for (int dx=-1;dx<=1;dx++) {
            int x=Math.max(0,Math.min(b.getWidth()-1,Math.round(fx*(b.getWidth()-1))+dx));
            int y=Math.max(0,Math.min(b.getHeight()-1,Math.round(fy*(b.getHeight()-1))+dy));
            int color=b.getPixel(x,y);
            r+=Color.red(color); g+=Color.green(color); blue+=Color.blue(color);
        }
        return Color.rgb(r/9,g/9,blue/9);
    }

    private void updateProgress(long pos, long dur) {
        long cleanDur = dur == C.TIME_UNSET ? 0 : dur;
        watchChrome.updateClock(pos, cleanDur, fmt(pos));
        if (item != null && !standbyMode && prepared) {
            PlaybackMemory.save(item.id, pos, cleanDur);
        }
        if (listener != null) listener.onProgress(this, pos, cleanDur);
    }

    private void startTicker() {
        if (tickerRunning || released || !isAttachedToWindow()) return;
        tickerRunning = true;
        handler.removeCallbacks(ticker);
        handler.post(ticker);
    }

    private void stopTicker() {
        tickerRunning = false;
        handler.removeCallbacks(ticker);
    }

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (!tickerRunning || released || player == null || !isAttachedToWindow()) {
                tickerRunning = false;
                return;
            }
            try {
                int st = player.getPlaybackState();
                boolean playing = player.isPlaying();
                if (playing) {
                    long pos = Math.max(0, player.getCurrentPosition());
                    if (!renderedFirstFrame && st == Player.STATE_READY
                            && (pos > 20L || SystemClock.elapsedRealtime() - attemptStarted >= 120L)) {
                        markFirstFrameReady("ticker");
                    }
                    long dur = player.getDuration();
                    updateProgress(pos, dur);
                    sampleVideoColors();
                    handler.postDelayed(this, renderedFirstFrame ? 500 : 80);
                } else if (wantPlay && !standbyMode && player.getPlayWhenReady()
                        && (st == Player.STATE_READY || st == Player.STATE_BUFFERING)) {
                    handler.postDelayed(this, 100);
                } else {
                    tickerRunning = false;
                }
            } catch (Exception ignored) {
                tickerRunning = false;
            }
        }
    };

    public static String fmt(long ms) {
        long s = Math.max(0, ms / 1000);
        return String.format(Locale.US, "%02d:%02d", s / 60, s % 60);
    }
}
