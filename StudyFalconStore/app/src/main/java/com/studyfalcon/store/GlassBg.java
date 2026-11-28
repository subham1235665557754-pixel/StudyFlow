package com.studyfalcon.store;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.LinearInterpolator;

// Soft, slowly moving colour blobs behind the screen (liquid / aurora look).
// Cards drawn on top are translucent "glass" (see UI.glass).
public class GlassBg extends View {

    // x, y (0..1 of screen), radius (x screen size), move range, speed (whole cycles), phase
    static final float[][] B = {
            {0.10f, 0.10f, 0.75f, 0.10f, 1f, 0.0f},
            {0.95f, 0.35f, 0.65f, 0.09f, 1f, 2.1f},
            {0.20f, 0.80f, 0.80f, 0.10f, 1f, 4.0f},
            {0.90f, 1.00f, 0.60f, 0.08f, 1f, 5.3f}
    };
    static final int[] DARK = {0x6C5CE7, 0xFF4FA3, 0x00B8FF, 0x8A7CFF};
    static final int[] LIGHT = {0xB6AEFF, 0xFFB1D8, 0xA6E3FF, 0xCDB8FF};

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RadialGradient[] sh = new RadialGradient[4];
    private final float[] rad = new float[4];
    private float t = 0f;
    private ValueAnimator va;
    private boolean builtLight;

    public GlassBg(Context c) {
        super(c);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        build(w, h);
    }

    private void build(int w, int h) {
        int big = Math.max(w, h);
        builtLight = UI.light;
        int a = UI.light ? 0xB0 : 0x66;
        for (int i = 0; i < 4; i++) {
            int rgb = (UI.light ? LIGHT : DARK)[i];
            rad[i] = B[i][2] * big * 0.75f;
            sh[i] = new RadialGradient(0, 0, rad[i],
                    new int[]{(a << 24) | rgb, ((a / 2) << 24) | rgb, rgb},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        c.drawColor(UI.BG);
        if (!UI.GLASS) return;
        int w = getWidth(), h = getHeight();
        if (sh[0] == null || builtLight != UI.light) build(w, h);
        for (int i = 0; i < 4; i++) {
            float ang = t * B[i][4] + B[i][5];
            float cx = (B[i][0] + B[i][3] * (float) Math.sin(ang)) * w;
            float cy = (B[i][1] + B[i][3] * (float) Math.cos(ang * 2f)) * h;
            c.save();
            c.translate(cx, cy);
            p.setShader(sh[i]);
            c.drawCircle(0, 0, rad[i], p);
            c.restore();
        }
    }

    private void start() {
        if (va != null || !UI.GLASS) return;
        va = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2));
        va.setDuration(45000);
        va.setInterpolator(new LinearInterpolator());
        va.setRepeatCount(ValueAnimator.INFINITE);
        va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) {
                t = (Float) a.getAnimatedValue();
                invalidate();
            }
        });
        va.start();
    }

    private void stop() {
        if (va != null) {
            va.cancel();
            va = null;
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        start();
    }

    @Override
    protected void onDetachedFromWindow() {
        stop();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onWindowVisibilityChanged(int v) {
        super.onWindowVisibilityChanged(v);
        if (v == View.VISIBLE) start();
        else stop();
    }
}
