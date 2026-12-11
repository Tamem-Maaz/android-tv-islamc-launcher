package com.axen.noor;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;

/**
 * The adhan, full screen over whatever was on. It asks Android for the audio (a transient focus), which makes
 * YouTube, Netflix and the like pause; when the adhan ends or Back/Exit is pressed it gives the audio back,
 * and they carry on from where they stopped.
 */
public class AdhanActivity extends Activity {
    static final String EXTRA_PRAYER = "prayer", EXTRA_TEST = "test";

    private MediaPlayer player;
    private DecodePlayer decoder;
    private AudioManager audio;
    private AudioFocusRequest focus;
    private int savedVolume = -1;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean done;

    static void start(Context c, int prayer, boolean test) {
        if (!Settings.canDrawOverlays(c)) {
            // Android 10+ only lets an app open a screen from the background with this permission.
            Log.w(Scheduler.TAG, "no overlay permission: the adhan screen cannot open over other apps");
            Banner.show(c, "حان الآن وقت صلاة " + Today.NAMES[prayer]);
            return;
        }
        Intent i = new Intent(c, AdhanActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NO_USER_ACTION)
                .putExtra(EXTRA_PRAYER, prayer).putExtra(EXTRA_TEST, test);
        c.startActivity(i);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        int prayer = getIntent().getIntExtra(EXTRA_PRAYER, 0);
        boolean test = getIntent().getBooleanExtra(EXTRA_TEST, false);
        setContentView(build(prayer, test));
        play(prayer);
    }

    private View build(int prayer, boolean test) {
        Prefs p = new Prefs(this);
        Today t = new Today(p, System.currentTimeMillis());
        FrameLayout root = new FrameLayout(this);
        root.setBackground(Ui.greenGlow());
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));

        col.addView(Ui.star(this, 64), new LinearLayout.LayoutParams(Ui.dp(this, 64), Ui.dp(this, 64)));
        col.addView(Ui.text(this, test ? "تجربة الأذان" : "حان الآن وقت الصلاة", 20, Ui.GOLD, Fonts.regular(this)), Ui.wrap(this, 14));
        col.addView(Ui.text(this, Today.NAMES[prayer], 78, Color.WHITE, Fonts.medium(this)), Ui.wrap(this, 6));
        String when = t.clock(System.currentTimeMillis()) + " " + t.amPm(System.currentTimeMillis());
        col.addView(Ui.text(this, p.cityAr() + "  ·  " + when + "  ·  " + t.hijri(), 24, 0xCCFFFFFF, Fonts.regular(this)), Ui.wrap(this, 18));
        col.addView(Ui.goldRule(this, 380), Ui.rule(this, 380, 26));
        TextView v = Ui.text(this, "إِنَّ ٱلصَّلَوٰةَ كَانَتْ عَلَى ٱلْمُؤْمِنِينَ كِتَٰبًا مَّوْقُوتًا", 40, 0xFFF3E7C9, Fonts.quran(this));
        col.addView(v, Ui.wrap(this, 26));
        col.addView(Ui.text(this, "سورة النساء ١٠٣", 20, Ui.GOLD_DIM, Fonts.regular(this)), Ui.wrap(this, 10));

        TextView hint = Ui.text(this, "اضغط «رجوع» أو «خروج» لإيقاف الأذان والعودة إلى ما كنت تشاهده", 19, 0x99FFFFFF, Fonts.regular(this));
        FrameLayout.LayoutParams hl = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        hl.bottomMargin = Ui.dp(this, 36);
        root.addView(hint, hl);
        return root;
    }

    private void play(int prayer) {
        Prefs p = new Prefs(this);
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build();
        focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attrs).setOnAudioFocusChangeListener(ch -> { }).build();
        audio.requestAudioFocus(focus);

        if (p.volume() >= 0) {
            savedVolume = audio.getStreamVolume(AudioManager.STREAM_MUSIC);
            int max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, Math.max(1, max * p.volume() / 100), 0);
        }

        String voice = prayer == PrayerCalc.FAJR && !p.fajrVoice().isEmpty() ? p.fajrVoice() : p.voice();
        try {
            player = new MediaPlayer();
            player.setAudioAttributes(attrs);
            if (!Voices.open(this, voice, player)) {
                Log.w(Scheduler.TAG, "no adhan recording installed; the screen stays for a minute in silence");
                player.release();
                player = null;
                handler.postDelayed(this::finishAdhan, 60000);
                return;
            }
            player.setOnCompletionListener(mp -> finishAdhan());
            player.setOnErrorListener((mp, what, extra) -> { finishAdhan(); return true; });
            player.prepare();
            player.start();
        } catch (Exception e) {
            Log.w(Scheduler.TAG, "vendor player refused the adhan, decoding it ourselves", e);
            if (player != null) { player.release(); player = null; }
            File f = Voices.file(this, voice);
            if (f != null) {
                decoder = new DecodePlayer();
                decoder.start(f.getAbsolutePath(), attrs, this::finishAdhan);
            } else {
                handler.postDelayed(this::finishAdhan, 30000);
            }
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        Log.i(Scheduler.TAG, "adhan key " + keyCode + " scan " + event.getScanCode());
        switch (keyCode) {
            case KeyEvent.KEYCODE_BACK:
            case KeyEvent.KEYCODE_ESCAPE:
            case KeyEvent.KEYCODE_HOME:
            case KeyEvent.KEYCODE_TV:
            case KeyEvent.KEYCODE_MEDIA_STOP:
                finishAdhan();
                return true;
            default:
                return true;   // the adhan has the screen: other keys wait until it ends
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Leaving by any other way (the Home key, another app) also ends the adhan.
        finishAdhan();
    }

    private void finishAdhan() {
        if (done) return;
        done = true;
        handler.removeCallbacksAndMessages(null);
        if (decoder != null) { decoder.stop(); decoder = null; }
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) {}
            player.release();
            player = null;
        }
        if (audio != null) {
            if (savedVolume >= 0) audio.setStreamVolume(AudioManager.STREAM_MUSIC, savedVolume, 0);
            if (focus != null) audio.abandonAudioFocusRequest(focus);
        }
        if (!isFinishing()) finish();
        overridePendingTransition(0, 0);
    }
}
