package com.axen.noor;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * A small pill at the top of the screen, over whatever is playing ("العشاء بعد ١٠ دقائق").
 * It takes no focus and no keys, so the program underneath carries on; it leaves after ten seconds.
 */
final class Banner {
    private static final long SHOW_MS = 10000;
    private static View current;

    static void show(Context ctx, String text) {
        final Context c = ctx.getApplicationContext();
        if (!Settings.canDrawOverlays(c)) {
            Log.w(Scheduler.TAG, "no overlay permission: appops set com.axen.noor SYSTEM_ALERT_WINDOW allow");
            return;
        }
        new Handler(Looper.getMainLooper()).post(() -> {
            WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
            if (current != null) { try { wm.removeView(current); } catch (Exception ignored) {} }
            View v = build(c, text);
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            lp.y = dp(c, 36);
            v.setAlpha(0f);
            v.setTranslationY(-dp(c, 20));
            wm.addView(v, lp);
            current = v;
            v.animate().alpha(1f).translationY(0).setDuration(350).start();
            chime(c);
            v.postDelayed(() -> v.animate().alpha(0f).setDuration(400).withEndAction(() -> {
                try { wm.removeView(v); } catch (Exception ignored) {}
                if (current == v) current = null;
            }).start(), SHOW_MS);
        });
    }

    private static View build(Context c, String text) {
        LinearLayout pill = new LinearLayout(c);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int padH = dp(c, 20), padV = dp(c, 12);
        pill.setPadding(padH, padV, padH, padV);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xE60B1A14);
        bg.setCornerRadius(dp(c, 40));
        bg.setStroke(dp(c, 1), 0x99C9A24A);
        pill.setBackground(bg);

        TextView icon = new TextView(c);
        icon.setText("☾");
        icon.setTextColor(Color.WHITE);
        icon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        icon.setGravity(Gravity.CENTER);
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(0xFF2FA36B);
        icon.setBackground(dot);
        int s = dp(c, 40);
        pill.addView(icon, new LinearLayout.LayoutParams(s, s));

        TextView t = new TextView(c);
        t.setText(text);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        t.setTypeface(Fonts.medium(c));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tl.setMarginStart(dp(c, 14));
        pill.addView(t, tl);
        return pill;
    }

    private static void chime(Context c) {
        try {
            Ringtone r = RingtoneManager.getRingtone(c, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION));
            if (r != null) r.play();
        } catch (Exception ignored) {
        }
    }

    static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    private Banner() {}
}
