package com.axen.noor;

import android.content.Context;
import android.graphics.Typeface;

/** IBM Plex Sans Arabic for the interface, Amiri Quran for verses and hadith (both SIL OFL). */
final class Fonts {
    private static Typeface regular, medium, light, quran;

    static Typeface regular(Context c) { return regular != null ? regular : (regular = load(c, R.font.plex_regular)); }
    static Typeface medium(Context c) { return medium != null ? medium : (medium = load(c, R.font.plex_medium)); }
    static Typeface light(Context c) { return light != null ? light : (light = load(c, R.font.plex_light)); }
    static Typeface quran(Context c) { return quran != null ? quran : (quran = load(c, R.font.amiri_quran)); }

    private static Typeface load(Context c, int id) {
        try {
            return c.getResources().getFont(id);
        } catch (Exception e) {
            return Typeface.DEFAULT;
        }
    }

    private Fonts() {}
}
