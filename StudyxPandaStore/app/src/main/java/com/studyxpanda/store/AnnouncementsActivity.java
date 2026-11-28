package com.studyxpanda.store;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.ConnectivityManager;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AnnouncementsActivity extends Activity {

    LinearLayout list;
    ConnectivityManager.NetworkCallback netCb;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        UI.theme(this);
        Img.init(this);
        Store.loadCache(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0);

        FrameLayout top = new FrameLayout(this);
        top.setPadding(UI.dp(this, 12), UI.dp(this, 12), UI.dp(this, 12), UI.dp(this, 12));
        TextView t = UI.text(this, "Announcements", 24, UI.WHITE, true);
        top.addView(t, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        FrameLayout back = new FrameLayout(this);
        back.setBackground(UI.box(this, UI.CARD, UI.STROKE, 24));
        back.addView(new Glyph(this, Glyph.BACK), new FrameLayout.LayoutParams(UI.dp(this, 26), UI.dp(this, 26), Gravity.CENTER));
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                finish();
            }
        });
        top.addView(back, new FrameLayout.LayoutParams(UI.dp(this, 48), UI.dp(this, 48), Gravity.CENTER_VERTICAL));
        root.addView(top);

        ScrollView sv = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(UI.dp(this, 16), UI.dp(this, 8), UI.dp(this, 16), UI.dp(this, 24));
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        FrameLayout gw = new FrameLayout(this);
        gw.addView(new GlassBg(this), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        gw.addView(root, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(gw);

        render();
        Store.markSeen(this);
        if (Net.configured()) {
            Net.asyncNodes(new String[]{"config", "apps", "slides", "announcements"}, new Net.Callback() {
                public void done(String r, String e) {
                    if (e == null) {
                        Store.save(AnnouncementsActivity.this, r);
                        Store.parse(r);
                        render();
                        Store.markSeen(AnnouncementsActivity.this);
                    }
                }
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!NetWatch.online(this)) {
            NoInternetActivity.show(this);
            return;
        }
        netCb = NetWatch.watch(this, new Runnable() {
            public void run() {
                NoInternetActivity.show(AnnouncementsActivity.this);
            }
        }, null);
    }

    @Override
    protected void onPause() {
        super.onPause();
        NetWatch.unwatch(this, netCb);
        netCb = null;
    }

    static String when(long t) {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date(t));
    }

    static int prioColor(String p) {
        if ("urgent".equalsIgnoreCase(p)) return 0xFFEF4444;
        if ("important".equalsIgnoreCase(p)) return 0xFFF59E0B;
        return 0xFF10B981;
    }

    ImageView banner(String url, int hDp) {
        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackground(UI.box(this, UI.CARD2, 0, 18));
        UI.clip(iv, UI.dp(this, 18));
        Img.load(url, iv);
        return iv;
    }

    void render() {
        list.removeAllViews();
        if (Store.notices.isEmpty()) {
            TextView e = UI.text(this, "No announcements yet", 16, UI.SUB, false);
            e.setGravity(Gravity.CENTER);
            list.addView(e, UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 60, 0, 0));
            return;
        }
        for (final Store.Notice n : Store.notices) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(UI.dp(this, 16), UI.dp(this, 16), UI.dp(this, 16), UI.dp(this, 18));
            card.setBackground(UI.tinted(this, prioColor(n.priority), 24));

            if (n.image.length() > 0) {
                card.addView(banner(n.image, 150), UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, UI.dp(this, 150), 0, 0, 0, 14));
            }

            LinearLayout r = new LinearLayout(this);
            r.setGravity(Gravity.CENTER_VERTICAL);
            int pc = prioColor(n.priority);
            TextView chip = UI.text(this, n.priority.toUpperCase(Locale.US), 13, pc, true);
            chip.setBackground(UI.box(this, UI.mix(pc, UI.CARD, 18), 0, 12));
            chip.setPadding(UI.dp(this, 14), UI.dp(this, 8), UI.dp(this, 14), UI.dp(this, 8));
            r.addView(chip);
            TextView tm = UI.text(this, when(n.time), 13, UI.SUB, false);
            tm.setGravity(Gravity.RIGHT);
            r.addView(tm, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(r);

            card.addView(UI.text(this, n.title, 20, UI.WHITE, true), UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 14, 0, 6));
            TextView m = UI.text(this, n.message, 16, UI.SUB, false);
            m.setMaxLines(2);
            m.setEllipsize(TextUtils.TruncateAt.END);
            card.addView(m);

            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    showNotice(n);
                }
            });
            list.addView(card, UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 14));
        }
    }

    void showNotice(final Store.Notice n) {
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(UI.box(this, UI.SHEET, UI.STROKE, 28));
        box.setPadding(UI.dp(this, 22), UI.dp(this, 22), UI.dp(this, 22), UI.dp(this, 26));

        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        int pc = prioColor(n.priority);
        TextView chip = UI.text(this, n.priority.toUpperCase(Locale.US) + " PRIORITY", 14, pc, true);
        chip.setBackground(UI.box(this, UI.mix(pc, UI.SHEET, 18), pc, 12));
        chip.setPadding(UI.dp(this, 16), UI.dp(this, 10), UI.dp(this, 16), UI.dp(this, 10));
        r.addView(chip, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        FrameLayout x = new FrameLayout(this);
        x.setBackground(UI.box(this, UI.CARD, 0, 22));
        x.addView(new Glyph(this, Glyph.CLOSE), new FrameLayout.LayoutParams(UI.dp(this, 26), UI.dp(this, 26), Gravity.CENTER));
        x.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                d.dismiss();
            }
        });
        r.addView(x, new LinearLayout.LayoutParams(UI.dp(this, 44), UI.dp(this, 44)));
        box.addView(r);

        if (n.image.length() > 0) {
            box.addView(banner(n.image, 180), UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, UI.dp(this, 180), 0, 16, 0, 0));
        }

        box.addView(UI.text(this, n.title, 26, UI.WHITE, true), UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 16, 0, 8));
        box.addView(UI.text(this, "Posted on: " + when(n.time), 15, UI.SUB, false));
        View line = new View(this);
        line.setBackgroundColor(UI.STROKE);
        box.addView(line, UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, UI.dp(this, 1), 0, 16, 0, 16));
        TextView m = UI.text(this, n.message, 18, UI.WHITE, true);
        m.setLineSpacing(0, 1.2f);
        box.addView(m);

        final Intent link = Router.intent(this, n.link, n.title);
        if (link != null) {
            TextView open = UI.pill(this, "OPEN", UI.ACCENT, 17);
            open.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    startActivity(link);
                }
            });
            box.addView(open, UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 20, 0, 0));
        }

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
}
