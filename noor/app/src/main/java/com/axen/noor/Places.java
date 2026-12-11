package com.axen.noor;

import android.content.Context;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Countries and cities bundled from GeoNames (assets/countries.tsv, assets/cities.tsv). */
final class Places {
    static final class Country {
        final String code, nameAr;
        Country(String code, String nameAr) { this.code = code; this.nameAr = nameAr; }
    }

    static final class City {
        final String country, nameAr, nameEn, tz;
        final double lat, lng;
        City(String[] f) {
            country = f[0]; nameAr = f[1]; nameEn = f[2];
            lat = Double.parseDouble(f[3]); lng = Double.parseDouble(f[4]); tz = f[5];
        }
    }

    static List<Country> countries(Context c) {
        List<Country> out = new ArrayList<>();
        for (String[] f : read(c, "countries.tsv")) out.add(new Country(f[0], f[1]));
        return out;
    }

    static List<City> cities(Context c, String country) {
        List<City> out = new ArrayList<>();
        for (String[] f : read(c, "cities.tsv")) if (f[0].equals(country)) out.add(new City(f));
        return out;
    }

    static String countryName(Context c, String code) {
        for (Country k : countries(c)) if (k.code.equals(code)) return k.nameAr;
        return code;
    }

    private static List<String[]> read(Context c, String asset) {
        List<String[]> rows = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getAssets().open(asset), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) if (!line.isEmpty()) rows.add(line.split("\t"));
        } catch (IOException ignored) {
        }
        return rows;
    }

    private Places() {}
}
