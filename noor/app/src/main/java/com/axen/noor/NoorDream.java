package com.axen.noor;

import android.service.dreams.DreamService;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The idle screen: a verse or hadith in large type, the time, the Hijri date and the next prayer.
 * A new text every minute; the block drifts a little each time so nothing stays burnt into the panel.
 */
public class NoorDream extends DreamService {
    private static final long TEXT_SLOT = 60000L;

    private LinearLayout col;
    private TextView kind, body, source, clock, line;
    private final Runnable tick = this::tick;
    private long shownSlot = -1;

    @Override
    public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(false);
        setFullscreen(true);
        setScreenBright(true);

        FrameLayout root = new FrameLayout(this);
        root.setBackground(Ui.greenGlow());
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = Ui.dp(this, 90);
        col.setPadding(pad, 0, pad, 0);
        root.addView(col, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));

        col.addView(Ui.star(this, 44), new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));
        kind = Ui.text(this, "", 22, Ui.GOLD, Fonts.regular(this));
        col.addView(kind, Ui.wrap(this, 14));
        body = Ui.text(this, "", 38, 0xFFF3E7C9, Fonts.quran(this));
        body.setLineSpacing(0, 1.3f);
        col.addView(body, Ui.wrap(this, 34));
        source = Ui.text(this, "", 20, Ui.GOLD_DIM, Fonts.regular(this));
        col.addView(source, Ui.wrap(this, 30));
        col.addView(Ui.goldRule(this, 420), Ui.rule(this, 420, 20));
        clock = Ui.text(this, "", 64, 0xEEFFFFFF, Fonts.light(this));
        col.addView(clock, Ui.wrap(this, 18));
        line = Ui.text(this, "", 21, 0xB3FFFFFF, Fonts.regular(this));
        col.addView(line, Ui.wrap(this, 4));
        setContentView(root);
        tick();
    }

    private void tick() {
        Prefs p = new Prefs(this);
        long now = System.currentTimeMillis();
        Today t = new Today(p, now);
        clock.setText(t.clock(now) + " " + t.amPm(now));
        int n = t.next();
        long nextAt = t.nextAt();
        line.setText(t.hijri() + "  ·  " + t.nextName() + " " + t.clock(nextAt) + " " + t.amPm(nextAt) + " (" + t.countdown() + ")");

        long slot = now / TEXT_SLOT;
        if (slot != shownSlot) {
            shownSlot = slot;
            Adhkar.Item dh = Adhkar.pick(this, t, now, 700);
            Content.Item it = dh != null ? null : Content.pick(this, slot, 420);
            Runnable swap = () -> {
                if (dh != null) {
                    // Adhkar time: the morning or evening adhkar in turn, with how many times each is said.
                    kind.setText(Adhkar.title(Adhkar.due(t, now)) + (dh.title.isEmpty() ? "" : "  ·  " + dh.title));
                    body.setTypeface(dh.quran ? Fonts.quran(this) : Fonts.regular(this));
                    body.setTextSize(TypedValue.COMPLEX_UNIT_SP, dh.text.length() > 380 ? 29 : dh.text.length() > 200 ? 34 : 42);
                    body.setText(dh.text);
                    source.setText(StateProvider.arabicDigits(dh.times() + "  ·  " + dh.source));
                } else {
                    kind.setText(it.kind);
                    body.setTypeface(Fonts.quran(this));
                    body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 42);
                    body.setText(it.text);
                    source.setText(StateProvider.arabicDigits(it.quran ? it.ref : (it.source.isEmpty() ? it.ref : it.source + "  ·  " + it.ref)));
                }
                col.setTranslationX(Ui.dp(this, (float) ((slot % 5) - 2) * 6));
                col.setTranslationY(Ui.dp(this, (float) ((slot % 3) - 1) * 8));
                col.animate().alpha(1f).setDuration(900).start();
            };
            if (body.getText().length() == 0) swap.run();
            else col.animate().alpha(0f).setDuration(700).withEndAction(swap).start();
        }
        col.removeCallbacks(tick);
        col.postDelayed(tick, 60000 - now % 60000 + 50);
    }

    @Override
    public void onDetachedFromWindow() {
        if (col != null) col.removeCallbacks(tick);
        super.onDetachedFromWindow();
    }
}
