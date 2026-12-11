package com.axen.noor;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

/**
 * What the home screen shows, as key/value rows: content://com.axen.noor.state/today.
 * Nothing private is in it (the city, the prayer times, a verse, the weather), so it is readable by any app.
 */
public class StateProvider extends ContentProvider {
    static final Uri URI = Uri.parse("content://com.axen.noor.state/today");
    /** A new verse or hadith on the home card every ten minutes. */
    static final long HOME_SLOT = 10 * 60000L;

    private static boolean armed;

    @Override public boolean onCreate() { return true; }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
        Context c = getContext();
        Prefs p = new Prefs(c);
        Today t = new Today(p, System.currentTimeMillis());
        MatrixCursor m = new MatrixCursor(new String[]{"key", "value"});
        m.addRow(new Object[]{"city", p.cityAr()});
        long now = System.currentTimeMillis();
        m.addRow(new Object[]{"clock", t.clock(now)});
        m.addRow(new Object[]{"clock_ampm", t.amPm(now)});
        String[] keys = {"fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha"};
        for (int i = 0; i < 6; i++) {
            m.addRow(new Object[]{keys[i], t.time(i)});
            m.addRow(new Object[]{keys[i] + "_ampm", t.suffix(i)});
        }
        int next = t.next();
        m.addRow(new Object[]{"next", next == 6 ? "fajr" : keys[next]});
        m.addRow(new Object[]{"next_name", t.nextName()});
        m.addRow(new Object[]{"countdown", t.countdown()});
        m.addRow(new Object[]{"weekday", t.weekday()});
        m.addRow(new Object[]{"gregorian", t.gregorian()});
        m.addRow(new Object[]{"hijri", t.hijri()});
        m.addRow(new Object[]{"period", t.period()});
        String[] r = t.ramadanCard();
        m.addRow(new Object[]{"ramadan_title", r[0]});
        m.addRow(new Object[]{"ramadan_value", r[1]});
        m.addRow(new Object[]{"ramadan_note", r[2]});
        Adhkar.Item dh = Adhkar.pick(c, t, now, 130);
        if (dh != null) {
            // Morning or evening adhkar time: the card shows them in turn instead of a verse.
            m.addRow(new Object[]{"verse_kind", Adhkar.title(Adhkar.due(t, now)) + (dh.title.isEmpty() ? "" : "  ·  " + dh.title)});
            m.addRow(new Object[]{"verse_text", dh.text});
            m.addRow(new Object[]{"verse_ref", arabicDigits(Adhkar.shortRef(dh))});
            m.addRow(new Object[]{"verse_quran", dh.quran ? "1" : "0"});
            m.addRow(new Object[]{"adhkar", Adhkar.due(t, now)});
        } else {
        Content.Item it = Content.pick(c, now / HOME_SLOT, 260);
        m.addRow(new Object[]{"verse_kind", it.kind});
        m.addRow(new Object[]{"verse_text", it.text});
        String ref = it.quran ? it.ref : (it.source.isEmpty() ? it.ref : it.source + " · " + it.ref);
        m.addRow(new Object[]{"verse_ref", arabicDigits(ref)});
        m.addRow(new Object[]{"verse_quran", it.quran ? "1" : "0"});
        }
        String[] w = Weather.cached(c);
        if (w != null) {
            m.addRow(new Object[]{"weather_temp", w[0]});
            m.addRow(new Object[]{"weather_text", w[1]});
            m.addRow(new Object[]{"weather_hilo", "العظمى " + w[2] + "  الصغرى " + w[3]});
            m.addRow(new Object[]{"weather_icon", w[4]});
        }
        Weather.refreshIfStale(c);
        if (!armed) { armed = true; Scheduler.scheduleNext(c); }   // the alarms survive app updates this way too
        m.setNotificationUri(c.getContentResolver(), URI);
        return m;
    }

    static String arabicDigits(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (char ch : s.toCharArray()) b.append(ch >= '0' && ch <= '9' ? (char) ('\u0660' + ch - '0') : ch);
        return b.toString();
    }

    static void notifyChanged(Context c) { c.getContentResolver().notifyChange(URI, null); }

    @Override public String getType(Uri uri) { return "vnd.android.cursor.dir/vnd.com.axen.noor.state"; }
    @Override public Uri insert(Uri uri, ContentValues v) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
