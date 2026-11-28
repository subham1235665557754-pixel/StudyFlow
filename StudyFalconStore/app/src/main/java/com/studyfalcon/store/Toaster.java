package com.studyfalcon.store;

import android.content.Context;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

// App ke style ka toast: card + vector icon (OK / ERR / INFO)
public class Toaster {

    public static final int OK = 0, ERR = 1, INFO = 2;

    public static void show(Context c, String msg, int type) {
        int color = type == OK ? 0xFF22C55E : (type == ERR ? 0xFFEF4444 : UI.ACCENT);
        LinearLayout box = new LinearLayout(c);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setBackground(UI.box(c, UI.CARD, color, 18));
        box.setPadding(UI.dp(c, 12), UI.dp(c, 10), UI.dp(c, 16), UI.dp(c, 10));

        FrameLayout badge = new FrameLayout(c);
        badge.setBackground(UI.box(c, UI.mix(color, UI.CARD, 22), 0, 14));
        Glyph g = new Glyph(c, type == OK ? Glyph.CHECK : Glyph.INFO);
        g.setTint(color);
        badge.addView(g, new FrameLayout.LayoutParams(UI.dp(c, 22), UI.dp(c, 22), Gravity.CENTER));
        box.addView(badge, new LinearLayout.LayoutParams(UI.dp(c, 34), UI.dp(c, 34)));

        TextView t = UI.text(c, msg, 14, UI.WHITE, true);
        t.setMaxWidth(UI.dp(c, 250));
        box.addView(t, UI.lp(c, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0, 0, 0));

        Toast toast = new Toast(c.getApplicationContext());
        toast.setView(box);
        toast.setDuration(type == ERR ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT);
        toast.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, 0, UI.dp(c, 70));
        toast.show();
    }
}
