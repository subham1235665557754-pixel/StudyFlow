package com.studyxpanda.store;

import android.content.Context;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

// App icon: URL se image, nahi ho to naam ka pehla letter
public class IconTile extends FrameLayout {

    private final ImageView iv;
    private final TextView letter;
    public final int px;

    public IconTile(Context c, int sizeDp, float radiusDp) {
        super(c);
        px = UI.dp(c, sizeDp);
        setBackground(UI.box(c, UI.TILE, UI.STROKE, radiusDp));
        UI.clip(this, UI.dp(c, radiusDp));
        iv = new ImageView(c);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        addView(iv, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        letter = UI.text(c, "", sizeDp / 3f, UI.ACCENT, true);
        letter.setGravity(Gravity.CENTER);
        addView(letter, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }

    public void set(String name, String url) {
        if (url == null || url.length() == 0) {
            iv.setImageDrawable(null);
            letter.setVisibility(VISIBLE);
            letter.setText(name != null && name.length() > 0 ? name.substring(0, 1).toUpperCase() : "?");
        } else {
            letter.setVisibility(GONE);
            Img.load(url, iv);
        }
    }
}
