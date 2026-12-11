package com.axen.noor;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A verse of the Quran (Tanzil Uthmani text, shown verbatim) or a hadith (forty Nawawi, forty Qudsi),
 * chosen by time slot so the home card and the screensaver agree on what is showing.
 */
final class Content {
    static final String[] SURAHS = {"الفاتحة", "البقرة", "آل عمران", "النساء", "المائدة", "الأنعام", "الأعراف",
            "الأنفال", "التوبة", "يونس", "هود", "يوسف", "الرعد", "إبراهيم", "الحجر", "النحل", "الإسراء", "الكهف",
            "مريم", "طه", "الأنبياء", "الحج", "المؤمنون", "النور", "الفرقان", "الشعراء", "النمل", "القصص",
            "العنكبوت", "الروم", "لقمان", "السجدة", "الأحزاب", "سبأ", "فاطر", "يس", "الصافات", "ص", "الزمر",
            "غافر", "فصلت", "الشورى", "الزخرف", "الدخان", "الجاثية", "الأحقاف", "محمد", "الفتح", "الحجرات", "ق",
            "الذاريات", "الطور", "النجم", "القمر", "الرحمن", "الواقعة", "الحديد", "المجادلة", "الحشر", "الممتحنة",
            "الصف", "الجمعة", "المنافقون", "التغابن", "الطلاق", "التحريم", "الملك", "القلم", "الحاقة", "المعارج",
            "نوح", "الجن", "المزمل", "المدثر", "القيامة", "الإنسان", "المرسلات", "النبأ", "النازعات", "عبس",
            "التكوير", "الانفطار", "المطففين", "الانشقاق", "البروج", "الطارق", "الأعلى", "الغاشية", "الفجر", "البلد",
            "الشمس", "الليل", "الضحى", "الشرح", "التين", "العلق", "القدر", "البينة", "الزلزلة", "العاديات",
            "القارعة", "التكاثر", "العصر", "الهمزة", "الفيل", "قريش", "الماعون", "الكوثر", "الكافرون", "النصر",
            "المسد", "الإخلاص", "الفلق", "الناس"};

    static final class Item {
        /** "قال الله تعالى", "حديث قدسي" or "حديث نبوي". */
        final String kind, text, source, ref;
        final boolean quran;

        Item(String kind, String text, String source, String ref, boolean quran) {
            this.kind = kind; this.text = text; this.source = source; this.ref = ref; this.quran = quran;
        }
    }

    private static List<Item> verses, hadith;

    /** maxLen bounds the text so it fits: about 170 characters on the home card, 420 on the screensaver. */
    static synchronized Item pick(Context c, long slot, int maxLen) {
        load(c);
        Random r = new Random(slot * 7919L + maxLen);
        boolean wantHadith = r.nextInt(3) == 0;   // two verses for each hadith
        for (int tries = 0; tries < 400; tries++) {
            List<Item> pool = wantHadith && tries < 200 && !hadith.isEmpty() ? hadith : verses;
            Item it = pool.get(r.nextInt(pool.size()));
            int len = it.text.length();
            if (len <= maxLen && len >= Math.min(40, maxLen / 3)) return it;
        }
        return verses.get(0);
    }

    private static void load(Context c) {
        if (verses != null) return;
        verses = new ArrayList<>();
        hadith = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getAssets().open("quran-uthmani.txt"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                String[] f = line.split("\\|", 3);
                if (f.length < 3 || line.startsWith("#")) continue;
                int sura = Integer.parseInt(f[0]), aya = Integer.parseInt(f[1]);
                if (aya == 1) continue;   // the first verses carry the basmala in this text
                String text = f[2] + " ﴿" + Today.ar(aya) + "﴾";
                verses.add(new Item("قال الله تعالى", text, "", "سورة " + SURAHS[sura - 1] + " " + Today.ar(sura) + ":" + Today.ar(aya), true));
            }
        } catch (IOException ignored) {
        }
        try (InputStream in = c.getAssets().open("hadith.json")) {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            for (int n; (n = in.read(buf)) > 0; ) b.write(buf, 0, n);
            JSONArray a = new JSONArray(new String(b.toByteArray(), StandardCharsets.UTF_8));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                hadith.add(new Item(o.getString("kind"), o.getString("text"), o.getString("source"), o.getString("ref"), false));
            }
        } catch (Exception ignored) {
        }
    }

    private Content() {}
}
