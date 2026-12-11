package com.axen.noor;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/**
 * Reads the morning or evening adhkar one at a time, full screen. OK counts one recitation; when the count is
 * reached the next dhikr follows. Left goes forward and Right back (Arabic reads right to left), Up and Down
 * switch between morning and evening, Back closes.
 */
public class AdhkarActivity extends Activity {
    static final String EXTRA_WHICH = "which";

    private String which;
    private List<Adhkar.Item> items;
    private int index, left;
    private TextView header, progress, title, body, source, counter, hint;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        long now = System.currentTimeMillis();
        String asked = getIntent().getStringExtra(EXTRA_WHICH);
        which = asked != null ? asked : Adhkar.current(new Today(this), now);
        setContentView(build());
        load(which);
    }

    private View build() {
        FrameLayout root = new FrameLayout(this);
        root.setBackground(Ui.greenGlow());
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        header = Ui.text(this, "", 30, Ui.GOLD, Fonts.medium(this));
        progress = Ui.text(this, "", 20, 0x99FFFFFF, Fonts.regular(this));
        top.addView(header);
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(0, 1, 1f);   // a bare View would take the full height
        View gap = new View(this);
        top.addView(gap, pl);
        top.addView(progress);
        FrameLayout.LayoutParams tl = new FrameLayout.LayoutParams(-1, -2, Gravity.TOP);
        tl.setMargins(Ui.dp(this, 70), Ui.dp(this, 34), Ui.dp(this, 70), 0);
        root.addView(top, tl);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = Ui.dp(this, 90);
        col.setPadding(pad, 0, pad, 0);
        title = Ui.text(this, "", 24, Ui.GOLD, Fonts.regular(this));
        col.addView(title, Ui.wrap(this, 0));
        body = Ui.text(this, "", 34, 0xFFF3E7C9, Fonts.regular(this));
        body.setLineSpacing(0, 1.3f);
        col.addView(body, Ui.wrap(this, 18));
        source = Ui.text(this, "", 20, Ui.GOLD_DIM, Fonts.regular(this));
        col.addView(source, Ui.wrap(this, 22));
        counter = Ui.text(this, "", 34, Color.WHITE, Fonts.medium(this));
        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setColor(0x331F7A4E);
        ring.setStroke(Ui.dp(this, 2), Ui.GOLD);
        counter.setBackground(ring);
        int s = Ui.dp(this, 96);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(s, s);
        cl.topMargin = Ui.dp(this, 26);
        cl.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(counter, cl);
        root.addView(col, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));

        hint = Ui.text(this, "«موافق» للعدّ   ·   ◀ ▶ للتنقل   ·   ▲ ▼ الصباح والمساء   ·   «رجوع» للخروج", 18, 0x80FFFFFF, Fonts.regular(this));
        FrameLayout.LayoutParams hl = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        hl.bottomMargin = Ui.dp(this, 28);
        root.addView(hint, hl);
        return root;
    }

    private void load(String w) {
        which = w;
        items = Adhkar.list(this, w);
        header.setText(Adhkar.title(w));
        show(0);
    }

    private void show(int i) {
        if (items.isEmpty()) return;
        index = Math.max(0, Math.min(i, items.size() - 1));
        Adhkar.Item it = items.get(index);
        left = it.count;
        progress.setText(Today.ar(index + 1) + " / " + Today.ar(items.size()));
        title.setText(it.title.isEmpty() ? it.times() : it.title + "  ·  " + it.times());
        body.setTypeface(it.quran ? Fonts.quran(this) : Fonts.regular(this));
        int len = it.text.length();
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, len > 600 ? 25 : len > 380 ? 29 : len > 200 ? 34 : 42);
        body.setText(it.text);
        source.setText(StateProvider.arabicDigits(it.source));
        updateCounter();
    }

    private void updateCounter() {
        counter.setText(left > 0 ? Today.ar(left) : "✓");
        counter.animate().cancel();
        counter.setScaleX(1.12f);
        counter.setScaleY(1.12f);
        counter.animate().scaleX(1f).scaleY(1f).setDuration(180).start();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if (left > 1) { left--; updateCounter(); }
                else if (index < items.size() - 1) show(index + 1);
                else if (left == 1) { left = 0; updateCounter(); }
                return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                show(index + 1);
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                show(index - 1);
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
                load(Adhkar.MORNING.equals(which) ? Adhkar.EVENING : Adhkar.MORNING);
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }
}
