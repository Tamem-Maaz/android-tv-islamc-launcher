package com.axen.noor;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.MediaPlayer;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Adhan recordings: MP3 or OGG files in the app's own folder on the TV
 * (/sdcard/Android/data/com.axen.noor/files/adhan/), pushed there by the owner, plus any bundled in assets/adhan.
 * A file's name is its id; the names below give the known ones an Arabic label.
 */
final class Voices {
    static String label(String id) {
        String base = id.replaceAll("\\.[^.]+$", "");
        switch (base) {
            case "makkah": return "الحرم المكي";
            case "makkah-fajr": return "الحرم المكي (أذان الفجر)";
            case "madinah": return "المسجد النبوي";
            case "alafasy": return "مشاري راشد العفاسي";
            case "egypt": return "الأذان المصري";
            case "aqsa": return "المسجد الأقصى";
            case "makkah-maghrib": return "الحرم المكي (أذان المغرب)";
            case "fajr-malmo": return "أذان الفجر (مسجد مالمو)";
            case "istanbul": return "إسطنبول";
            case "morocco": return "مسجد الحسن الثاني (المغرب)";
            case "mahfoudou": return "أذان (محفوظو)";
            case "aaqib-azeez": return "عاقب عزيز";
            default: return base.replace('-', ' ').replace('_', ' ');
        }
    }

    static List<String> all(Context c) {
        List<String> out = new ArrayList<>();
        File dir = dir(c);
        String[] files = dir != null ? dir.list() : null;
        if (files != null) { Arrays.sort(files); for (String f : files) if (audio(f)) out.add(f); }
        try {
            String[] a = c.getAssets().list("adhan");
            if (a != null) for (String f : a) if (audio(f) && !out.contains(f)) out.add(f);
        } catch (Exception ignored) {
        }
        return out;
    }

    /** Points the player at the voice, or the first one there is; false when there is no recording at all. */
    static boolean open(Context c, String id, MediaPlayer mp) throws Exception {
        List<String> all = all(c);
        if (all.isEmpty()) return false;
        String pick = pick(all, id);
        File f = new File(dir(c), pick);
        if (f.isFile()) {
            mp.setDataSource(f.getAbsolutePath());
            return true;
        }
        try (AssetFileDescriptor fd = c.getAssets().openFd("adhan/" + pick)) {
            mp.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
        }
        return true;
    }

    /** The voice's file in the app folder, or null when there is none or it is bundled in assets. */
    static File file(Context c, String id) {
        List<String> all = all(c);
        if (all.isEmpty() || dir(c) == null) return null;
        File f = new File(dir(c), pick(all, id));
        return f.isFile() ? f : null;
    }

    /** The chosen voice, or by default the Haram's (makkah.*), or the first there is. */
    static String pick(List<String> all, String id) {
        if (all.contains(id)) return id;
        for (String f : all) if (f.startsWith("makkah.")) return f;
        return all.get(0);
    }

    static File dir(Context c) {
        File base = c.getExternalFilesDir(null);
        if (base == null) return null;
        File d = new File(base, "adhan");
        //noinspection ResultOfMethodCallIgnored
        d.mkdirs();
        return d;
    }

    private static boolean audio(String f) {
        String l = f.toLowerCase();
        return l.endsWith(".mp3") || l.endsWith(".ogg") || l.endsWith(".webm") || l.endsWith(".oga") || l.endsWith(".m4a") || l.endsWith(".wav");
    }

    private Voices() {}
}
