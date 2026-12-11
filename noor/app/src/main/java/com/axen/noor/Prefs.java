package com.axen.noor;

import android.content.Context;
import android.content.SharedPreferences;

/** The owner's choices. Defaults: Abha, Saudi Arabia, alerts on, adhan on for all five prayers. */
final class Prefs {
    static final String NAME = "noor";

    final SharedPreferences sp;

    Prefs(Context c) { sp = c.getSharedPreferences(NAME, Context.MODE_PRIVATE); }

    String country() { return sp.getString("country", "SA"); }
    String cityAr() { return sp.getString("city_ar", "أبها"); }
    String cityEn() { return sp.getString("city_en", "Abha"); }
    double lat() { return Double.longBitsToDouble(sp.getLong("lat", Double.doubleToLongBits(18.2164))); }
    double lng() { return Double.longBitsToDouble(sp.getLong("lng", Double.doubleToLongBits(42.5053))); }
    String tz() { return sp.getString("tz", "Asia/Riyadh"); }

    /** "auto" follows the country. */
    String methodChoice() { return sp.getString("method", "auto"); }
    String methodId() {
        String m = methodChoice();
        return m.equals("auto") ? PrayerCalc.methodForCountry(country()) : m;
    }
    /** "auto", "1" (majority) or "2" (Hanafi). */
    String asrChoice() { return sp.getString("asr", "auto"); }
    int asrFactor() {
        String a = asrChoice();
        return a.equals("auto") ? PrayerCalc.asrFactorForCountry(country()) : Integer.parseInt(a);
    }

    boolean alertAtTime() { return sp.getBoolean("alert_at", true); }
    /** Minutes before the prayer for the small banner; 0 is off. */
    int alertBefore() { return sp.getInt("alert_before", 10); }

    boolean adhkarRemind() { return sp.getBoolean("adhkar_remind", true); }

    boolean adhanOn() { return sp.getBoolean("adhan", true); }
    /** Bit i set: an adhan for prayer i (0 Fajr, 2 Dhuhr, 3 Asr, 4 Maghrib, 5 Isha). */
    int adhanMask() { return sp.getInt("adhan_mask", (1) | (1 << 2) | (1 << 3) | (1 << 4) | (1 << 5)); }
    String voice() { return sp.getString("voice", ""); }
    String fajrVoice() { return sp.getString("fajr_voice", ""); }
    /** -1 keeps the TV's volume, otherwise a percent of the maximum while the adhan plays. */
    int volume() { return sp.getInt("volume", -1); }

    void setCity(Places.City c) {
        sp.edit().putString("country", c.country).putString("city_ar", c.nameAr).putString("city_en", c.nameEn)
                .putLong("lat", Double.doubleToLongBits(c.lat)).putLong("lng", Double.doubleToLongBits(c.lng))
                .putString("tz", c.tz).remove("weather").apply();
    }
}
