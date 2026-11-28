package com.studyxpanda.store;

import android.app.Activity;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

// Full-screen "No internet" page
public class NoInternetActivity extends Activity {

    static boolean showing = false;

    ConnectivityManager.NetworkCallback cb;
    boolean nextMain;

    public static void show(Activity a) {
        if (showing) return;
        showing = true;
        a.startActivity(new Intent(a, NoInternetActivity.class));
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        UI.theme(this);
        showing = true;
        nextMain = getIntent().getBooleanExtra("nextMain", false);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(UI.BG);
        root.setPadding(UI.dp(this, 32), UI.dp(this, 32), UI.dp(this, 32), UI.dp(this, 32));

        root.addView(new Glyph(this, Glyph.NOWIFI), UI.lp(UI.dp(this, 120), UI.dp(this, 120)));

        TextView t = UI.text(this, "No internet connection", 24, UI.WHITE, true);
        t.setGravity(Gravity.CENTER);
        root.addView(t, UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 24, 0, 0));

        TextView s = UI.text(this, "Please check your Wi-Fi or mobile data and try again.", 15, UI.SUB, false);
        s.setGravity(Gravity.CENTER);
        root.addView(s, UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8, 0, 0));

        TextView retry = UI.pill(this, "Retry", UI.ACCENT, 16);
        retry.setPadding(UI.dp(this, 44), UI.dp(this, 13), UI.dp(this, 44), UI.dp(this, 13));
        retry.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (NetWatch.online(NoInternetActivity.this)) proceed();
                else Toaster.show(NoInternetActivity.this, "Still offline. Check your connection", Toaster.ERR);
            }
        });
        root.addView(retry, UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 28, 0, 0));
        setContentView(root);

        cb = NetWatch.watch(this, null, new Runnable() {
            public void run() {
                proceed();
            }
        });
    }

    void proceed() {
        if (isFinishing()) return;
        if (nextMain) startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    @Override
    public void onBackPressed() {
        finishAffinity();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        showing = false;
        NetWatch.unwatch(this, cb);
    }
}
