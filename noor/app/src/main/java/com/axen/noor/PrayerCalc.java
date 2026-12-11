package com.axen.noor;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * Offline prayer times, after the PrayTimes.org algorithm (sun position from the Julian date,
 * hour angles for the twilight angles, Asr from the shadow ratio). Times are minutes after local
 * midnight in the city's own time zone.
 */
final class PrayerCalc {
    static final int FAJR = 0, SUNRISE = 1, DHUHR = 2, ASR = 3, MAGHRIB = 4, ISHA = 5;

    /** A calculation method: Fajr angle, Isha angle (or minutes after Maghrib), Maghrib angle/minutes. */
    static final class Method {
        final String id, nameAr;
        final double fajr, isha, maghrib;
        final boolean ishaMinutes, maghribAngle;

        Method(String id, String nameAr, double fajr, double isha, boolean ishaMinutes, double maghrib, boolean maghribAngle) {
            this.id = id; this.nameAr = nameAr; this.fajr = fajr; this.isha = isha;
            this.ishaMinutes = ishaMinutes; this.maghrib = maghrib; this.maghribAngle = maghribAngle;
        }
    }

    static final Method[] METHODS = {
            new Method("makkah", "أم القرى (السعودية)", 18.5, 90, true, 0, false),
            new Method("egypt", "الهيئة المصرية العامة للمساحة", 19.5, 17.5, false, 0, false),
            new Method("mwl", "رابطة العالم الإسلامي", 18, 17, false, 0, false),
            new Method("dubai", "الإمارات (الهيئة العامة للشؤون الإسلامية)", 18.2, 18.2, false, 0, false),
            new Method("kuwait", "الكويت", 18, 17.5, false, 0, false),
            new Method("qatar", "قطر", 18, 90, true, 0, false),
            new Method("gulf", "منطقة الخليج", 19.5, 90, true, 0, false),
            new Method("jordan", "الأردن", 18, 18, false, 0, false),
            new Method("morocco", "المغرب", 19, 17, false, 0, false),
            new Method("algeria", "الجزائر", 18, 17, false, 0, false),
            new Method("tunisia", "تونس", 18, 18, false, 0, false),
            new Method("turkey", "تركيا (رئاسة الشؤون الدينية)", 18, 17, false, 0, false),
            new Method("karachi", "جامعة العلوم الإسلامية بكراتشي", 18, 18, false, 0, false),
            new Method("isna", "أمريكا الشمالية (ISNA)", 15, 15, false, 0, false),
            new Method("singapore", "سنغافورة وماليزيا وإندونيسيا", 20, 18, false, 0, false),
            new Method("france", "فرنسا", 12, 12, false, 0, false),
            new Method("russia", "روسيا", 16, 15, false, 0, false),
            new Method("tehran", "طهران", 17.7, 14, false, 4.5, true),
    };

    static Method method(String id) {
        for (Method m : METHODS) if (m.id.equals(id)) return m;
        return METHODS[2];
    }

    /** The method each country's own authority uses; the rest get the Muslim World League. */
    static String methodForCountry(String cc) {
        switch (cc) {
            case "SA": return "makkah";
            case "AE": return "dubai";
            case "KW": return "kuwait";
            case "QA": return "qatar";
            case "BH": case "OM": return "gulf";
            case "EG": case "SD": case "LY": case "SY": case "LB": case "IQ": case "PS": case "YE": case "SO": case "DJ":
                return "egypt";
            case "JO": return "jordan";
            case "MA": return "morocco";
            case "DZ": return "algeria";
            case "TN": return "tunisia";
            case "TR": return "turkey";
            case "PK": case "IN": case "BD": case "AF": return "karachi";
            case "US": case "CA": return "isna";
            case "MY": case "ID": case "SG": case "BN": return "singapore";
            case "FR": return "france";
            case "RU": return "russia";
            case "IR": return "tehran";
            default: return "mwl";
        }
    }

    /** 2 for the Hanafi Asr (shadow twice the object), 1 for the majority. */
    static int asrFactorForCountry(String cc) {
        switch (cc) {
            case "PK": case "IN": case "BD": case "AF": return 2;
            default: return 1;
        }
    }

    /** Minutes after local midnight for Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha on that date. */
    static int[] compute(int year, int month, int day, double lat, double lng, TimeZone tz,
                         Method m, int asrFactor, boolean ramadan) {
        Calendar noon = Calendar.getInstance(tz);
        noon.clear();
        noon.set(year, month - 1, day, 12, 0, 0);
        double tzHours = tz.getOffset(noon.getTimeInMillis()) / 3600000.0;
        double jd = julian(year, month, day) - lng / (15 * 24.0);

        double[] t = {5, 6, 12, 13, 18, 18, 20};   // fajr, sunrise, dhuhr, asr, sunset, maghrib, isha
        for (int iter = 0; iter < 2; iter++) {
            double[] p = new double[7];
            for (int i = 0; i < 7; i++) p[i] = t[i] / 24.0;
            t[0] = sunAngleTime(jd, m.fajr, p[0], lat, true);
            t[1] = sunAngleTime(jd, 0.833, p[1], lat, true);
            t[2] = midDay(jd, p[2]);
            t[3] = asrTime(jd, asrFactor, p[3], lat);
            t[4] = sunAngleTime(jd, 0.833, p[4], lat, false);
            t[5] = m.maghribAngle ? sunAngleTime(jd, m.maghrib, p[5], lat, false) : t[4] + m.maghrib / 60.0;
            t[6] = m.ishaMinutes ? t[5] + (m.isha + (ramadan && m.id.equals("makkah") ? 30 : 0)) / 60.0
                    : sunAngleTime(jd, m.isha, p[6], lat, false);
        }
        // Night portions for high latitudes, where the sun never reaches the angle.
        double night = 24 - t[4] + t[1];
        if (Double.isNaN(t[0])) t[0] = t[1] - night / 7;
        if (Double.isNaN(t[6])) t[6] = t[4] + night / 7;

        int[] out = new int[6];
        int[] map = {0, 1, 2, 3, 5, 6};
        for (int i = 0; i < 6; i++) {
            double h = t[map[i]] + tzHours - lng / 15.0;
            out[i] = (int) Math.round(fixHour(h) * 60) % (24 * 60);
        }
        return out;
    }

    private static double julian(int year, int month, int day) {
        if (month <= 2) { year -= 1; month += 12; }
        double a = Math.floor(year / 100.0);
        double b = 2 - a + Math.floor(a / 4.0);
        return Math.floor(365.25 * (year + 4716)) + Math.floor(30.6001 * (month + 1)) + day + b - 1524.5;
    }

    /** {declination, equation of time} for a Julian date. */
    private static double[] sunPosition(double jd) {
        double d = jd - 2451545.0;
        double g = fixAngle(357.529 + 0.98560028 * d);
        double q = fixAngle(280.459 + 0.98564736 * d);
        double l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g));
        double e = 23.439 - 0.00000036 * d;
        double ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0;
        double eqt = q / 15.0 - fixHour(ra);
        double decl = darcsin(dsin(e) * dsin(l));
        return new double[]{decl, eqt};
    }

    private static double midDay(double jd, double time) {
        double eqt = sunPosition(jd + time)[1];
        return fixHour(12 - eqt);
    }

    private static double sunAngleTime(double jd, double angle, double time, double lat, boolean ccw) {
        double decl = sunPosition(jd + time)[0];
        double noon = midDay(jd, time);
        double t = darccos((-dsin(angle) - dsin(decl) * dsin(lat)) / (dcos(decl) * dcos(lat))) / 15.0;
        return noon + (ccw ? -t : t);
    }

    private static double asrTime(double jd, int factor, double time, double lat) {
        double decl = sunPosition(jd + time)[0];
        double angle = -darccot(factor + dtan(Math.abs(lat - decl)));
        return sunAngleTime(jd, angle, time, lat, false);
    }

    private static double dsin(double d) { return Math.sin(Math.toRadians(d)); }
    private static double dcos(double d) { return Math.cos(Math.toRadians(d)); }
    private static double dtan(double d) { return Math.tan(Math.toRadians(d)); }
    private static double darcsin(double x) { return Math.toDegrees(Math.asin(x)); }
    private static double darccos(double x) { return Math.toDegrees(Math.acos(x)); }
    private static double darctan2(double y, double x) { return Math.toDegrees(Math.atan2(y, x)); }
    private static double darccot(double x) { return Math.toDegrees(Math.atan(1 / x)); }
    private static double fixAngle(double a) { a = a - 360 * Math.floor(a / 360); return a < 0 ? a + 360 : a; }
    private static double fixHour(double a) { a = a - 24 * Math.floor(a / 24); return a < 0 ? a + 24 : a; }

    private PrayerCalc() {}
}
