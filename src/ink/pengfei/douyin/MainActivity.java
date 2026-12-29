package ink.pengfei.douyin;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import ink.pengfei.douyin.model.Aweme;
import ink.pengfei.douyin.model.Friend;
import ink.pengfei.douyin.net.DouyinApi;
import ink.pengfei.douyin.ui.FeedView;
import ink.pengfei.douyin.ui.GlassMaterial;
import ink.pengfei.douyin.ui.VideoBars;
import ink.pengfei.douyin.ui.IconView;
import ink.pengfei.douyin.ui.Ui;
import ink.pengfei.douyin.ui.page.FollowPage;
import ink.pengfei.douyin.ui.page.LivePage;
import ink.pengfei.douyin.ui.page.MePage;
import ink.pengfei.douyin.ui.page.SearchPage;
import ink.pengfei.douyin.ui.page.ShellHost;
import ink.pengfei.douyin.ui.page.ShellPage;
import ink.pengfei.douyin.ui.widget.AppDialog;
import ink.pengfei.douyin.ui.widget.FocusScrollView;
import ink.pengfei.douyin.util.Async;
import ink.pengfei.douyin.util.Diag;
import ink.pengfei.douyin.util.Store;
import ink.pengfei.douyin.util.Theme;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity implements FeedView.Host {
    public static final String EXTRA_SKIP_ACCOUNT_PICKER = "skip_account_picker";
    private static final int REQ_LOGIN = 100;
    private static final int REQ_SWITCH_ACCOUNT = 101;
    private static final int TOP_BAR_H = GlassMaterial.NAV_HEIGHT + 12;
    private static final String[] TAB_NAMES = {"直播", "关注", "推荐", "搜索", "我的"};
    private static final int TAB_LIVE = 0, TAB_FOLLOW = 1, TAB_FEED = 2, TAB_SEARCH = 3, TAB_ME = 4;

    private FrameLayout root;
    private FrameLayout pageHost;
    private FrameLayout loadingLayer;
    private TextView loadingText;
    private TextView retryBtn;
    private FeedView feed;
    private FrameLayout dockHost;
    private LinearLayout dockPillGroup;
    private GlassMaterial dockGlass;
    private boolean dockVideo;
    private final FrameLayout[] tabViews = new FrameLayout[TAB_NAMES.length];
    private final IconView[] tabIcons = new IconView[TAB_NAMES.length];
    private int videoDockColor = android.graphics.Color.BLACK;
    private boolean videoLightTop;
    private boolean videoBarsActive;
    private final TextView[] tabLabels = new TextView[TAB_NAMES.length];
    private final View[] tabLines = new View[TAB_NAMES.length];
    private final ShellPage[] pages = new ShellPage[TAB_NAMES.length];
    private int selected = TAB_FEED;
    private boolean switchingTab;
    private boolean otherTabsPreloaded;
    private boolean feedLoading;
    private int feedAccountSession;
    private int feedRequestVersion;
    private int feedNoGrowthRetries;
    private static int feedHistorySyncedSession;
    private ProgressBar loadingSpinner;
    private final Handler handler = new Handler(Looper.getMainLooper());
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        App.get().accounts().syncCurrentSessionToVault();
        if (savedInstanceState == null
                && !getIntent().getBooleanExtra(EXTRA_SKIP_ACCOUNT_PICKER, false)
                && !App.isColdStartAccountPicked()
                && App.get().accounts().count() > 0) {
            if (!tryAutoEnterDefaultAccount()) {
                startActivity(new Intent(this, AccountPickerActivity.class)
                        .putExtra(AccountPickerActivity.EXTRA_COLD_START, true));
                finish();
                return;
            }
        }
        if (toLoginIfNeeded()) return;
        Theme.applyWindow(this);
        buildRoot();
        feedAccountSession = App.get().api().loginSessionVersion();
        if (savedInstanceState != null) {
            selectTab(savedInstanceState.getInt("tab", TAB_FEED), true);
        } else {
            updateDockAppearance(false);
            paintTabs();
            if (feed != null) feed.requestFocus();
        }
        preloadOtherTabs();
        loadFeed();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("tab", selected);
        super.onSaveInstanceState(state);
    }

    /**
     * 若用户设置了「启动默认账号」，或关闭了「启动时选择账号」，尝试直接以对应有效账号进入播放。
     * 返回 false 时回退到冷启动账号选择页（例如默认账号已失效需要重新扫码）。
     */
    private boolean tryAutoEnterDefaultAccount() {
        ink.pengfei.douyin.util.Store store = App.get().store();
        ink.pengfei.douyin.util.AccountVault vault = App.get().accounts();
        String defaultId = store.defaultAccountId();
        boolean hasDefault = defaultId != null && !defaultId.isEmpty();
        if (!hasDefault && store.startupAccountPicker()) {
            return false;
        }
        String targetId = defaultId;
        if (!hasDefault) {
            ink.pengfei.douyin.util.AccountVault.AccountRecord rec = vault.activeRecord();
            if (rec == null) {
                java.util.List<ink.pengfei.douyin.util.AccountVault.AccountRecord> all = vault.list();
                if (!all.isEmpty()) {
                    int idx = Math.max(0, Math.min(all.size() - 1, vault.preferredFocusIndex()));
                    rec = all.get(idx);
                }
            }
            targetId = rec != null ? rec.id : "";
        }
        if (targetId == null || targetId.isEmpty()) return false;

        boolean ready;
        if (targetId.equals(vault.activeAccountId()) && App.get().api().loggedIn()) {
            ready = true;
        } else {
            ready = vault.activateAccount(targetId);
        }
        if (ready) {
            App.setGuestMode(false);
            App.markColdStartAccountPicked();
            Diag.i("account", "cold-start auto-enter id=" + targetId
                    + " mode=" + (hasDefault ? "default" : "picker_off"));
            return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- layout

    private void buildRoot() {
        root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);

        feed = new FeedView(this);
        feed.setFilterSeenFromStore(true);
        feed.setHost(this);
        feed.setFullscreen(true);
        root.addView(feed, contentArea());

        pageHost = new FrameLayout(this);
        pageHost.setBackgroundColor(Ui.BG);
        pageHost.setVisibility(View.GONE);
        root.addView(pageHost, contentArea());

        buildLoadingLayer();
        buildTopDock();
        updateDockAppearance();
        setContentView(root);
    }

    private void buildTopDock() {
        dockHost = new FrameLayout(this);
        FrameLayout.LayoutParams nav = new FrameLayout.LayoutParams(-1, Ui.dp(this, TOP_BAR_H), Gravity.BOTTOM);
        root.addView(dockHost, nav);
        dockPillGroup = Ui.row(this);
        dockPillGroup.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout.LayoutParams dockLp = new FrameLayout.LayoutParams(-1, Ui.dp(this, GlassMaterial.NAV_HEIGHT), Gravity.CENTER);
        dockLp.leftMargin = dockLp.rightMargin = Ui.dp(this, 12);
        dockHost.addView(dockPillGroup, dockLp);
        Ui.padding(dockPillGroup, 5, 5, 5, 5);
        dockPillGroup.setClipChildren(false);
        dockGlass = null;
        int[] icons = {IconView.LIVE, IconView.FRIENDS, IconView.HEART, IconView.SEARCH, IconView.USER};
        for (int i = 0; i < TAB_NAMES.length; i++) {
            final int index = i;
            FrameLayout tab = new FrameLayout(this);
            LinearLayout content = Ui.column(this);
            content.setGravity(Gravity.CENTER);
            IconView icon = new IconView(this, icons[i], 22);
            icon.setColor(Ui.TEXT_2);
            content.addView(icon, Ui.lp(Ui.dp(this, 23), Ui.dp(this, 23)));
            TextView label = Ui.text(this, TAB_NAMES[i], 11, Ui.TEXT_2, false);
            content.addView(label, Ui.margin(-2, -2, 0, Ui.dp(this, 3), 0, 0));
            tab.addView(content, match());
            View line = new View(this);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 2), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            lp.bottomMargin = Ui.dp(this, 2);
            tab.addView(line, lp);
            tabViews[i] = tab;
            tabIcons[i] = icon;
            tabLabels[i] = label;
            tabLines[i] = line;
            tab.setContentDescription(TAB_NAMES[i]);
            tab.setOnClickListener(v -> {
                if (index != selected) v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                selectTab(index, true);
            });
            dockPillGroup.addView(tab, new LinearLayout.LayoutParams(0, -1, 1f));
        }
    }


    private void updateDockAppearance() {
        updateDockAppearance(false);
    }

    private void updateDockAppearance(boolean animateVisibility) {
        if (dockHost == null) return;
        boolean playingPage = selected == TAB_FEED && feed != null && feed.current() != null;
        if (playingPage) {
            VideoBars.apply(this, videoDockColor, videoLightTop);
            feed.setTopBarVisible(true, false);
            videoBarsActive = true;
        } else if (videoBarsActive) {
            Theme.applyWindow(this);
            feed.setTopBarVisible(false, false);
            videoBarsActive = false;
        }
        dockHost.setBackgroundColor(playingPage ? videoDockColor : Ui.BG);
        if (dockGlass == null || dockVideo != playingPage) {
            dockVideo = playingPage;
            dockGlass = Ui.glass(this, 100, playingPage, false);
            dockPillGroup.setBackground(dockGlass);
        }
        dockGlass.setBackdrop(playingPage ? videoDockColor : Ui.SURFACE_2,
                playingPage ? videoDockColor : Ui.SURFACE);
        dockHost.setVisibility(View.VISIBLE);
        dockHost.bringToFront();
    }


    private void buildLoadingLayer() {
        loadingLayer = new FrameLayout(this);
        loadingLayer.setBackgroundColor(Ui.BG);
        LinearLayout center = Ui.column(this);
        center.setGravity(Gravity.CENTER_HORIZONTAL);
        center.addView(Ui.brandIcon(this, 56), Ui.lp(Ui.dp(this, 56), Ui.dp(this, 56)));
        TextView name = Ui.wordmark(this, 22);
        center.addView(name, Ui.margin(-2, -2, 0, Ui.dp(this, 14), 0, Ui.dp(this, 24)));
        loadingSpinner = new ProgressBar(this);
        loadingSpinner.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(Ui.PRIMARY));
        center.addView(loadingSpinner, Ui.lp(Ui.dp(this, 32), Ui.dp(this, 32)));
        loadingText = Ui.text(this, "", 13, Ui.TEXT_3, false);
        loadingText.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 12));
        loadingText.setVisibility(View.GONE);
        center.addView(loadingText, Ui.lp(-2, -2));
        retryBtn = Ui.action(this, "重新加载", IconView.REFRESH, false);
        retryBtn.setVisibility(View.GONE);
        retryBtn.setOnClickListener(v -> loadFeed());
        center.addView(retryBtn, Ui.lp(-2, Ui.dp(this, 44)));
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.gravity = Gravity.CENTER;
        loadingLayer.addView(center, cp);
        root.addView(loadingLayer, contentArea());
    }

    private FrameLayout.LayoutParams contentArea() {
        FrameLayout.LayoutParams p = match();
        p.bottomMargin = Ui.dp(this, TOP_BAR_H);
        return p;
    }

    private FrameLayout.LayoutParams match() {
        return new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    // ---------------------------------------------------------------- tab state


    private void selectTab(int index, boolean enterContent) {
        if (index < 0 || index >= TAB_NAMES.length || switchingTab) return;
        switchingTab = true;
        try {
            if (index != selected || (index != TAB_FEED && pages[index] == null)) {
                selected = index;
                if (index == TAB_FEED) showFeed(); else showPage(index);
            }
            updateDockAppearance();
            paintTabs();
        } finally { switchingTab = false; }
    }


    private void showFeed() {
        refreshFeedAccount();
        pageHost.setVisibility(View.GONE);
        for (int i = 0; i < pages.length; i++) {
            if (i != TAB_FEED && pages[i] != null) {
                pages[i].onHide();
                pages[i].setVisibility(View.GONE);
            }
        }
        feed.setVisibility(View.VISIBLE);
        loadingLayer.setVisibility(feed.items().isEmpty() ? View.VISIBLE : View.GONE);
        if (!feed.items().isEmpty()) feed.play();
    }

    private void showPage(int index) {
        feed.stop();
        feed.setVisibility(View.GONE);
        loadingLayer.setVisibility(View.GONE);
        pageHost.setVisibility(View.VISIBLE);
        ShellPage page = pageFor(index);
        for (int i = 0; i < pages.length; i++) {
            if (i != TAB_FEED && pages[i] != null) {
                if (i != index) pages[i].onHide();
                pages[i].setVisibility(i == index ? View.VISIBLE : View.GONE);
            }
        }
        if (index != TAB_LIVE) Ui.enter(page, 0, 12, 200);
        page.onShow();
    }

    /** 原地平滑切换主题色板并保持设置页焦点，避免 Activity recreate 黑屏闪烁。 */
    public void applyThemeInPlace(final String focusKey) {
        if (root == null) {
            recreate();
            return;
        }
        final View oldRoot = root;
        final List<Aweme> savedFeed = new java.util.ArrayList<>(feed.items());
        oldRoot.animate().alpha(0f).setDuration(140).setInterpolator(Ui.ease()).withEndAction(() -> {
            Theme.applyWindow(this);
            videoBarsActive = false;
            for (int i = 0; i < pages.length; i++) {
                if (pages[i] != null) {
                    pages[i].onHide();
                    pages[i].onDestroy();
                }
                pages[i] = null;
            }
            if (feed != null) feed.destroy();
            selected = TAB_FEED;
            buildRoot();
            if (!savedFeed.isEmpty()) {
                feed.showItems(savedFeed, 0);
                feed.stop();
                loadingLayer.setVisibility(View.GONE);
            }
            root.setAlpha(0f);
            selectTab(TAB_ME, true);
            if (pages[TAB_ME] instanceof MePage && focusKey != null) {
                ((MePage) pages[TAB_ME]).openSettingsTab(focusKey);
            }
            root.animate().alpha(1f).setDuration(200).setInterpolator(Ui.ease()).start();
        }).start();
    }

    private ShellPage pageFor(int index) {
        if (pages[index] != null) return pages[index];
        ShellHost host = shellHost();
        switch (index) {
            case TAB_LIVE: pages[index] = new LivePage(this, host); break;
            case TAB_FOLLOW: pages[index] = new FollowPage(this, host); break;
            case TAB_SEARCH: pages[index] = new SearchPage(this, host); break;
            case TAB_ME: pages[index] = new MePage(this, host); break;
            default: return null;
        }
        pages[index].setVisibility(View.GONE);
        pageHost.addView(pages[index], match());
        return pages[index];
    }

    private void preloadOtherTabs() {
        if (otherTabsPreloaded) return;
        otherTabsPreloaded = true;
        if (App.isLowRamDevice()) return;
        int[] targets = {TAB_LIVE, TAB_FOLLOW, TAB_ME};
        long[] delays = {150L, 1200L, 2200L};
        for (int i = 0; i < targets.length; i++) {
            final int tab = targets[i];
            handler.postDelayed(() -> {
                if (isFinishing() || isDestroyed()) return;
                ShellPage p = pageFor(tab);
                if (p != null) p.preload();
            }, delays[i]);
        }
    }


    private void paintTabs() {
        for (int i = 0; i < tabViews.length; i++) {
            boolean active = selected == i;
            boolean video = selected == TAB_FEED && feed != null && feed.current() != null;
            int color = video ? (active ? 0xFFFFFFFF : 0xFFD8D8D8) : (active ? Ui.TEXT : Ui.TEXT_2);
            tabLabels[i].setTextColor(color);
            if (tabIcons[i] != null) tabIcons[i].setColor(color);
            tabLabels[i].setTypeface(Typeface.defaultFromStyle(active ? Typeface.BOLD : Typeface.NORMAL));
            tabLines[i].setVisibility(View.GONE);
            tabViews[i].setBackground(active ? Ui.glass(this, 100, video, true) : null);
            if (active && video && tabViews[i].getBackground() instanceof GlassMaterial)
                ((GlassMaterial) tabViews[i].getBackground()).setBackdrop(videoDockColor, videoDockColor);
            tabViews[i].setSelected(active);
        }
    }


    // ---------------------------------------------------------------- feed loading

    private final Runnable feedTopUp = this::loadFeed;
    private final Runnable feedWatchdog = new Runnable() {
        @Override public void run() {
            if (!feedLoading) return;
            feedLoading = false;
            Diag.w("feed", "watchdog fired size=" + feed.items().size());
            if (feed.items().isEmpty()) showFeedLoadError();
        }
    };

    private void loadFeed() {
        if (feedLoading || isFinishing() || isDestroyed()) return;
        handler.removeCallbacks(feedTopUp);
        feedLoading = true;
        final int request = ++feedRequestVersion;
        final int session = feedAccountSession;
        final boolean firstPage = feed.items().isEmpty();
        Store store = App.get().store();
        DouyinApi api = App.get().api();
        Set<String> excludeIds = store.seenFeedIds();
        excludeIds.addAll(feed.sessionItemIds());
        Diag.i("feed", "load start signedIn=" + (session != 0) + " first=" + firstPage
                + " size=" + feed.items().size());
        if (firstPage && selected == TAB_FEED) {
            loadingLayer.setVisibility(View.VISIBLE);
            loadingText.setText("");
            loadingText.setVisibility(View.GONE);
            retryBtn.setVisibility(View.GONE);
            loadingSpinner.setVisibility(View.VISIBLE);
        }
        // 兜底：请求挂起超过 35 秒时解除加载态，避免一直转圈。
        handler.removeCallbacks(feedWatchdog);
        handler.postDelayed(feedWatchdog, 35000);
        Async.run(() -> api.feed(10, excludeIds, firstPage, store::nextFeedRefreshIndex), (list, error) -> {
            if (request != feedRequestVersion) return;
            handler.removeCallbacks(feedWatchdog);
            Diag.i("feed", "load done count=" + (list == null ? -1 : list.size())
                    + " error=" + (error == null ? "none" : error.getClass().getSimpleName()));
            if (isFinishing() || isDestroyed()) return;
            if (session != api.loginSessionVersion()) {
                feedLoading = false;
                refreshFeedAccount();
                loadFeed();
                return;
            }
            int previousSize = feed.items().size();
            feedLoading = true;
            try {
                feed.addItems(list);
            } finally {
                feedLoading = false;
            }
            syncFeedHistory(api, store, session);
            int size = feed.items().size();
            boolean grew = size > previousSize;
            if (grew) feedNoGrowthRetries = 0;
            if (grew && firstPage) {
                Ui.fadeOut(loadingLayer, 220);
                preloadOtherTabs();
                if (selected == TAB_FEED) feed.showInfoPreview();
            } else if (size == 0) {
                showFeedLoadError();
            } else if (firstPage) {
                loadingLayer.setVisibility(View.GONE);
            }
            if (size <= 5 && list != null && !list.isEmpty() && (grew || feedNoGrowthRetries < 2)) {
                if (!grew) feedNoGrowthRetries++;
                handler.postDelayed(feedTopUp, 300);
            }
        });
    }

    private void showFeedLoadError() {
        loadingText.setText("推荐暂时无法加载");
        loadingText.setVisibility(View.VISIBLE);
        retryBtn.setVisibility(View.VISIBLE);
        loadingSpinner.setVisibility(View.GONE);
        if (selected == TAB_FEED && !tabViews[TAB_FEED].hasFocus()) retryBtn.requestFocus();
    }

    private static void syncFeedHistory(DouyinApi api, Store store, int session) {
        if (session == 0 || feedHistorySyncedSession == session) return;
        feedHistorySyncedSession = session;
        Async.run(() -> {
            if (api.loginSessionVersion() != session) return null;
            List<Aweme> history = api.history();
            Set<String> ids = new LinkedHashSet<>();
            for (int i = history.size() - 1; i >= 0; i--) ids.add(history.get(i).id);
            if (api.loginSessionVersion() == session) store.markFeedSeen(ids);
            return null;
        }, null);
    }

    // ---------------------------------------------------------------- host

    private ShellHost shellHost() {
        return new ShellHost() {
            @Override public void toast(String msg) { MainActivity.this.toast(msg); }

            @Override public void openLogin() {
                MainActivity.this.openLogin();
            }

            @Override public void openAccountSwitcher() {
                AccountPickerActivity.openForSwitch(MainActivity.this, REQ_SWITCH_ACCOUNT);
            }




            @Override public void playRecent(int index) {
                PlayerActivity.openRecent(MainActivity.this, index);
            }

            @Override public void refreshDanmakuSettings() {
                feed.refreshDanmakuSettings();
                if (pages[TAB_LIVE] instanceof LivePage) {
                    ((LivePage) pages[TAB_LIVE]).refreshDanmakuSettings();
                }
            }

            @Override public void refreshPlaybackSettings() {
                feed.refreshPlaybackSettings();
            }

            @Override public void onTabStep(int dir) {
                MainActivity.this.onTabStep(dir);
            }

            @Override public boolean isFullscreen() {
                return true;
            }

            @Override public void onToggleFullscreen() {
            }

            @Override public void onChromeVisibilityChanged(boolean visible) {
                MainActivity.this.onChromeVisibilityChanged(visible);
            }
        };
    }

    @Override
    public void onOpenProfile(Aweme a) {
        if (a == null || a.authorSecUid == null || a.authorSecUid.isEmpty()) {
            toast("作者信息缺失");
            return;
        }
        Intent i = new Intent(this, ProfileActivity.class);
        i.putExtra("secUid", a.authorSecUid);
        i.putExtra("name", a.authorName);
        startActivity(i);
    }

    @Override
    public void onShare(Aweme a) {
        if (a == null) return;
        ink.pengfei.douyin.ui.widget.ShareDialog.show(this, a);
    }

    @Override
    public void onLoginRequired() {
        toast("点赞需要先扫码登录");
        openLogin();
    }

    @Override
    public void onNearEnd() {
        loadFeed();
    }

    @Override
    public void onProgressSave(Aweme a, long positionMs) {
        if (a != null) App.get().store().addRecent(a);
    }

    @Override public void onTabStep(int dir) { }

    @Override
    public boolean supportsFullscreen() {
        return false;
    }

    @Override
    public boolean isFullscreen() {
        return true;
    }

    @Override
    public void onToggleFullscreen() {
    }

    @Override
    public void onPlaybackError(Aweme a) {
    }

    @Override public void onChromeVisibilityChanged(boolean visible) { }

    @Override public void onItemChanged(Aweme a) {
        videoDockColor = android.graphics.Color.BLACK;
        videoLightTop = false;
        if (selected == TAB_FEED) {
            updateDockAppearance();
            paintTabs();
        }
    }

    @Override public void onVideoColors(int bottom, boolean lightTop) {
        if (selected != TAB_FEED || feed == null || feed.current() == null || !videoBarsActive) return;
        if (videoDockColor == bottom && videoLightTop == lightTop) return;
        videoDockColor = bottom;
        videoLightTop = lightTop;
        dockHost.setBackgroundColor(bottom);
        if (dockGlass != null) dockGlass.setBackdrop(bottom, bottom);
        if (tabViews[selected] != null && tabViews[selected].getBackground() instanceof GlassMaterial)
            ((GlassMaterial) tabViews[selected].getBackground()).setBackdrop(bottom, bottom);
        VideoBars.apply(this, bottom, lightTop);
    }


    // ---------------------------------------------------------------- back


    private void handleBack() {
        if (selected == TAB_FEED && feed != null &&
                (feed.exitClearScreen() || (feed.menuOpen() && feed.dismissUiMenu()))) return;
        if (selected != TAB_FEED) {
            if (pages[selected] != null && pages[selected].onBack()) return;
            selectTab(TAB_FEED, true);
            return;
        }
        AppDialog.confirm(this, "退出 NLdy？", "再次确认后将退出应用。", "退出", this::finish);
    }


    private static boolean isUnder(ViewGroup parent, View child) {
        View v = child;
        while (v != null) {
            if (v == parent) return true;
            if (!(v.getParent() instanceof View)) return false;
            v = (View) v.getParent();
        }
        return false;
    }

    @Override
    public void onBackPressed() {
        handleBack();
    }

    // ---------------------------------------------------------------- lifecycle

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if ((requestCode == REQ_LOGIN || requestCode == REQ_SWITCH_ACCOUNT) && resultCode == RESULT_OK && App.get().api().loggedIn()) {
            toast("登录成功");
            refreshFeedAccount();
            if (feed.items().isEmpty()) {
                loadFeed();
            }
            if (selected == TAB_FEED) feed.requestFocus();
            else if (pages[selected] != null) pages[selected].onShow();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isFinishing()) return;
        if (toLoginIfNeeded() || feed == null) return;
        refreshFeedAccount();
        if (selected == TAB_FEED) {
            updateDockAppearance();
            feed.refreshDanmakuSettings();
            if (!feed.items().isEmpty() && loadingLayer.getVisibility() != View.VISIBLE) feed.play();
        } else if (pages[selected] != null) {
            pages[selected].onShow();
        }
    }

    private boolean toLoginIfNeeded() {
        if (App.get().api().loggedIn() || App.isGuestMode()) return false;
        startActivity(new Intent(this, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
        finish();
        return true;
    }

    private void refreshFeedAccount() {
        int session = App.get().api().loginSessionVersion();
        if (session == feedAccountSession) return;
        feedAccountSession = session;
        feedNoGrowthRetries = 0;
        feed.clearItems();
        loadFeed();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (selected == TAB_FEED && feed != null) feed.stop();
        if (selected != TAB_FEED && pages[selected] != null) pages[selected].onHide();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        for (int i = 0; i < pages.length; i++) {
            if (pages[i] != null) {
                pages[i].onDestroy();
                pages[i] = null;
            }
        }
        if (feed != null) feed.destroy();
    }

    private void openLogin() {
        startActivityForResult(new Intent(this, LoginActivity.class), REQ_LOGIN);
    }

    private void toast(String msg) {
        if (root != null) Ui.notice(root, msg);
        else Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }


}
