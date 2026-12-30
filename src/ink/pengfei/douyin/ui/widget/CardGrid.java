package ink.pengfei.douyin.ui.widget;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;

import ink.pengfei.douyin.ui.Ui;
import ink.pengfei.douyin.App;
import ink.pengfei.douyin.util.Store;

import java.util.ArrayList;
import java.util.List;

/** 自动列数、分批渲染、焦点驱动追加的卡片网格。 */
public class CardGrid extends LinearLayout {
    public static class Card {
        public String id = "";
        public String cover = "";
        public String title = "";
        public String badge = "";
        public String topBadge = "";
        public String subtitle = "";
        public Object payload;

        public Card() {}

        public Card(String id, String cover, String title) {
            this.id = id;
            this.cover = cover;
            this.title = title;
        }

        public Card(String id, String cover, String title, String badge) {
            this.id = id;
            this.cover = cover;
            this.title = title;
            this.badge = badge;
        }
    }

    public interface OnPick { void onPick(Card card); }

    private final List<Card> data = new ArrayList<>();
    private OnPick onPick;
    private Runnable nearEnd;
    private int batch = 24;
    private int shown;
    private int cols = Store.DEFAULT_GRID_COLUMNS;
    private final Store.GridPage gridPage;
    private int requestedCols;
    private final android.content.SharedPreferences.OnSharedPreferenceChangeListener gridListener =
            (prefs, key) -> {
                if (Store.gridKey(gridPage()).equals(key)) post(this::refreshColumnPreference);
            };

    private Store.GridPage gridPage() { return gridPage; }
    private void refreshColumnPreference() {
        int value = App.get().store().gridColumns(gridPage);
        if (requestedCols == value) return;
        requestedCols = value;
        if (getWidth() > 0) scheduleRebuild(getWidth());
        requestLayout();
    }
    private int cardW = Ui.CARD_W;
    private int cardH = Ui.CARD_H;
    private int columnGap;
    private int rowGap;
    private float density = 1f;
    private int lastWidth;
    private boolean autoBatch = true;
    private android.view.ViewTreeObserver.OnGlobalFocusChangeListener focusWatcher;
    private boolean pendingRebuild;
    private int pendingFocusIndex = -1;

    public CardGrid(Context c) { this(c, Store.GridPage.HOME); }

    public CardGrid(Context c, Store.GridPage page) {
        super(c);
        gridPage = page;
        requestedCols = App.get().store().gridColumns(page);
        setOrientation(VERTICAL);
        setClipChildren(false);
        setClipToPadding(false);
        density = c.getResources().getDisplayMetrics().density;
        rowGap = Ui.dp(c, 22);
        columnGap = Ui.dp(c, 16);
        focusWatcher = (oldFocus, newFocus) -> {
            if (newFocus == null || !isDescendant(newFocus)) return;
            int index = indexOfTaggedAncestor(newFocus);
            if (index < 0) return;
            if (index >= shown - cols * 3) {
                onScrollNearBottom();
            }
        };
    }

    public void onScrollNearBottom() {
        if (shown < data.size()) addBatch();
        if (shown >= data.size() - cols * 2 && nearEnd != null && autoBatch) nearEnd.run();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        App.get().store().registerGridListener(gridListener);
        refreshColumnPreference();
        if (getWidth() > 0) scheduleRebuild(getWidth());
        if (focusWatcher != null) {
            getViewTreeObserver().removeOnGlobalFocusChangeListener(focusWatcher);
            getViewTreeObserver().addOnGlobalFocusChangeListener(focusWatcher);
        }
        FocusScrollView scroller = parentScroller();
        if (scroller != null) scroller.setOnNearBottom(this::onScrollNearBottom);
    }

    @Override
    protected void onDetachedFromWindow() {
        App.get().store().unregisterGridListener(gridListener);
        if (focusWatcher != null) {
            getViewTreeObserver().removeOnGlobalFocusChangeListener(focusWatcher);
        }
        FocusScrollView scroller = parentScroller();
        if (scroller != null) scroller.setOnNearBottom(null);
        super.onDetachedFromWindow();
    }

    private FocusScrollView parentScroller() {
        android.view.ViewParent p = getParent();
        while (p != null) {
            if (p instanceof FocusScrollView) return (FocusScrollView) p;
            p = p.getParent();
        }
        return null;
    }

    private boolean isDescendant(View v) {
        View cur = v;
        while (cur != null) {
            if (cur == this) return true;
            cur = cur.getParent() instanceof View ? (View) cur.getParent() : null;
        }
        return false;
    }

    private int indexOfTaggedAncestor(View v) {
        View cur = v;
        while (cur != null && cur != this) {
            Object tag = cur.getTag();
            if (tag instanceof Integer) return (Integer) tag;
            cur = cur.getParent() instanceof View ? (View) cur.getParent() : null;
        }
        return -1;
    }

    public void setOnPick(OnPick pick) { onPick = pick; }

    public void setOnNearEnd(Runnable callback) { nearEnd = callback; }

    public void setBatchSize(int size) { batch = Math.max(4, size); }

    public void setAutoBatch(boolean value) { autoBatch = value; }

    public List<Card> items() { return data; }

    public int columnCount() { return cols; }

    public void setData(List<Card> cards) {
        data.clear();
        if (cards != null) data.addAll(cards);
        shown = 0;
        pendingFocusIndex = -1;
        removeAllViews();
        if (lastWidth > 0) addBatch();
    }

    public void append(List<Card> cards) {
        if (cards == null || cards.isEmpty()) return;
        data.addAll(cards);
        if (lastWidth > 0) addBatch();
    }

    public void clear() {
        data.clear();
        shown = 0;
        pendingFocusIndex = -1;
        removeAllViews();
    }

    public static final class Metrics {
        public final int cols, cardW, cardH, colGap, rowGap;
        Metrics(int cols, int cardW, int cardH, int colGap, int rowGap) {
            this.cols = cols;
            this.cardW = cardW;
            this.cardH = cardH;
            this.colGap = colGap;
            this.rowGap = rowGap;
        }
    }

    public static Metrics measureMetrics(Context c, int width) {
        return measureMetrics(c,width,Store.DEFAULT_GRID_COLUMNS);
    }

    public static Metrics measureMetrics(Context c, int width, int requested) {
        float density = c.getResources().getDisplayMetrics().density;
        int columns = GridLayoutPolicy.columns(width,density,requested);
        int gap = GridLayoutPolicy.gap(width,density,columns);
        int wdp = GridLayoutPolicy.cardDp(width,density,columns,gap);
        int hdp = Math.max(1,Math.round(wdp*(float)Ui.CARD_H/Ui.CARD_W));
        return new Metrics(columns,wdp,hdp,gap,Ui.dp(c,12));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w > 0 && (w != lastWidth || (shown == 0 && !data.isEmpty()))) {
            scheduleRebuild(w);
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        if (width > 0 && (width != lastWidth || (shown == 0 && !data.isEmpty()))) {
            scheduleRebuild(width);
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }

    private void scheduleRebuild(final int width) {
        if (pendingRebuild) return;
        pendingRebuild = true;
        post(() -> {
            pendingRebuild = false;
            if (!isAttachedToWindow()) return;
            int w = getWidth() > 0 ? getWidth() : width;
            if (w <= 0) return;
            Metrics m = measureMetrics(getContext(), w, requestedCols);
            boolean metricsChanged = m.cols != cols || m.cardW != cardW || m.colGap != columnGap;
            lastWidth = w;
            if (metricsChanged || (shown == 0 && !data.isEmpty())) {
                View currentFocus = hasFocus() ? findFocus() : null;
                int focusedIdx = currentFocus != null ? indexOfTaggedAncestor(currentFocus) : -1;
                int restoreFocus = focusedIdx >= 0 ? focusedIdx : pendingFocusIndex;
                cols = m.cols;
                cardW = m.cardW;
                cardH = m.cardH;
                columnGap = m.colGap;
                rowGap = m.rowGap;
                int keep = shown;
                shown = 0;
                removeAllViews();
                addBatch();
                while (shown < keep && shown < data.size()) addBatch();
                if (restoreFocus >= 0 && restoreFocus < data.size()) {
                    pendingFocusIndex = -1;
                    focusIndex(restoreFocus);
                }
            }
        });
    }

    private void addBatch() {
        if (data.isEmpty()) return;
        int step = Math.max(batch, cols * 4);
        int rem = step % cols;
        if (rem != 0) step += cols - rem;
        int end = Math.min(data.size(), shown + step);
        LinearLayout row = null;
        int col = shown % cols;
        if (shown > 0 && col != 0 && getChildCount() > 0) {
            View last = getChildAt(getChildCount() - 1);
            if (last instanceof LinearLayout) row = (LinearLayout) last;
        }
        for (int i = shown; i < end; i++) {
            if (col == 0 || row == null) {
                row = Ui.row(getContext());
                row.setBaselineAligned(false);
                row.setClipChildren(false);
                LayoutParams rp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                rp.bottomMargin = rowGap;
                addView(row, rp);
            }
            row.addView(makeCard(data.get(i), i), cardParams(col));
            col = (col + 1) % cols;
        }
        shown = end;
        if (pendingFocusIndex >= 0 && pendingFocusIndex < shown) {
            int target = pendingFocusIndex;
            pendingFocusIndex = -1;
            focusIndex(target);
        }
    }

    private LinearLayout.LayoutParams cardParams(int col) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                Ui.dp(getContext(), cardW + 4), LayoutParams.WRAP_CONTENT);
        lp.leftMargin = col == 0 ? 0 : columnGap;
        return lp;
    }

    private View makeCard(final Card item, final int index) {
        final PosterCard card = new PosterCard(getContext(), cardW, cardH);
        card.id = item.id;
        card.payload = item.payload;
        card.bind(item.cover, item.title, item.badge, item.topBadge, item.subtitle);
        card.setTag(index);
        card.setOnClickListener(v -> {
            if (!v.hasFocus()) v.requestFocus();
            if (onPick != null) onPick.onPick(item);
        });
        return card;
    }

    public void focusFirst() {
        focusIndex(0);
    }

    public void focusIndex(int index) {
        if (index < 0 || data.isEmpty()) return;
        int clamped = Math.min(index, data.size() - 1);
        if (shown == 0 || getChildCount() == 0 || cols <= 0) {
            pendingFocusIndex = clamped;
            return;
        }
        if (clamped >= shown) {
            while (shown <= clamped && shown < data.size()) addBatch();
        }
        int r = clamped / cols;
        int c = clamped % cols;
        if (r >= getChildCount()) {
            pendingFocusIndex = clamped;
            return;
        }
        View row = getChildAt(r);
        if (row instanceof LinearLayout && c < ((LinearLayout) row).getChildCount()) {
            pendingFocusIndex = -1;
            ((LinearLayout) row).getChildAt(c).requestFocus();
        }
    }

    public boolean isTopRowFocus(View focus) {
        int idx = indexOfTaggedAncestor(focus);
        return idx >= 0 && idx < cols;
    }

    public boolean isLeftEdgeFocus(View focus) {
        int idx = indexOfTaggedAncestor(focus);
        return idx >= 0 && cols > 0 && (idx % cols) == 0;
    }


}
