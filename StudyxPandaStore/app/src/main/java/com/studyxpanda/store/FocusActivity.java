package com.studyxpanda.store;

import android.app.Activity;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

// Pomodoro focus timer. Focus minutes are added to today's total (used for the streak).
public class FocusActivity extends Activity {

    static final int[] PRESETS = {15, 25, 45, 60};

    long totalMs = 25 * 60000L, remainingMs = 25 * 60000L;
    int creditedMin = 0;
    boolean running = false;
    CountDownTimer timer;
    TextView timeTv, todayTv, startBtn;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout list = SH.screen(this, "Focus Timer");

        LinearLayout big = SH.card(this, SH.C_FOCUS);
        big.setGravity(Gravity.CENTER);
        big.setPadding(UI.dp(this, 14), UI.dp(this, 28), UI.dp(this, 14), UI.dp(this, 28));
        TextView lbl = UI.text(this, "Stay focused", 14, UI.SUB, false);
        lbl.setGravity(Gravity.CENTER);
        big.addView(lbl);
        timeTv = UI.text(this, "25:00", 58, UI.WHITE, true);
        timeTv.setTypeface(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD);
        timeTv.setGravity(Gravity.CENTER);
        big.addView(timeTv, UI.lp(this, SH.MATCH, SH.WRAP, 0, 6, 0, 0));
        SH.add(list, big, 4);

        SH.add(list, SH.chips(this, new String[]{"15 min", "25 min", "45 min", "60 min"}, 1, SH.C_FOCUS, new SH.Pick() {
            public void pick(int i) {
                if (running) return;
                credit(false);
                totalMs = PRESETS[i] * 60000L;
                remainingMs = totalMs;
                creditedMin = 0;
                show();
            }
        }), 14);

        LinearLayout row = new LinearLayout(this);
        startBtn = SH.btn(this, "Start", SH.C_FOCUS);
        startBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (running) pause();
                else start();
            }
        });
        TextView reset = SH.btn(this, "Reset", SH.C_CARD);
        reset.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                stopTimer();
                credit(false);
                remainingMs = totalMs;
                creditedMin = 0;
                show();
            }
        });
        row.addView(startBtn, UI.lp(this, 0, SH.WRAP, 0, 0, 5, 0));
        row.addView(reset, UI.lp(this, 0, SH.WRAP, 5, 0, 0, 0));
        ((LinearLayout.LayoutParams) startBtn.getLayoutParams()).weight = 1f;
        ((LinearLayout.LayoutParams) reset.getLayoutParams()).weight = 1f;
        SH.add(list, row, 14);

        LinearLayout t = SH.card(this, SH.C_TASK);
        todayTv = UI.text(this, "", 15, UI.WHITE, true);
        t.addView(todayTv);
        SH.add(list, t, 16);
        show();
    }

    private void show() {
        long s = remainingMs / 1000;
        timeTv.setText(String.format(Locale.US, "%02d:%02d", s / 60, s % 60));
        startBtn.setText(running ? "Pause" : "Start");
        todayTv.setText("Today: " + SH.focusToday(this) + " min focused  \u2022  " + SH.streak(this) + " day streak");
    }

    private void start() {
        if (remainingMs <= 0) remainingMs = totalMs;
        running = true;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        timer = new CountDownTimer(remainingMs, 1000) {
            public void onTick(long ms) {
                remainingMs = ms;
                show();
            }

            public void onFinish() {
                remainingMs = 0;
                running = false;
                getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                credit(true);
                remainingMs = totalMs;
                creditedMin = 0;
                show();
                try {
                    ((Vibrator) getSystemService(VIBRATOR_SERVICE)).vibrate(700);
                } catch (Exception ignore) {
                }
                Toaster.show(FocusActivity.this, "Session done! Take a short break", Toaster.OK);
            }
        }.start();
        show();
    }

    private void pause() {
        stopTimer();
        show();
    }

    private void stopTimer() {
        if (timer != null) timer.cancel();
        timer = null;
        running = false;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    // add the focused minutes of this session to today's total (once)
    private void credit(boolean finished) {
        long elapsed = totalMs - remainingMs;
        int mins = finished ? (int) (totalMs / 60000L) : (int) (elapsed / 60000L);
        int add = mins - creditedMin;
        if (add > 0) {
            SH.addFocus(this, add);
            SH.mark(this);
            creditedMin = mins;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopTimer();
        credit(false);
    }
}
