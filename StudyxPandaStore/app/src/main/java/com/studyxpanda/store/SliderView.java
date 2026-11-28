package com.studyxpanda.store;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

// Swipe slider: admin ke apne slides (banner + link) + featured apps. Auto-scroll + dots.
public class SliderView extends LinearLayout {

    public static class Item {
        public Store.AppItem app;
        public Store.Slide slide;
    }

    public interface Listener {
        void onOpen(Item it);
    }

    private class Snap extends HorizontalScrollView {
        int startIdx = 0;

        Snap(Context c) {
            super(c);
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                startIdx = index();
                stopAuto();
            }
            return super.dispatchTouchEvent(e);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            boolean r = super.onTouchEvent(e);
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                int dx = getScrollX() - startIdx * step;
                int t = startIdx;
                if (dx > step * 0.2f) t++;
                else if (dx < -step * 0.2f) t--;
                goTo(t);
                startAuto();
                return true;
            }
            return r;
        }

        @Override
        protected void onScrollChanged(int l, int t, int ol, int ot) {
            super.onScrollChanged(l, t, ol, ot);
            updateDots();
        }
    }

    private final Snap snap;
    private final LinearLayout row;
    private final LinearLayout dotsBox;
    private final Handler handler = new Handler();
    private final int cardW, gap, step;
    private final List<View> dots = new ArrayList<View>();
    private int count = 0;
    private int lastActive = -1;

    private final Runnable auto = new Runnable() {
        public void run() {
            if (count > 1) goTo((index() + 1) % count);
            handler.postDelayed(this, 3500);
        }
    };

    public SliderView(Context c) {
        super(c);
        setOrientation(VERTICAL);
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        gap = UI.dp(c, 12);
        cardW = dm.widthPixels - UI.dp(c, 32);
        step = cardW + gap;

        snap = new Snap(c);
        snap.setHorizontalScrollBarEnabled(false);
        snap.setOverScrollMode(OVER_SCROLL_NEVER);
        row = new LinearLayout(c);
        row.setOrientation(HORIZONTAL);
        row.setPadding(UI.dp(c, 16), 0, UI.dp(c, 16), 0);
        snap.addView(row);
        addView(snap, UI.lp(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        dotsBox = new LinearLayout(c);
        dotsBox.setOrientation(HORIZONTAL);
        dotsBox.setGravity(Gravity.CENTER);
        addView(dotsBox, UI.lp(c, LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, 0, 14, 0, 0));
    }

    private int index() {
        return Math.max(0, Math.min(count - 1, Math.round(snap.getScrollX() / (float) step)));
    }

    private void goTo(int t) {
        t = Math.max(0, Math.min(count - 1, t));
        snap.smoothScrollTo(t * step, 0);
    }

    private void updateDots() {
        int a = index();
        if (a == lastActive) return;
        lastActive = a;
        Context c = getContext();
        int shown = dots.size();
        int activeDot = (count <= shown || count < 2) ? a : Math.round(a * (shown - 1f) / (count - 1f));
        for (int i = 0; i < dots.size(); i++) {
            View d = dots.get(i);
            boolean on = i == activeDot;
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(UI.dp(c, on ? 26 : 8), UI.dp(c, 8));
            p.setMargins(UI.dp(c, 4), 0, UI.dp(c, 4), 0);
            d.setLayoutParams(p);
            d.setBackground(UI.box(c, on ? UI.ACCENT : UI.DOT, 0, 4));
        }
    }

    public void setItems(List<Item> items, final Listener l) {
        Context c = getContext();
        row.removeAllViews();
        dotsBox.removeAllViews();
        dots.clear();
        count = items.size();
        lastActive = -1;
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(cardW, UI.dp(c, 196));
            if (i < items.size() - 1) lp.rightMargin = gap;
            row.addView(it.app != null ? appCard(c, it, l) : slideCard(c, it, l), lp);

            if (dots.size() < 7) { // at most 7 dots, the active one moves along
                View d = new View(c);
                dots.add(d);
                dotsBox.addView(d);
            }
        }
        updateDots();
        snap.scrollTo(0, 0);
    }

    private View slideCard(Context c, final Item it, final Listener l) {
        Store.Slide s = it.slide;
        FrameLayout f = new FrameLayout(c);
        f.setBackground(UI.box(c, UI.mix(UI.ACCENT, UI.CARD, 30), UI.STROKE, 30));
        UI.clip(f, UI.dp(c, 30));
        ImageView iv = new ImageView(c);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        f.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (s.image.length() > 0) Img.load(s.image, iv);
        if (s.title.length() > 0) {
            TextView t = UI.text(c, s.title, 20, 0xFFFFFFFF, true);
            t.setMaxLines(2);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setPadding(UI.dp(c, 18), UI.dp(c, 40), UI.dp(c, 18), UI.dp(c, 16));
            t.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x00000000, 0xCC000000}));
            f.addView(t, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
        }
        f.setClickable(true);
        f.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                l.onOpen(it);
            }
        });
        return f;
    }

    private View appCard(Context c, final Item it, final Listener l) {
        Store.AppItem a = it.app;
        int col = UI.color(a.color, UI.ACCENT);
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(UI.dp(c, 18), UI.dp(c, 14), UI.dp(c, 18), UI.dp(c, 14));
        card.setBackground(UI.featuredBg(c, col));
        card.setClickable(true);
        card.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                l.onOpen(it);
            }
        });

        IconTile t = new IconTile(c, 104, 26);
        card.addView(t, new LinearLayout.LayoutParams(t.px, t.px));
        t.set(a.name, a.icon);

        LinearLayout colm = new LinearLayout(c);
        colm.setOrientation(VERTICAL);
        colm.setGravity(Gravity.CENTER_VERTICAL);

        TextView f = UI.text(c, "FEATURED", 13, col, true);
        f.setLetterSpacing(0.15f);
        colm.addView(f);

        TextView n = UI.text(c, a.name, 21, UI.WHITE, true);
        n.setMaxLines(2);
        n.setEllipsize(TextUtils.TruncateAt.END);
        colm.addView(n, UI.lp(c, LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, 0, 4, 0, 0));

        TextView st2 = UI.text(c, UI.subLine(a.version, a.size), 14, UI.SUB, false);
        st2.setSingleLine(true);
        st2.setEllipsize(TextUtils.TruncateAt.END);
        colm.addView(st2, UI.lp(c, LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, 0, 2, 0, 10));

        LinearLayout pill = UI.openBtn(c, "OPEN NOW", col, 14, 16, 11);
        colm.addView(pill, new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        pill.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                l.onOpen(it);
            }
        });

        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        cp.leftMargin = UI.dp(c, 16);
        card.addView(colm, cp);
        return card;
    }

    public void startAuto() {
        handler.removeCallbacks(auto);
        if (count > 1) handler.postDelayed(auto, 3500);
    }

    public void stopAuto() {
        handler.removeCallbacks(auto);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startAuto();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        stopAuto();
    }
}
