package com.studyfalcon.store;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class SplashActivity extends Activity {

    private final Handler h = new Handler();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (!Native.verify(this)) {
            // APK was modified / re-signed by someone else
            new android.app.AlertDialog.Builder(this)
                    .setTitle("Unofficial app")
                    .setMessage("This copy of the app was modified. Please install the official app from the official channel.")
                    .setCancelable(false)
                    .setPositiveButton("Close", new android.content.DialogInterface.OnClickListener() {
                        public void onClick(android.content.DialogInterface d, int w) {
                            finish();
                        }
                    }).show();
            return;
        }
        UI.theme(this);
        Img.init(this);
        Store.loadCache(this);
        Gate.load(this);
        Gate.refresh(this, null);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(UI.BG);

        ImageView logo = new ImageView(this);
        logo.setAdjustViewBounds(true);
        logo.setMaxHeight(UI.dp(this, 200));
        // Admin ne splash logo ka link diya ho to wo, warna default panda
        Img.loadOrFallback(Store.cfg.splashLogo, logo, R.drawable.panda_logo);
        root.addView(logo, new LinearLayout.LayoutParams(UI.dp(this, 170), ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView name = UI.text(this, Store.cfg.storeName, 32, UI.WHITE, true);
        name.setLetterSpacing(0.08f);
        root.addView(name, UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 22, 0, 0));

        TextView tag = UI.text(this, Store.cfg.tagline, 14, UI.SUB, false);
        root.addView(tag, UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8, 0, 0));

        TextView by = UI.text(this, "by STUDY FALCON", 13, UI.SUB, false);
        root.addView(by, UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 40, 0, 0));
        setContentView(root);

        logo.setAlpha(0f);
        logo.setScaleX(0.5f);
        logo.setScaleY(0.5f);
        logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(750).setInterpolator(new OvershootInterpolator(1.6f)).start();
        name.setAlpha(0f);
        name.animate().alpha(1f).setStartDelay(350).setDuration(600).start();
        tag.setAlpha(0f);
        tag.animate().alpha(1f).setStartDelay(550).setDuration(600).start();
        by.setAlpha(0f);
        by.animate().alpha(0.7f).setStartDelay(800).setDuration(600).start();

        h.postDelayed(new Runnable() {
            public void run() {
                if (!Gate.valid(SplashActivity.this)) {
                    startActivity(new Intent(SplashActivity.this, KeyGateActivity.class));
                    finish();
                    return;
                }
                if (NetWatch.online(SplashActivity.this)) {
                    startActivity(new Intent(SplashActivity.this, MainActivity.class));
                } else {
                    Intent i = new Intent(SplashActivity.this, NoInternetActivity.class);
                    i.putExtra("nextMain", true);
                    NoInternetActivity.showing = true;
                    startActivity(i);
                }
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                finish();
            }
        }, 2000);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        h.removeCallbacksAndMessages(null);
    }
}
