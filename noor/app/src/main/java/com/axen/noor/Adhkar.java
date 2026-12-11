package com.axen.noor;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Morning and evening adhkar (assets/adhkar.json), with the Quran passages read verbatim from the Tanzil text.
 * Their times: the morning ones from Fajr until Dhuhr, the evening ones from Asr until Isha.
 */
final class Adhkar {
    static final String MORNING = "morning", EVENING = "evening";
    /** The reminder comes this long after the prayer, once it has been prayed. */
    static final long REMIND_AFTER = 30 * 60000L;

    static final class Item {
        final String title, text, source;
        final int count;
        final boolean quran;

        Item(String title, String text, String source, int count, boolean quran) {
            this.title = title; this.text = text; this.source = source; this.count = count; this.quran = quran;
        }

        /** "مرة واحدة", "٣ مرات", "١٠٠ مرة". */
        String times() {
            if (count <= 1) return "مرة واحدة";
            if (count == 2) return "مرتان";
            return Today.ar(count) + (count <= 10 ? " مرات" : " مرة");
        }
    }

    private static List<Item> morning, evening;

    /** morning, evening or null: which adhkar are due now. */
    static String due(Today t, long now) {
        if (now >= t.at[0] && now < t.at[2]) return MORNING;
        if (now >= t.at[3] && now < t.at[5]) return EVENING;
        return null;
    }

    /** The set to open the reader on: the one due, else the next to come (evening from Dhuhr until Fajr). */
    static String current(Today t, long now) {
        String d = due(t, now);
        // Between Dhuhr and Asr the evening ones come next; at night they may still be read until Fajr.
        return d != null ? d : EVENING;
    }

    /** The adhkar due now that fit in maxLen characters, one per minute in turn; null outside their times. */
    static Item pick(Context c, Today t, long now, int maxLen) {
        String which = due(t, now);
        if (which == null) return null;
        List<Item> fit = new ArrayList<>();
        for (Item it : list(c, which)) if (it.text.length() <= maxLen) fit.add(it);
        return fit.isEmpty() ? null : fit.get((int) ((now / 60000L) % fit.size()));
    }

    /** "٣ مرات · رواه مسلم": the count and the source's last part (who reported it). */
    static String shortRef(Item it) {
        String src = it.source;
        int dot = src.lastIndexOf('·');
        if (dot >= 0) src = src.substring(dot + 1).trim();
        return src.isEmpty() ? it.times() : it.times() + "  ·  " + src;
    }

    static String title(String which) { return MORNING.equals(which) ? "أذكار الصباح" : "أذكار المساء"; }

    static synchronized List<Item> list(Context c, String which) {
        if (morning == null) load(c);
        return MORNING.equals(which) ? morning : evening;
    }

    private static void load(Context c) {
        morning = new ArrayList<>();
        evening = new ArrayList<>();
        Map<String, String> quran = quran(c);
        try (InputStream in = c.getAssets().open("adhkar.json")) {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            for (int n; (n = in.read(buf)) > 0; ) b.write(buf, 0, n);
            JSONArray a = new JSONArray(new String(b.toByteArray(), StandardCharsets.UTF_8));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                String when = o.getString("when");
                String title = o.optString("title", "");
                int count = o.optInt("count", 1);
                String source = o.optString("source", "");
                JSONArray q = o.optJSONArray("quran");
                String text, textE;
                boolean isQuran = q != null;
                if (isQuran) {
                    StringBuilder s = new StringBuilder(o.optString("pre", ""));
                    for (int k = 0; k < q.length(); k++) {
                        JSONArray r = q.getJSONArray(k);
                        int sura = r.getInt(0);
                        if (k > 0 || s.length() > 0) s.append(q.length() > 1 ? "\n" : " ");
                        for (int aya = r.getInt(1); aya <= r.getInt(2); aya++) {
                            String v = quran.get(sura + "|" + aya);
                            if (v != null) s.append(v).append(" ﴿").append(Today.ar(aya)).append("﴾ ");
                        }
                    }
                    text = textE = s.toString().trim();
                } else {
                    text = o.getString("text");
                    textE = o.optString("text_e", text);
                }
                if (!when.equals("e")) morning.add(new Item(title, text, source, count, isQuran));
                if (!when.equals("m")) evening.add(new Item(title, textE, source, count, isQuran));
            }
        } catch (Exception ignored) {
        }
    }

    /** Only the verses adhkar.json asks for, so the 1.3 MB text is not kept in memory. */
    private static Map<String, String> quran(Context c) {
        Map<String, String> m = new HashMap<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getAssets().open("quran-uthmani.txt"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (!(line.startsWith("2|") || line.startsWith("112|") || line.startsWith("113|") || line.startsWith("114|"))) continue;
                String[] f = line.split("\\|", 3);
                if (f.length == 3) m.put(f[0] + "|" + f[1], f[2]);
            }
        } catch (Exception ignored) {
        }
        return m;
    }

    private Adhkar() {}
}
