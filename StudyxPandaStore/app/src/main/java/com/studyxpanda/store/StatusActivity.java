package com.studyxpanda.store;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

// Full-screen block page: "Under maintenance" or "Update required" (both switched on from the Admin app)
public class StatusActivity extends Activity {

    static boolean showing = false;
    final Handler poll = new Handler();
    int mode;

    final Runnable pollRun = new Runnable() {
        public void run() {
            check(false);
            poll.postDelayed(this, 15000);
        }
    };

    public static void show(Activity a) {
        if (showing) return;
        showing = true;
        Intent i = new Intent(a, StatusActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        a.startActivity(i);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        UI.theme(this);
        Img.init(this);
        showing = true;
        Store.loadCache(this);
        mode = Store.status(this);
        if (mode == 0) {
            goHome();
            return;
        }
        Store.Cfg c = Store.cfg;
        boolean upd = mode == 2;
        int tint = upd ? UI.ACCENT : 0xFFF59E0B;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(UI.dp(this, 28), UI.dp(this, 24), UI.dp(this, 28), UI.dp(this, 24));

        ImageView logo = new ImageView(this);
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        logo.setImageResource(R.mipmap.ic_launcher);
        UI.clip(logo, UI.dp(this, 26));
        Img.loadOrFallback(c.logo, logo, R.mipmap.ic_launcher);
        root.addView(logo, UI.lp(UI.dp(this, 84), UI.dp(this, 84)));

        TextView t = UI.text(this, upd ? c.updTitle : c.maintTitle, 24, UI.WHITE, true);
        t.setGravity(Gravity.CENTER);
        root.addView(t, UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 22, 0, 0));

        TextView m = UI.text(this, upd ? c.updMsg : c.maintMsg, 15, UI.SUB, false);
        m.setGravity(Gravity.CENTER);
        m.setLineSpacing(0, 1.2f);
        root.addView(m, UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 10, 0, 0));

        TextView btn = UI.pill(this, upd ? c.updBtn : "Try again", tint, 16);
        btn.setPadding(UI.dp(this, 44), UI.dp(this, 13), UI.dp(this, 44), UI.dp(this, 13));
        btn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (mode == 2) openUpdate();
                else check(true);
            }
        });
        UI.press(btn);
        root.addView(btn, UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 28, 0, 0));

        if (upd) {
            TextView re = UI.text(this, "Already updated? Tap here", 13, UI.SUB, false);
            re.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    check(true);
                }
            });
            root.addView(re, UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 16, 0, 0));
        }

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(root, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        android.widget.FrameLayout gw = new android.widget.FrameLayout(this);
        gw.addView(new GlassBg(this), new android.widget.FrameLayout.LayoutParams(-1, -1));
        gw.addView(sv, new android.widget.FrameLayout.LayoutParams(-1, -1));
        setContentView(gw);
    }

    void openUpdate() {
        String u = Store.cfg.updUrl;
        if (u == null || u.trim().length() == 0) u = Store.cfg.telegram;
        u = u.trim();
        if (!u.startsWith("http")) u = "https://" + u;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u)));
        } catch (Exception e) {
            Toaster.show(this, "Unable to open this link", Toaster.ERR);
        }
    }

    // Asks the server again; when maintenance is off / update not needed any more -> back to the store
    void check(final boolean manual) {
        if (!NetWatch.online(this)) {
            if (manual) Toaster.show(this, "No internet connection", Toaster.ERR);
            return;
        }
        Net.asyncNodes(new String[]{"config", "apps", "slides", "announcements"}, new Net.Callback() {
            public void done(String r, String e) {
                if (isFinishing()) return;
                if (e != null) {
                    if (manual) Toaster.show(StatusActivity.this, "Network error. Try again", Toaster.ERR);
                    return;
                }
                Store.save(StatusActivity.this, r);
                Store.parse(r);
                if (Store.status(StatusActivity.this) == 0) goHome();
                else if (manual) Toaster.show(StatusActivity.this, Store.status(StatusActivity.this) == 1 ? "Still under maintenance" : "Please update the app first", Toaster.INFO);
            }
        });
    }

    void goHome() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        poll.removeCallbacks(pollRun);
        poll.postDelayed(pollRun, 15000);
    }

    @Override
    protected void onPause() {
        super.onPause();
        poll.removeCallbacks(pollRun);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        showing = false;
    }

    @Override
    public void onBackPressed() {
        finishAffinity();
    }
}
