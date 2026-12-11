package com.axen.noor;

import android.content.Context;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** The weather for the chosen city from Open-Meteo (no key), fetched at most once every 30 minutes. */
final class Weather {
    private static final long MAX_AGE = 30 * 60000L;

    /** {temperature, condition, high, low, icon} or null before the first fetch. */
    static String[] cached(Context c) {
        Prefs p = new Prefs(c);
        String s = p.sp.getString("weather", null);
        if (s == null) return null;
        try {
            JSONObject o = new JSONObject(s);
            return new String[]{o.getString("t"), o.getString("c"), o.getString("hi"), o.getString("lo"), o.getString("i")};
        } catch (Exception e) {
            return null;
        }
    }

    /** Fetches on a background thread when the cache is old; the provider notifies when it lands. */
    static void refreshIfStale(Context c) {
        Prefs p = new Prefs(c);
        if (System.currentTimeMillis() - p.sp.getLong("weather_at", 0) < MAX_AGE) return;
        p.sp.edit().putLong("weather_at", System.currentTimeMillis()).apply();
        final Context app = c.getApplicationContext();
        new Thread(() -> fetch(app), "noor-weather").start();
    }

    private static void fetch(Context c) {
        Prefs p = new Prefs(c);
        HttpURLConnection h = null;
        try {
            URL u = new URL(String.format(Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code,is_day"
                            + "&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1", p.lat(), p.lng()));
            h = (HttpURLConnection) u.openConnection();
            h.setConnectTimeout(10000);
            h.setReadTimeout(10000);
            InputStream in = h.getInputStream();
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            for (int n; (n = in.read(buf)) > 0; ) b.write(buf, 0, n);
            JSONObject o = new JSONObject(new String(b.toByteArray(), StandardCharsets.UTF_8));
            JSONObject cur = o.getJSONObject("current");
            JSONObject day = o.getJSONObject("daily");
            int code = cur.getInt("weather_code");
            boolean isDay = cur.optInt("is_day", 1) == 1;
            JSONObject out = new JSONObject();
            out.put("t", Today.ar(Math.round(cur.getDouble("temperature_2m"))) + "°");
            out.put("c", condition(code, isDay));
            out.put("hi", Today.ar(Math.round(day.getJSONArray("temperature_2m_max").getDouble(0))) + "°");
            out.put("lo", Today.ar(Math.round(day.getJSONArray("temperature_2m_min").getDouble(0))) + "°");
            out.put("i", icon(code, isDay));
            p.sp.edit().putString("weather", out.toString()).apply();
            StateProvider.notifyChanged(c);
        } catch (Exception e) {
            // Offline: keep the last reading, try again in 30 minutes.
        } finally {
            if (h != null) h.disconnect();
        }
    }

    static String condition(int code, boolean day) {
        if (code == 0) return day ? "مشمس" : "صافٍ";
        if (code <= 2) return "غائم جزئياً";
        if (code == 3) return "غائم";
        if (code == 45 || code == 48) return "ضباب";
        if (code >= 51 && code <= 57) return "رذاذ";
        if (code >= 61 && code <= 67) return "ماطر";
        if (code >= 71 && code <= 77) return "ثلج";
        if (code >= 80 && code <= 82) return "زخات مطر";
        if (code >= 95) return "عاصفة رعدية";
        return "";
    }

    /** sun, moon, cloud, rain, snow, storm: the launcher draws the matching glyph. */
    static String icon(int code, boolean day) {
        if (code <= 1) return day ? "sun" : "moon";
        if (code <= 3 || code == 45 || code == 48) return "cloud";
        if (code >= 71 && code <= 77) return "snow";
        if (code >= 95) return "storm";
        return "rain";
    }

    private Weather() {}
}
