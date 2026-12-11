package com.axen.noor;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/**
 * One exact alarm at a time: the next banner (N minutes before) or the next prayer time.
 * Each alarm fires {@link Receiver}, which shows the banner or the adhan and sets the following alarm.
 */
final class Scheduler {
    static final String TAG = "Noor";
    static final String ACTION = "com.axen.noor.ALARM";
    static final String EXTRA_KIND = "kind", EXTRA_PRAYER = "prayer", EXTRA_TEST = "test";
    static final int KIND_BEFORE = 1, KIND_AT = 2, KIND_ADHKAR = 3;

    static void scheduleNext(Context c) {
        Prefs p = new Prefs(c);
        long now = System.currentTimeMillis();
        long best = Long.MAX_VALUE;
        int kind = 0, prayer = -1;
        for (int day = 0; day < 2 && best == Long.MAX_VALUE; day++) {
            Today t = new Today(p, now + day * 86400000L);
            for (int i : new int[]{0, 2, 3, 4, 5}) {
                long at = t.at[i];
                if (p.alertBefore() > 0) {
                    long before = at - p.alertBefore() * 60000L;
                    if (before > now + 1000 && before < best) { best = before; kind = KIND_BEFORE; prayer = i; }
                }
                if ((p.alertAtTime() || p.adhanOn()) && at > now + 1000 && at < best) { best = at; kind = KIND_AT; prayer = i; }
                // Half an hour after Fajr and Asr: time for the morning or evening adhkar.
                if (p.adhkarRemind() && (i == 0 || i == 3)) {
                    long dh = at + Adhkar.REMIND_AFTER;
                    if (dh > now + 1000 && dh < best) { best = dh; kind = KIND_ADHKAR; prayer = i; }
                }
            }
        }
        if (best == Long.MAX_VALUE) return;
        set(c, best, kind, prayer, false, 0);
        Log.i(TAG, "next alarm kind=" + kind + " prayer=" + prayer + " in " + (best - now) / 1000 + "s");
    }

    /** A test that rings in delaySeconds, as the real one would, so it can be tried over a playing app. */
    static void scheduleTest(Context c, int kind, int delaySeconds) {
        set(c, System.currentTimeMillis() + delaySeconds * 1000L, kind, new Today(c).next() % 6, true, 1);
    }

    private static void set(Context c, long at, int kind, int prayer, boolean test, int requestCode) {
        Intent i = new Intent(c, Receiver.class).setAction(ACTION)
                .putExtra(EXTRA_KIND, kind).putExtra(EXTRA_PRAYER, prayer).putExtra(EXTRA_TEST, test);
        PendingIntent pi = PendingIntent.getBroadcast(c, requestCode, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
    }

    /** Fires the banner or the adhan, then arms the next alarm. */
    public static class Receiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context c, Intent intent) {
            String a = intent.getAction();
            if (!ACTION.equals(a)) {   // boot, time or time zone change, update
                scheduleNext(c);
                return;
            }
            Prefs p = new Prefs(c);
            int kind = intent.getIntExtra(EXTRA_KIND, KIND_AT);
            int prayer = intent.getIntExtra(EXTRA_PRAYER, 0);
            boolean test = intent.getBooleanExtra(EXTRA_TEST, false);
            String name = Today.NAMES[prayer];
            if (kind == KIND_ADHKAR) {
                Banner.show(c, "حان وقت " + (prayer == 0 ? "أذكار الصباح" : "أذكار المساء") + "  ·  افتح «الأذكار»");
            } else if (kind == KIND_BEFORE) {
                Banner.show(c, name + " بعد " + Today.ar(Math.max(1, p.alertBefore())) + (p.alertBefore() <= 10 ? " دقائق" : " دقيقة"));
            } else {
                boolean adhan = p.adhanOn() && (test || (p.adhanMask() & (1 << prayer)) != 0);
                if (adhan) AdhanActivity.start(c, prayer, test);
                else if (p.alertAtTime() || test) Banner.show(c, "حان الآن وقت صلاة " + name);
            }
            if (!test) scheduleNext(c);
            StateProvider.notifyChanged(c);
        }
    }

    private Scheduler() {}
}
