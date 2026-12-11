package com.axen.noor;

import android.content.Context;
import android.icu.util.IslamicCalendar;
import android.icu.util.ULocale;

import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

/** Today's prayer times for the chosen city, the next prayer, and the Hijri and Ramadan lines. */
final class Today {
    static final String[] NAMES = {"الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"};
    static final String[] WEEKDAYS = {"الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"};
    static final String[] MONTHS = {"يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو",
            "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"};
    static final String[] HIJRI_MONTHS = {"محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى",
            "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"};

    final TimeZone tz;
    final Calendar now;
    /** Epoch millis of each of today's six times (Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha). */
    final long[] at = new long[6];
    /** Tomorrow's Fajr, the next prayer after Isha. */
    final long fajrTomorrow;
    final boolean ramadan;
    final int hijriDay, hijriMonth, hijriYear;

    Today(Context c) { this(new Prefs(c), System.currentTimeMillis()); }

    Today(Prefs p, long nowMillis) {
        tz = TimeZone.getTimeZone(p.tz());
        now = Calendar.getInstance(tz);
        now.setTimeInMillis(nowMillis);

        IslamicCalendar h = hijri(tz, nowMillis);
        hijriDay = h.get(IslamicCalendar.DAY_OF_MONTH);
        hijriMonth = h.get(IslamicCalendar.MONTH);
        hijriYear = h.get(IslamicCalendar.EXTENDED_YEAR);
        ramadan = hijriMonth == IslamicCalendar.RAMADAN;

        PrayerCalc.Method m = PrayerCalc.method(p.methodId());
        int[] mins = PrayerCalc.compute(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH),
                p.lat(), p.lng(), tz, m, p.asrFactor(), ramadan);
        for (int i = 0; i < 6; i++) at[i] = millisAt(now, mins[i], 0);
        Calendar t = (Calendar) now.clone();
        t.add(Calendar.DAY_OF_MONTH, 1);
        int[] tm = PrayerCalc.compute(t.get(Calendar.YEAR), t.get(Calendar.MONTH) + 1, t.get(Calendar.DAY_OF_MONTH),
                p.lat(), p.lng(), tz, m, p.asrFactor(), ramadan);
        fajrTomorrow = millisAt(t, tm[0], 0);
    }

    /** Index of the next of the five prayers (sunrise skipped); 6 means tomorrow's Fajr. */
    int next() {
        long n = now.getTimeInMillis();
        for (int i : new int[]{0, 2, 3, 4, 5}) if (at[i] > n) return i;
        return 6;
    }

    long nextAt() { int i = next(); return i == 6 ? fajrTomorrow : at[i]; }

    String nextName() { int i = next(); return NAMES[i == 6 ? 0 : i]; }

    /** "بعد ساعة و ٣ د", "بعد ٢٩ دقيقة". */
    String countdown() {
        long mins = (nextAt() - now.getTimeInMillis() + 59999) / 60000;
        long hrs = mins / 60, m = mins % 60;
        String s;
        if (hrs == 0) s = m == 1 ? "دقيقة" : (m == 2 ? "دقيقتين" : ar(m) + (m <= 10 ? " دقائق" : " دقيقة"));
        else {
            String hs = hrs == 1 ? "ساعة" : hrs == 2 ? "ساعتين" : ar(hrs) + " ساعات";
            s = m == 0 ? hs : hs + " و " + ar(m) + " د";
        }
        return "بعد " + s;
    }

    /** The time a prayer starts, "٤:٥١". */
    String time(int i) { return clock(at[i]); }

    String suffix(int i) { return amPm(at[i]); }

    String clock(long millis) {
        Calendar c = Calendar.getInstance(tz);
        c.setTimeInMillis(millis);
        int h = c.get(Calendar.HOUR);
        if (h == 0) h = 12;
        return ar(h) + ":" + ar2(c.get(Calendar.MINUTE));
    }

    String amPm(long millis) {
        Calendar c = Calendar.getInstance(tz);
        c.setTimeInMillis(millis);
        return c.get(Calendar.AM_PM) == Calendar.AM ? "ص" : "م";
    }

    String weekday() { return WEEKDAYS[now.get(Calendar.DAY_OF_WEEK) - 1]; }

    /** "٢٣ أكتوبر ٢٠٢٦". */
    String gregorian() {
        return ar(now.get(Calendar.DAY_OF_MONTH)) + " " + MONTHS[now.get(Calendar.MONTH)] + " " + ar(now.get(Calendar.YEAR));
    }

    /** "١٢ جمادى الأولى ١٤٤٨ هـ". */
    String hijri() { return ar(hijriDay) + " " + HIJRI_MONTHS[hijriMonth] + " " + ar(hijriYear) + " هـ"; }

    /** {title, big number, note} for the Ramadan card. */
    String[] ramadanCard() {
        if (ramadan) {
            int left = 30 - hijriDay;
            return new String[]{"رمضان مبارك", ar(hijriDay), "اليوم من رمضان · " + (left > 0 ? "باقٍ " + ar(left) + " يوماً" : "آخر الشهر")};
        }
        Calendar d = (Calendar) now.clone();
        for (int days = 1; days < 400; days++) {
            d.add(Calendar.DAY_OF_MONTH, 1);
            IslamicCalendar h = hijri(tz, d.getTimeInMillis());
            if (h.get(IslamicCalendar.MONTH) == IslamicCalendar.RAMADAN && h.get(IslamicCalendar.DAY_OF_MONTH) == 1) {
                String note = "يوافق " + WEEKDAYS[d.get(Calendar.DAY_OF_WEEK) - 1] + " " + ar(d.get(Calendar.DAY_OF_MONTH))
                        + " " + MONTHS[d.get(Calendar.MONTH)] + " تقريباً";
                return new String[]{"باقٍ على رمضان", ar(days), note};
            }
        }
        return new String[]{"رمضان", "", ""};
    }

    /** fajr, day, maghrib or night: which wallpaper set fits this moment. */
    String period() {
        long n = now.getTimeInMillis();
        if (n >= at[0] && n < at[1] + 45 * 60000L) return "fajr";
        if (n >= at[1] + 45 * 60000L && n < at[4] - 40 * 60000L) return "day";
        if (n >= at[4] - 40 * 60000L && n < at[5]) return "maghrib";
        return "night";
    }

    static IslamicCalendar hijri(TimeZone tz, long millis) {
        IslamicCalendar h = new IslamicCalendar(android.icu.util.TimeZone.getTimeZone(tz.getID()), ULocale.forLocale(new Locale("ar")));
        h.setCalculationType(IslamicCalendar.CalculationType.ISLAMIC_UMALQURA);
        h.setTimeInMillis(millis);
        return h;
    }

    private static long millisAt(Calendar day, int minutes, int sec) {
        Calendar c = (Calendar) day.clone();
        c.set(Calendar.HOUR_OF_DAY, minutes / 60);
        c.set(Calendar.MINUTE, minutes % 60);
        c.set(Calendar.SECOND, sec);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    /** Arabic-Indic digits. */
    static String ar(long n) {
        String s = String.valueOf(n);
        StringBuilder b = new StringBuilder(s.length());
        for (char ch : s.toCharArray()) b.append(ch >= '0' && ch <= '9' ? (char) ('٠' + (ch - '0')) : ch);
        return b.toString();
    }

    static String ar2(int n) { return ar(n / 10) + ar(n % 10); }
}
