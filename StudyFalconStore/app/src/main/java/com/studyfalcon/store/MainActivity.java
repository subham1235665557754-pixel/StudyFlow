package com.studyfalcon.store;

import android.app.Activity;
import android.app.Dialog;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.ConnectivityManager;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    LinearLayout bannerBox, appsBox, socialRow;
    TextView titleTv, taglineTv, countTv, emptyTv;
    ImageView logo;
    Glyph bell;
    LinearLayout timerRow;
    TextView timerTv;
    Glyph timerIc;
    final android.os.Handler tick = new android.os.Handler();

    final Runnable tickRun = new Runnable() {
        public void run() {
            updateTimer();
        }
    };

    // Key ka bacha hua time (har second)
    void updateTimer() {
        if (timerRow == null) return;
        if (!Gate.cfg.enabled) {
            timerRow.setVisibility(View.GONE);
            return;
        }
        long ms = Gate.remainingMs(this);
        if (ms <= 0) {
            startActivity(new Intent(this, KeyGateActivity.class));
            finish();
            return;
        }
        long sec = ms / 1000;
        timerRow.setVisibility(View.VISIBLE);
        boolean low = ms < 3600000L;
        int g1 = low ? 0xFFFF6B6B : UI.ACCENT;
        int g2 = low ? 0xFFFF2D55 : 0xFFFF6FB5;
        timerRow.setBackground(UI.gradient(this, g1, g2, 16));
        String hms = String.format(java.util.Locale.US, "%02d:%02d:%02d", (sec % 86400) / 3600, (sec % 3600) / 60, sec % 60);
        timerTv.setText((sec >= 86400 ? (sec / 86400) + "d " : "") + hms);
        tick.postDelayed(tickRun, 1000);
    }
    SliderView slider;
    SideBar side;
    ScrollView mainScroll;
    View appsHeadView;
    TextView studyTitleTv, studySubTv;
    android.widget.ProgressBar refreshBar;
    TextView chipAll, chipFav;
    boolean onlyFav = false, animateRows = true, loading = true;
    EditText searchEt;
    int taps = 0;
    long lastTap = 0;
    ConnectivityManager.NetworkCallback netCb;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        UI.theme(this);
        Img.init(this);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        Notifier.ensureChannel(this);
        NotifyJob.schedule(this);
        buildUI();
        Store.loadCache(this);
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!Gate.valid(this)) {
            startActivity(new Intent(this, KeyGateActivity.class));
            finish();
            return;
        }
        if (checkStatus()) return;
        tick.removeCallbacks(tickRun);
        updateTimer();
        if (!NetWatch.online(this)) {
            NoInternetActivity.show(this);
            return;
        }
        renderBanner();
        refresh(false);
        netCb = NetWatch.watch(this, new Runnable() {
            public void run() {
                NoInternetActivity.show(MainActivity.this);
            }
        }, null);
    }

    @Override
    protected void onPause() {
        super.onPause();
        tick.removeCallbacks(tickRun);
        cancelSkeletons();
        NetWatch.unwatch(this, netCb);
        netCb = null;
    }

    // Maintenance mode / force update (switched on in the Admin app)
    boolean checkStatus() {
        if (Store.status(this) == 0) return false;
        StatusActivity.show(this);
        finish();
        return true;
    }

    // ---------- UI build ----------

    FrameLayout circle(Glyph g, View.OnClickListener l) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(UI.box(this, UI.CARD, UI.STROKE, 24));
        f.addView(g, new FrameLayout.LayoutParams(UI.dp(this, 26), UI.dp(this, 26), Gravity.CENTER));
        f.setOnClickListener(l);
        UI.press(f);
        return f;
    }

    // Entry card for the Study Hub (AI doubt, focus timer, tasks, notes, flashcards, resources)
    View studyCard() {
        LinearLayout c = new LinearLayout(this);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setPadding(UI.dp(this, 16), UI.dp(this, 16), UI.dp(this, 16), UI.dp(this, 16));
        c.setBackground(UI.gradient(this, 0xFF7C4DFF, 0xFFFF6FB5, 22));
        FrameLayout ic = new FrameLayout(this);
        ic.setBackground(UI.box(this, 0x33FFFFFF, 0, 16));
        Glyph g = new Glyph(this, Glyph.INFO);
        g.setTint(0xFFFFFFFF);
        ic.addView(g, new FrameLayout.LayoutParams(UI.dp(this, 28), UI.dp(this, 28), Gravity.CENTER));
        c.addView(ic, new LinearLayout.LayoutParams(UI.dp(this, 50), UI.dp(this, 50)));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        studyTitleTv = UI.text(this, Store.hub.title, 19, 0xFFFFFFFF, true);
        col.addView(studyTitleTv);
        TextView sub = UI.text(this, Store.hub.sub, 12, 0xFFF3EEFF, false);
        studySubTv = sub;
        sub.setSingleLine(true);
        sub.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(sub, UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 2, 0, 0));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cp.leftMargin = UI.dp(this, 14);
        cp.rightMargin = UI.dp(this, 8);
        c.addView(col, cp);
        Glyph ar = new Glyph(this, Glyph.SEND);
        ar.setTint(0xFFFFFFFF);
        c.addView(ar, new LinearLayout.LayoutParams(UI.dp(this, 22), UI.dp(this, 22)));
        c.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, StudyHubActivity.class));
            }
        });
        UI.press(c);
        return c;
    }

    void buildUI() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0);

        // header
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(UI.dp(this, 12), UI.dp(this, 10), UI.dp(this, 12), UI.dp(this, 10));

        // side menu button
        FrameLayout menuBtn = new FrameLayout(this);
        menuBtn.setBackground(UI.box(this, UI.CARD, UI.STROKE, 20));
        menuBtn.addView(new SideBar.MenuIcon(this), new FrameLayout.LayoutParams(UI.dp(this, 18), UI.dp(this, 18), Gravity.CENTER));
        menuBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (side != null) side.toggle();
            }
        });
        UI.press(menuBtn);
        header.addView(menuBtn, UI.lp(this, UI.dp(this, 38), UI.dp(this, 38), 0, 0, 8, 0));

        logo = new ImageView(this);
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        logo.setImageResource(R.mipmap.ic_launcher);
        UI.clip(logo, UI.dp(this, 20));
        logo.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showDeveloper();
            }
        });
        header.addView(logo, UI.lp(UI.dp(this, 38), UI.dp(this, 38)));

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titleTv = UI.text(this, Config.DEFAULT_STORE_NAME, 20, UI.WHITE, true);
        titleTv.setSingleLine(true);
        titleTv.setLetterSpacing(0.01f);
        titleTv.setEllipsize(TextUtils.TruncateAt.END);
        titleTv.setIncludeFontPadding(false);
        if (Build.VERSION.SDK_INT >= 26) {
            titleTv.setAutoSizeTextTypeUniformWithConfiguration(11, 20, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        }
        taglineTv = UI.text(this, "", 13, UI.SUB, false);
        taglineTv.setSingleLine(true);
        taglineTv.setEllipsize(TextUtils.TruncateAt.END);
        titles.addView(titleTv);
        titles.addView(taglineTv);
        timerRow = new LinearLayout(this);
        timerRow.setGravity(Gravity.CENTER_VERTICAL);
        timerRow.setVisibility(View.GONE);
        timerIc = new Glyph(this, Glyph.CLOCK);
        timerIc.setTint(UI.ACCENT);
        timerRow.addView(timerIc, new LinearLayout.LayoutParams(UI.dp(this, 16), UI.dp(this, 16)));
        timerTv = UI.text(this, "", 12, UI.ACCENT, true);
        timerRow.addView(timerTv, UI.lp(this, -2, -2, 4, 0, 0, 0));
        timerRow.setPadding(UI.dp(this, 10), UI.dp(this, 6), UI.dp(this, 12), UI.dp(this, 6));
        timerRow.setBackground(UI.gradient(this, UI.ACCENT, 0xFFFF6FB5, 16));
        timerTv.setTypeface(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD);
        timerTv.setLetterSpacing(0.05f);
        timerTv.setTextColor(0xFFFFFFFF);
        timerIc.setTint(0xFFFFFFFF);
        // Naam par 5 baar tap = Admin Panel
        titleTv.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                long now = System.currentTimeMillis();
                if (now - lastTap > 1200) taps = 0;
                lastTap = now;
                taps++;
                if (taps >= 5) {
                    taps = 0;
                    // Opens the separate Admin app if it is installed
                    Intent ai = getPackageManager().getLaunchIntentForPackage("com.studyfalcon.admin");
                    if (ai != null) startActivity(ai);
                }
            }
        });
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tp.leftMargin = UI.dp(this, 8);
        tp.rightMargin = UI.dp(this, 6);
        header.addView(titles, tp);

        header.addView(circle(new Glyph(this, Glyph.REFRESH), new View.OnClickListener() {
            public void onClick(View v) {
                refresh(true);
            }
        }), UI.lp(this, UI.dp(this, 38), UI.dp(this, 38), 0, 0, 6, 0));

        bell = new Glyph(this, Glyph.BELL);
        header.addView(circle(bell, new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, AnnouncementsActivity.class));
            }
        }), new LinearLayout.LayoutParams(UI.dp(this, 38), UI.dp(this, 38)));

        // content
        ScrollView sv = new ScrollView(this);
        mainScroll = sv;
        sv.setVerticalScrollBarEnabled(false);
        // pull down at the top of the list to refresh
        sv.setOnTouchListener(new View.OnTouchListener() {
            float startY = -1;

            public boolean onTouch(View v, android.view.MotionEvent e) {
                switch (e.getActionMasked()) {
                    case android.view.MotionEvent.ACTION_DOWN:
                        startY = v.getScrollY() == 0 ? e.getRawY() : -1;
                        break;
                    case android.view.MotionEvent.ACTION_MOVE:
                        if (startY < 0 && v.getScrollY() == 0) startY = e.getRawY();
                        break;
                    case android.view.MotionEvent.ACTION_UP:
                        if (startY >= 0 && v.getScrollY() == 0 && e.getRawY() - startY > UI.dp(MainActivity.this, 110)) refresh(true);
                        startY = -1;
                        break;
                    case android.view.MotionEvent.ACTION_CANCEL:
                        startY = -1;
                        break;
                }
                return false;
            }
        });
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, 0);

        bannerBox = new LinearLayout(this);
        bannerBox.setOrientation(LinearLayout.VERTICAL);
        content.addView(bannerBox, UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 16, 4, 16, 0));

        slider = new SliderView(this);
        content.addView(slider, UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 12, 0, 0));

        content.addView(studyCard(), UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 16, 18, 16, 0));

        content.addView(UI.text(this, "Follow on our social handles", 20, UI.WHITE, true),
                UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 16, 26, 16, 12));
        socialRow = new LinearLayout(this);
        content.addView(socialRow, UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0, 16, 0));

        // Apps header: title + theme toggle + count
        LinearLayout appsHead = new LinearLayout(this);
        appsHead.setGravity(Gravity.CENTER_VERTICAL);
        appsHead.addView(UI.text(this, "Apps", 28, UI.WHITE, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        appsHead.addView(circle(new Glyph(this, Glyph.THEME), new View.OnClickListener() {
            public void onClick(View v) {
                Toaster.show(MainActivity.this, "Theme: " + UI.cycleMode(MainActivity.this), Toaster.INFO);
                recreate();
            }
        }), UI.lp(this, UI.dp(this, 44), UI.dp(this, 44), 0, 0, 10, 0));
        countTv = UI.text(this, "0", 18, UI.ACCENT, true);
        countTv.setGravity(Gravity.CENTER);
        countTv.setBackground(UI.box(this, UI.CARD, UI.STROKE, 14));
        countTv.setPadding(UI.dp(this, 16), UI.dp(this, 8), UI.dp(this, 16), UI.dp(this, 8));
        appsHead.addView(countTv);
        appsHeadView = appsHead;
        content.addView(appsHead, UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 16, 28, 16, 12));

        // search bar
        LinearLayout sb = new LinearLayout(this);
        sb.setGravity(Gravity.CENTER_VERTICAL);
        sb.setBackground(UI.box(this, UI.CARD, UI.STROKE, 18));
        sb.setPadding(UI.dp(this, 14), UI.dp(this, 2), UI.dp(this, 14), UI.dp(this, 2));
        sb.addView(new Glyph(this, Glyph.SEARCH), new LinearLayout.LayoutParams(UI.dp(this, 26), UI.dp(this, 26)));
        searchEt = new EditText(this);
        searchEt.setHint("Search apps...");
        searchEt.setHintTextColor(UI.SUB);
        searchEt.setTextColor(UI.WHITE);
        searchEt.setTextSize(UI.sp(16));
        searchEt.setSingleLine(true);
        searchEt.setBackground(null);
        searchEt.setPadding(UI.dp(this, 10), UI.dp(this, 12), UI.dp(this, 4), UI.dp(this, 12));
        searchEt.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            public void afterTextChanged(Editable e) {
                renderApps();
            }
        });
        sb.addView(searchEt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        content.addView(sb, UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0, 16, 12));

        LinearLayout chips = new LinearLayout(this);
        chipAll = makeChip("All", false);
        chipFav = makeChip("Favourite", true);
        chips.addView(chipAll, UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0));
        chips.addView(chipFav);
        chips.setGravity(Gravity.CENTER_VERTICAL);
        chips.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        chips.addView(timerRow, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addView(chips, UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0, 16, 14));
        styleChips();

        appsBox = new LinearLayout(this);
        appsBox.setOrientation(LinearLayout.VERTICAL);
        content.addView(appsBox, UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0, 16, 0));

        emptyTv = UI.text(this, "", 15, UI.SUB, false);
        emptyTv.setGravity(Gravity.CENTER);
        emptyTv.setVisibility(View.GONE); // no blank gap when there is nothing to say
        content.addView(emptyTv, UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 24, 6, 24, 0));

        // footer: closes the list neatly (replaces the random blank space at the end)
        LinearLayout foot = new LinearLayout(this);
        foot.setOrientation(LinearLayout.VERTICAL);
        foot.setGravity(Gravity.CENTER_HORIZONTAL);
        View fl = new View(this);
        fl.setBackground(UI.box(this, UI.STROKE, 0, 2));
        foot.addView(fl, UI.lp(this, 36, 3, 0, 0, 0, 0));
        TextView ft = UI.text(this, "Made with \u2665 by STUDY FALCON", 12, UI.SUB, false);
        ft.setLetterSpacing(0.04f);
        foot.addView(ft, UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 12, 0, 0));
        content.addView(foot, UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 16, 26, 16, 22));

        sv.addView(content);
        refreshBar = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        refreshBar.setIndeterminate(true);
        refreshBar.getIndeterminateDrawable().setColorFilter(UI.ACCENT, android.graphics.PorterDuff.Mode.SRC_IN);
        refreshBar.setVisibility(View.INVISIBLE);
        root.addView(header);
        root.addView(refreshBar, UI.lp(ViewGroup.LayoutParams.MATCH_PARENT, UI.dp(this, 3)));
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        FrameLayout glassRoot = new FrameLayout(this);
        glassRoot.addView(new GlassBg(this), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        glassRoot.addView(root, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        side = new SideBar(this);
        glassRoot.addView(side.view(), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(glassRoot);
    }

    // ---------- data ----------

    void refresh(final boolean toast) {
        if (!Net.configured()) {
            if (toast) Toaster.show(this, "App is not configured yet", Toaster.ERR);
            return;
        }
        refreshBar.setVisibility(View.VISIBLE);
        Net.asyncNodes(new String[]{"config", "apps", "slides", "announcements", "menu", "studyhub", "hubtiles"}, new Net.Callback() {
            public void done(String r, String e) {
                refreshBar.setVisibility(View.INVISIBLE);
                loading = false;
                if (e != null) {
                    renderApps();
                    if (toast) Toaster.show(MainActivity.this, "Network error. Try again", Toaster.ERR);
                    return;
                }
                Store.save(MainActivity.this, r);
                Store.parse(r);
                if (checkStatus()) return;
                render();
                Notifier.process(MainActivity.this, Store.notices);
                if (toast) Toaster.show(MainActivity.this, "Updated", Toaster.OK);
            }
        });
    }

    void render() {
        Store.Cfg c = Store.cfg;
        titleTv.setText(c.storeName);
        taglineTv.setText(c.tagline);
        if (studyTitleTv != null) {
            studyTitleTv.setText(Store.hub.title);
            studySubTv.setText(Store.hub.sub);
        }
        Img.loadOrFallback(c.logo, logo, R.mipmap.ic_launcher);
        Img.prefetch(c.splashLogo);

        // slider: admin ke slides + featured apps
        List<SliderView.Item> items = new ArrayList<SliderView.Item>();
        for (Store.Slide s : Store.slides) {
            SliderView.Item it = new SliderView.Item();
            it.slide = s;
            items.add(it);
        }
        int feat = 0;
        for (Store.AppItem a : Store.apps) {
            if (a.featured) {
                SliderView.Item it = new SliderView.Item();
                it.app = a;
                items.add(it);
                feat++;
            }
        }
        if (items.isEmpty()) {
            for (int i = 0; i < Store.apps.size() && i < 5; i++) {
                SliderView.Item it = new SliderView.Item();
                it.app = Store.apps.get(i);
                items.add(it);
            }
        }
        slider.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
        slider.setItems(items, new SliderView.Listener() {
            public void onOpen(SliderView.Item it) {
                if (it.app != null) openApp(it.app);
                else openSlide(it.slide);
            }
        });

        // social
        socialRow.removeAllViews();
        addSocial(Glyph.SHARE, 0xFF4B4FA8, new View.OnClickListener() {
            public void onClick(View v) {
                shareApp();
            }
        });
        addSocial(Glyph.TELEGRAM, 0xFF1B5E85, new View.OnClickListener() {
            public void onClick(View v) {
                openLink(Store.cfg.telegram);
            }
        });
        addSocial(Glyph.YOUTUBE, 0xFF7A1F25, new View.OnClickListener() {
            public void onClick(View v) {
                openLink(Store.cfg.youtube);
            }
        });
        addSocial(Glyph.WHATSAPP, 0xFF1B6B3E, new View.OnClickListener() {
            public void onClick(View v) {
                openLink(Store.cfg.whatsapp);
            }
        });
        addSocial(Glyph.INSTAGRAM, 0xFF8A2A55, new View.OnClickListener() {
            public void onClick(View v) {
                openLink(Store.cfg.instagram);
            }
        });

        renderApps();
        bell.setDot(Store.hasUnread(this));
        renderBanner();
    }

    TextView makeChip(String label, final boolean featuredFilter) {
        TextView c = UI.text(this, label, 14, UI.WHITE, true);
        c.setGravity(Gravity.CENTER);
        c.setPadding(UI.dp(this, 18), UI.dp(this, 9), UI.dp(this, 18), UI.dp(this, 9));
        c.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                onlyFav = featuredFilter;
                animateRows = true;
                styleChips();
                renderApps();
            }
        });
        UI.press(c);
        return c;
    }

    void styleChips() {
        int fc = Fav.count(this);
        chipFav.setText(fc > 0 ? "Favourite  " + fc : "Favourite");
        chipAll.setBackground(UI.box(this, !onlyFav ? UI.ACCENT : UI.CARD, !onlyFav ? 0 : UI.STROKE, 18));
        chipAll.setTextColor(!onlyFav ? UI.onColor(UI.ACCENT) : UI.WHITE);
        chipFav.setBackground(UI.box(this, onlyFav ? UI.ACCENT : UI.CARD, onlyFav ? 0 : UI.STROKE, 18));
        chipFav.setTextColor(onlyFav ? UI.onColor(UI.ACCENT) : UI.WHITE);
    }

    // Placeholder card shown while the first load is running
    View skeleton() {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(UI.dp(this, 16), UI.dp(this, 16), UI.dp(this, 16), UI.dp(this, 16));
        r.setBackground(UI.box(this, UI.CARD, UI.STROKE, 24));
        View ic = new View(this);
        ic.setBackground(UI.box(this, UI.TILE, 0, 16));
        r.addView(ic, new LinearLayout.LayoutParams(UI.dp(this, 64), UI.dp(this, 64)));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        View l1 = new View(this);
        l1.setBackground(UI.box(this, UI.TILE, 0, 8));
        View l2 = new View(this);
        l2.setBackground(UI.box(this, UI.TILE, 0, 8));
        col.addView(l1, UI.lp(this, UI.dp(this, 150), UI.dp(this, 16), 0, 0, 0, 0));
        col.addView(l2, UI.lp(this, UI.dp(this, 90), UI.dp(this, 12), 0, 10, 0, 0));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cp.leftMargin = UI.dp(this, 14);
        r.addView(col, cp);
        android.animation.ObjectAnimator a = android.animation.ObjectAnimator.ofFloat(r, "alpha", 0.45f, 1f);
        a.setDuration(800);
        a.setRepeatCount(android.animation.ObjectAnimator.INFINITE);
        a.setRepeatMode(android.animation.ObjectAnimator.REVERSE);
        a.start();
        r.setTag(a);
        return r;
    }

    void cancelSkeletons() {
        if (appsBox == null) return;
        for (int i = 0; i < appsBox.getChildCount(); i++) {
            Object tg = appsBox.getChildAt(i).getTag();
            if (tg instanceof android.animation.ObjectAnimator) ((android.animation.ObjectAnimator) tg).cancel();
        }
    }

    void renderApps() {
        String q = searchEt.getText().toString().trim().toLowerCase();
        cancelSkeletons();
        appsBox.removeAllViews();
        int n = 0;
        for (Store.AppItem a : Store.apps) {
            if (q.length() > 0 && !a.name.toLowerCase().contains(q)) continue;
            if (onlyFav && !Fav.is(this, a.id)) continue;
            View rv = appRow(a);
            if (animateRows) {
                rv.setAlpha(0f);
                rv.setTranslationY(UI.dp(this, 22));
                rv.animate().alpha(1f).translationY(0f).setStartDelay(Math.min(n, 8) * 45L).setDuration(320).start();
            }
            appsBox.addView(rv, UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 14));
            n++;
        }
        if (n > 0) animateRows = false;
        if (n == 0 && Store.apps.isEmpty() && loading) {
            for (int k = 0; k < 4; k++) {
                appsBox.addView(skeleton(), UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 14));
            }
        }
        // the gap goes only BETWEEN cards: last card has no bottom margin (this was the extra empty space)
        if (appsBox.getChildCount() > 0) {
            View last = appsBox.getChildAt(appsBox.getChildCount() - 1);
            ViewGroup.LayoutParams lpl = last.getLayoutParams();
            if (lpl instanceof LinearLayout.LayoutParams) ((LinearLayout.LayoutParams) lpl).bottomMargin = 0;
        }
        countTv.setText(String.valueOf(n));
        emptyTv.setVisibility(View.VISIBLE);
        if (n > 0 || (Store.apps.isEmpty() && loading)) {
            emptyTv.setText("");
            emptyTv.setVisibility(View.GONE);
        } else if (Store.apps.isEmpty()) {
            emptyTv.setText("No apps available yet.");
        } else if (onlyFav && q.length() == 0) {
            emptyTv.setText("No favourites yet.\nTap the heart on an app to add it.");
        } else {
            emptyTv.setText("No apps found");
        }
    }

    void addSocial(int type, int stroke, View.OnClickListener l) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(UI.box(this, UI.CARD, stroke, 18));
        f.addView(new Glyph(this, type), new FrameLayout.LayoutParams(UI.dp(this, 34), UI.dp(this, 34), Gravity.CENTER));
        f.setOnClickListener(l);
        UI.press(f);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, UI.dp(this, 58), 1f);
        sp.leftMargin = socialRow.getChildCount() > 0 ? UI.dp(this, 10) : 0;
        socialRow.addView(f, sp);
    }

    // Small rounded tag (version, size, ...) tinted with the app colour
    TextView chip(String label, int col0, int textCol) {
        TextView t = UI.text(this, label, 10.5f, textCol, true);
        t.setSingleLine(true);
        t.setBackground(UI.box(this, UI.mix(col0, UI.CARD, 16), 0, 8));
        t.setPadding(UI.dp(this, 7), UI.dp(this, 2), UI.dp(this, 7), UI.dp(this, 2));
        return t;
    }

    View appRow(final Store.AppItem a) {
        final int wrap = ViewGroup.LayoutParams.WRAP_CONTENT;
        final int col0 = UI.color(a.color, UI.ACCENT);

        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(UI.dp(this, 12), UI.dp(this, 12), UI.dp(this, 12), UI.dp(this, 12));
        card.setBackground(UI.tinted(this, col0, 20));

        // icon with a ring in the app colour
        IconTile t = new IconTile(this, 60, 16);
        FrameLayout ring = new FrameLayout(this);
        ring.setPadding(UI.dp(this, 2), UI.dp(this, 2), UI.dp(this, 2), UI.dp(this, 2));
        ring.setBackground(UI.box(this, UI.mix(col0, UI.CARD, 22), UI.mix(col0, UI.STROKE, 55), 18));
        ring.addView(t, new FrameLayout.LayoutParams(t.px, t.px));
        card.addView(ring, new LinearLayout.LayoutParams(t.px + UI.dp(this, 4), t.px + UI.dp(this, 4)));
        t.set(a.name, a.icon);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);

        // name + heart
        LinearLayout nameRow = new LinearLayout(this);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView n = UI.text(this, a.name, 15.5f, UI.WHITE, true);
        n.setMaxLines(2);
        n.setEllipsize(TextUtils.TruncateAt.END);
        nameRow.addView(n, new LinearLayout.LayoutParams(0, wrap, 1f));
        final Glyph hg = new Glyph(this, Glyph.HEART);
        hg.setTint(UI.SUB);
        hg.setFilled(Fav.is(this, a.id));
        FrameLayout hb = new FrameLayout(this);
        hb.addView(hg, new FrameLayout.LayoutParams(UI.dp(this, 20), UI.dp(this, 20), Gravity.CENTER));
        hb.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                boolean now = Fav.toggle(MainActivity.this, a.id);
                hg.setFilled(now);
                styleChips();
                if (onlyFav) renderApps();
                Toaster.show(MainActivity.this, now ? "Added to favourites" : "Removed from favourites", Toaster.INFO);
            }
        });
        UI.press(hb);
        nameRow.addView(hb, UI.lp(this, UI.dp(this, 30), UI.dp(this, 30), 4, 0, 0, 0));
        col.addView(nameRow);

        // chips: version, size, FEATURED or server count
        LinearLayout chips = new LinearLayout(this);
        chips.setGravity(Gravity.CENTER_VERTICAL);
        int tc = UI.mix(col0, UI.WHITE, 45);
        String ver = a.version == null ? "" : a.version.trim();
        if (ver.length() > 0 && Character.isDigit(ver.charAt(0))) ver = "v" + ver;
        String size = a.size == null ? "" : a.size.trim();
        if (ver.length() > 0) chips.addView(chip(ver, col0, tc));
        if (size.length() > 0) chips.addView(chip(size, col0, tc), UI.lp(this, wrap, wrap, ver.length() > 0 ? 6 : 0, 0, 0, 0));
        if (a.featured) {
            TextView f = UI.text(this, "\u2605 HOT", 10.5f, 0xFFFFC107, true);
            f.setSingleLine(true);
            f.setBackground(UI.box(this, UI.mix(0xFFFFC107, UI.CARD, 16), 0, 8));
            f.setPadding(UI.dp(this, 7), UI.dp(this, 2), UI.dp(this, 7), UI.dp(this, 2));
            chips.addView(f, UI.lp(this, wrap, wrap, 6, 0, 0, 0));
        } else if (a.srvUrls.size() > 1) {
            chips.addView(chip(a.srvUrls.size() + " servers", col0, tc), UI.lp(this, wrap, wrap, 6, 0, 0, 0));
        }
        if (chips.getChildCount() > 0) col.addView(chips, UI.lp(this, wrap, wrap, 0, 5, 0, 0));

        // (the description is no longer shown on the card: it only appears inside the app detail sheet)
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, wrap, 1f);
        cp.leftMargin = UI.dp(this, 12);
        cp.rightMargin = UI.dp(this, 8);
        card.addView(col, cp);

        // OPEN: gradient pill with arrow
        LinearLayout open = UI.openBtn(this, "OPEN", col0, 12, 14, 10);
        open.setBackground(UI.gradient(this, col0, UI.mix(col0, 0xFF000000, 72), 16));
        open.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                openApp(a);
            }
        });
        UI.press(open);
        card.addView(open);

        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showDetail(a);
            }
        });
        UI.press(card);
        return card;
    }

    // ---------- side menu helpers ----------

    @Override
    public void onBackPressed() {
        if (side != null && side.isOpen()) {
            side.close();
            return;
        }
        super.onBackPressed();
    }

    void filterApps(boolean fav) {
        onlyFav = fav;
        animateRows = true;
        styleChips();
        renderApps();
    }

    void scrollTop() {
        if (mainScroll != null) mainScroll.smoothScrollTo(0, 0);
    }

    void scrollToApps() {
        if (mainScroll != null && appsHeadView != null) mainScroll.smoothScrollTo(0, Math.max(0, appsHeadView.getTop() - UI.dp(this, 8)));
    }

    void shareApp() {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, Store.cfg.shareText);
        startActivity(Intent.createChooser(i, "Share"));
    }

    // ---------- actions ----------

    void openApp(Store.AppItem a) {
        if (a.srvUrls.isEmpty()) {
            Toaster.show(this, "This app is not available right now", Toaster.INFO);
            return;
        }
        if (a.srvUrls.size() == 1) launchApp(a, 0);
        else pickServer(a);
    }

    void launchApp(Store.AppItem a, int idx) {
        Intent i = new Intent(this, WebAppActivity.class);
        i.putExtra("url", a.srvUrls.get(idx).trim());
        i.putExtra("title", a.name);
        i.putExtra("icon", a.icon);
        i.putExtra("serverNames", a.srvNames.toArray(new String[0]));
        i.putExtra("serverUrls", a.srvUrls.toArray(new String[0]));
        i.putExtra("serverIndex", idx);
        i.putExtra("hideHeader", a.hideHeader);
        i.putExtra("hideCss", a.hideCss);
        i.putExtra("showTitle", a.showTitle);
        startActivity(i);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    // Bottom sheet: several servers for one app
    void pickServer(final Store.AppItem a) {
        final int wrap = ViewGroup.LayoutParams.WRAP_CONTENT;
        final int match = ViewGroup.LayoutParams.MATCH_PARENT;
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        int col0 = UI.color(a.color, UI.ACCENT);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(UI.topSheet(this, UI.SHEET, 28));
        box.setPadding(UI.dp(this, 18), UI.dp(this, 14), UI.dp(this, 18), UI.dp(this, 22));

        View bar = new View(this);
        bar.setBackground(UI.box(this, UI.HANDLE, 0, 3));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(UI.dp(this, 40), UI.dp(this, 4));
        bp.gravity = Gravity.CENTER_HORIZONTAL;
        box.addView(bar, bp);
        box.addView(UI.text(this, "Choose a server", 18, UI.WHITE, true), UI.lp(this, wrap, wrap, 2, 16, 0, 2));
        box.addView(UI.text(this, "If one server is slow or not working, try another one.", 12, UI.SUB, false), UI.lp(this, wrap, wrap, 2, 0, 0, 12));

        for (int k = 0; k < a.srvUrls.size(); k++) {
            final int idx = k;
            LinearLayout r = new LinearLayout(this);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(UI.dp(this, 14), UI.dp(this, 13), UI.dp(this, 12), UI.dp(this, 13));
            r.setBackground(UI.tinted(this, col0, 16));
            TextView nm = UI.text(this, a.srvNames.get(k), 15, UI.WHITE, true);
            r.addView(nm, new LinearLayout.LayoutParams(0, wrap, 1f));
            TextView go = UI.text(this, "OPEN", 12, UI.onColor(col0), true);
            go.setBackground(UI.box(this, col0, 0, 14));
            go.setPadding(UI.dp(this, 16), UI.dp(this, 7), UI.dp(this, 16), UI.dp(this, 7));
            r.addView(go);
            r.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    launchApp(a, idx);
                }
            });
            UI.press(r);
            box.addView(r, UI.lp(this, match, wrap, 0, 0, 0, 8));
        }

        d.setContentView(box);
        Window w = d.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.setGravity(Gravity.BOTTOM);
        w.setLayout(match, wrap);
        w.setWindowAnimations(android.R.style.Animation_InputMethod);
        d.show();
    }

    void openSlide(Store.Slide s) {
        Intent i = Router.intent(this, s.link, s.title);
        if (i != null) startActivity(i);
    }

    // Social links (external app mein)
    void openLink(String url) {
        if (url == null || url.trim().length() == 0) return;
        url = url.trim();
        if (!url.startsWith("http") && !url.startsWith("tg:")) url = "https://" + url;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Toaster.show(this, "Unable to open this link", Toaster.ERR);
        }
    }

    void renderBanner() {
        bannerBox.removeAllViews();
        boolean on = true;
        if (Build.VERSION.SDK_INT >= 24) {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            on = nm.areNotificationsEnabled();
        }
        if (on) return;

        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(UI.dp(this, 18), UI.dp(this, 16), UI.dp(this, 18), UI.dp(this, 16));
        card.setBackground(UI.box(this, UI.CARD, UI.mix(UI.ACCENT, UI.CARD, 45), 22));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(UI.text(this, "Allow Notifications", 20, UI.WHITE, true));
        col.addView(UI.text(this, "Get important updates instantly from " + Store.cfg.storeName, 14, UI.SUB, false),
                UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4, 0, 0));
        card.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView en = UI.text(this, "Enable", 16, UI.onColor(UI.ACCENT), true);
        en.setGravity(Gravity.CENTER);
        en.setBackground(UI.box(this, UI.ACCENT, 0, 14));
        en.setPadding(UI.dp(this, 20), UI.dp(this, 12), UI.dp(this, 20), UI.dp(this, 12));
        en.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Intent i;
                if (Build.VERSION.SDK_INT >= 26) {
                    i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                    i.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                } else {
                    i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    i.setData(Uri.parse("package:" + getPackageName()));
                }
                startActivity(i);
            }
        });
        card.addView(en);
        bannerBox.addView(card);
    }

    // ---------- dialogs ----------

    void showDetail(final Store.AppItem a) {
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(UI.topSheet(this, UI.SHEET, 32));
        box.setPadding(UI.dp(this, 20), UI.dp(this, 14), UI.dp(this, 20), UI.dp(this, 28));

        View bar = new View(this);
        bar.setBackground(UI.box(this, UI.HANDLE, 0, 3));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(UI.dp(this, 44), UI.dp(this, 5));
        bp.gravity = Gravity.CENTER_HORIZONTAL;
        box.addView(bar, bp);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        IconTile t = new IconTile(this, 80, 20);
        head.addView(t, new LinearLayout.LayoutParams(t.px, t.px));
        t.set(a.name, a.icon);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(UI.text(this, a.name, 24, UI.WHITE, true));
        String sub = UI.subLine(a.version, a.size);
        col.addView(UI.text(this, sub, 16, UI.SUB, false), UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4, 0, 0));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cp.leftMargin = UI.dp(this, 16);
        head.addView(col, cp);
        final Glyph dh = new Glyph(this, Glyph.HEART);
        dh.setTint(UI.SUB);
        dh.setFilled(Fav.is(this, a.id));
        head.addView(circle(dh, new View.OnClickListener() {
            public void onClick(View v) {
                boolean now = Fav.toggle(MainActivity.this, a.id);
                dh.setFilled(now);
                styleChips();
                renderApps();
            }
        }), UI.lp(this, UI.dp(this, 44), UI.dp(this, 44), 0, 0, 8, 0));
        head.addView(circle(new Glyph(this, Glyph.CLOSE), new View.OnClickListener() {
            public void onClick(View v) {
                d.dismiss();
            }
        }), new LinearLayout.LayoutParams(UI.dp(this, 44), UI.dp(this, 44)));
        box.addView(head, UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 18, 0, 0));

        LinearLayout open = UI.openBtn(this, "OPEN NOW", UI.color(a.color, UI.ACCENT), 17, 18, 15);
        open.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                d.dismiss();
                openApp(a);
            }
        });
        box.addView(open, UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 20, 0, 0));

        if (a.shots.trim().length() > 0) {
            box.addView(UI.text(this, "Screenshots", 22, UI.WHITE, true), UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 24, 0, 12));
            HorizontalScrollView hs = new HorizontalScrollView(this);
            hs.setHorizontalScrollBarEnabled(false);
            LinearLayout hr = new LinearLayout(this);
            String[] urls = a.shots.split(",");
            for (String u : urls) {
                u = u.trim();
                if (u.length() == 0) continue;
                ImageView iv = new ImageView(this);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setBackground(UI.box(this, UI.CARD, UI.STROKE, 18));
                UI.clip(iv, UI.dp(this, 18));
                Img.load(u, iv);
                hr.addView(iv, UI.lp(this, UI.dp(this, 150), UI.dp(this, 290), 0, 0, 12, 0));
            }
            hs.addView(hr);
            box.addView(hs);
        }

        if (a.desc != null && a.desc.trim().length() > 0) {
            box.addView(UI.text(this, "About this app", 22, UI.WHITE, true), UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 24, 0, 8));
            TextView ds = UI.text(this, a.desc.trim(), 16, UI.SUB, false);
            ds.setLineSpacing(0, 1.2f);
            box.addView(ds);
        }

        ScrollView sv = new ScrollView(this);
        sv.addView(box);
        d.setContentView(sv);
        Window w = d.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.setGravity(Gravity.BOTTOM);
        w.setWindowAnimations(android.R.style.Animation_InputMethod);
        w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        d.show();
    }

    void showDeveloper() {
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Store.Cfg c = Store.cfg;

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(UI.box(this, UI.SHEET, UI.STROKE, 30));
        box.setPadding(UI.dp(this, 24), UI.dp(this, 22), UI.dp(this, 24), UI.dp(this, 24));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView devTitle = UI.text(this, "Developer Profile", 24, UI.WHITE, true);
        devTitle.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                // owner helper: shows the SHA-256 to paste into native-lib.cpp (kExpected)
                final String sig = Native.signatureHex(MainActivity.this);
                new android.app.AlertDialog.Builder(MainActivity.this)
                        .setTitle("Signature SHA-256")
                        .setMessage(sig.length() > 0 ? sig : "not available")
                        .setPositiveButton("Copy", new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface d, int w) {
                                android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                                cm.setPrimaryClip(android.content.ClipData.newPlainText("sig", sig));
                            }
                        })
                        .setNegativeButton("Close", null).show();
                return true;
            }
        });
        top.addView(devTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(circle(new Glyph(this, Glyph.CLOSE), new View.OnClickListener() {
            public void onClick(View v) {
                d.dismiss();
            }
        }), new LinearLayout.LayoutParams(UI.dp(this, 44), UI.dp(this, 44)));
        box.addView(top);

        ImageView lg = new ImageView(this);
        lg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        lg.setBackground(UI.box(this, UI.CARD, UI.ACCENT, 55));
        UI.clip(lg, UI.dp(this, 55));
        lg.setImageResource(R.mipmap.ic_launcher);
        Img.loadOrFallback(c.devLogo, lg, R.mipmap.ic_launcher);
        LinearLayout.LayoutParams lgp = UI.lp(this, UI.dp(this, 110), UI.dp(this, 110), 0, 22, 0, 14);
        lgp.gravity = Gravity.CENTER_HORIZONTAL;
        box.addView(lg, lgp);

        TextView nm = UI.text(this, c.devName, 21, UI.WHITE, true);
        nm.setGravity(Gravity.CENTER);
        box.addView(nm);
        TextView ds = UI.text(this, c.devDesc, 16, UI.SUB, false);
        ds.setGravity(Gravity.CENTER);
        ds.setLineSpacing(0, 1.2f);
        box.addView(ds, UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 10, 0, 18));

        View line = new View(this);
        line.setBackgroundColor(UI.STROKE);
        box.addView(line, UI.lp(ViewGroup.LayoutParams.MATCH_PARENT, UI.dp(this, 1)));

        // developer's own social links (only the ones filled in the Admin app are shown)
        boolean hasDev = c.devTelegram.length() > 0 || c.devInstagram.length() > 0
                || c.devYoutube.length() > 0 || c.devWhatsapp.length() > 0;
        if (hasDev) {
            box.addView(UI.text(this, "Developer's Social", 20, UI.WHITE, true), UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 18, 0, 12));
            if (c.devTelegram.length() > 0) box.addView(linkRow(Glyph.TELEGRAM, "Telegram", c.devTelegram, d), UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 10));
            if (c.devInstagram.length() > 0) box.addView(linkRow(Glyph.INSTAGRAM, "Instagram", c.devInstagram, d), UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 10));
            if (c.devYoutube.length() > 0) box.addView(linkRow(Glyph.YOUTUBE, "YouTube", c.devYoutube, d), UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 10));
            if (c.devWhatsapp.length() > 0) box.addView(linkRow(Glyph.WHATSAPP, "WhatsApp", c.devWhatsapp, d), UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 10));
        }

        box.addView(UI.text(this, "Connect With Us", 20, UI.WHITE, true), UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 18, 0, 12));
        box.addView(linkRow(Glyph.TELEGRAM, "Telegram", c.telegram, d), UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 10));
        box.addView(linkRow(Glyph.YOUTUBE, "YouTube", c.youtube, d), UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 10));
        box.addView(linkRow(Glyph.WHATSAPP, "WhatsApp Channel", c.whatsapp, d), UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 10));
        box.addView(linkRow(Glyph.INSTAGRAM, "Instagram", c.instagram, d), UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 10));

        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(UI.dp(this, 16), UI.dp(this, 16), UI.dp(this, 16), UI.dp(this, 16));
        wrap.addView(box);
        ScrollView sv = new ScrollView(this);
        sv.addView(wrap);
        d.setContentView(sv);
        Window w = d.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        d.show();
    }

    View linkRow(int glyph, String label, final String url, final Dialog d) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setBackground(UI.box(this, UI.CARD2, UI.STROKE, 18));
        r.setPadding(UI.dp(this, 16), UI.dp(this, 14), UI.dp(this, 16), UI.dp(this, 14));
        r.addView(new Glyph(this, glyph), new LinearLayout.LayoutParams(UI.dp(this, 36), UI.dp(this, 36)));
        TextView t = UI.text(this, label, 18, UI.WHITE, true);
        r.addView(t, UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0, 0, 0));
        r.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                d.dismiss();
                openLink(url);
            }
        });
        return r;
    }
}
