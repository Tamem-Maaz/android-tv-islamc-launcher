package com.axen.noor;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The shared look: deep green glow, gold accents, the eight-pointed star. */
final class Ui {
    static final int GOLD = 0xFFD4AF5A, GOLD_DIM = 0xFFA88B45;

    static GradientDrawable greenGlow() {
        GradientDrawable g = new GradientDrawable();
        g.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        g.setColors(new int[]{0xFF123A2B, 0xFF0A2219, 0xFF030806});
        g.setGradientRadius(1400f);
        g.setGradientCenter(0.5f, 0.38f);
        return g;
    }

    static TextView text(Context c, String s, float sp, int color, Typeface tf) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTypeface(tf);
        t.setGravity(Gravity.CENTER);
        t.setLineSpacing(0, 1.15f);
        return t;
    }

    static LinearLayout.LayoutParams wrap(Context c, int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = dp(c, topDp);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        return lp;
    }

    static LinearLayout.LayoutParams rule(Context c, int widthDp, int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(c, widthDp), Math.max(1, dp(c, 1)));
        lp.topMargin = dp(c, topDp);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        return lp;
    }

    /** A thin gold line that fades out at both ends. */
    static View goldRule(Context c, int widthDp) {
        View v = new View(c);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0x00D4AF5A, 0xAAD4AF5A, 0x00D4AF5A});
        v.setBackground(g);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, widthDp), dp(c, 1)));
        v.setMinimumWidth(dp(c, widthDp));
        v.setMinimumHeight(Math.max(1, dp(c, 1)));
        return v;
    }

    /** The eight-pointed star (two squares, one turned 45 degrees) with a ring in the middle, in gold outline. */
    static View star(Context c, int sizeDp) {
        return new View(c) {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            { p.setStyle(Paint.Style.STROKE); p.setColor(GOLD); p.setStrokeWidth(dp(c, 1.6f)); }

            @Override protected void onDraw(Canvas cv) {
                float w = getWidth(), cx = w / 2f, cy = getHeight() / 2f, r = w * 0.46f;
                for (int k = 0; k < 2; k++) {
                    Path path = new Path();
                    for (int i = 0; i < 4; i++) {
                        double a = Math.toRadians(k * 45 + i * 90 - 45);
                        float x = cx + (float) (r * Math.cos(a)), y = cy + (float) (r * Math.sin(a));
                        if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
                    }
                    path.close();
                    cv.drawPath(path, p);
                }
                cv.drawCircle(cx, cy, r * 0.42f, p);
                cv.drawCircle(cx, cy, r * 0.16f, p);
            }
        };
    }

    static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    private Ui() {}
}
