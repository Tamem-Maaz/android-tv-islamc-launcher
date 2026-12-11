# Noor internals

Gradle project in `noor/` (AGP 8.5.2, compileSdk/targetSdk 34, minSdk 26). It is built with cleanyourtv's
`tools/docker-build.sh addons/noor` after `setup_workspace.sh` copies it into `addons/noor`. The release build
is minified and signed with the debug key, because it is sideloaded.

## Classes (`app/src/main/java/com/axen/noor/`)

| Class | Role |
|---|---|
| `PrayerCalc` | PrayTimes.org algorithm, two iterations. Methods: makkah (Umm al-Qura, Isha 90 min, +30 in Ramadan), egypt, mwl, dubai, kuwait, qatar, gulf, jordan, morocco, algeria, tunisia, turkey, karachi, isna, singapore, france, russia, tehran. `methodForCountry`, `asrFactorForCountry` (Hanafi for PK, IN, BD, AF) |
| `Today` | The day's times (epoch ms), next prayer, countdown text, Hijri date (ICU Umm al-Qura), Ramadan card, `period()` (fajr/day/maghrib/night), Arabic-Indic digits |
| `Places` | `assets/countries.tsv` (172) and `cities.tsv` (8,221: every Arab city of 5,000+ people, plus cities of 100k+ elsewhere) |
| `Prefs` | SharedPreferences "noor". Keys: country, city_ar/en, lat, lon, tz, method, asr, alert_at, alert_before, adhan, adhan_mask, voice, fajr_voice, volume, adhkar_remind |
| `Content` | Picks a verse (Tanzil Uthmani, verbatim) or a hadith (forty Nawawi plus 40 Qudsi), seeded by time slot |
| `Adhkar` | `assets/adhkar.json` (21 entries: morning/evening/both, the evening wording, count, source); Quran passages are pulled from the Tanzil file. Due times: morning Fajr→Dhuhr, evening Asr→Isha; reminder `REMIND_AFTER` = 30 min |
| `Weather` | Open-Meteo, cached 30 min. The only INTERNET use |
| `StateProvider` | `content://com.axen.noor.state/today` key/value rows (below). Also arms the alarms on first query |
| `Scheduler` | One exact alarm at a time: KIND_BEFORE (banner N minutes ahead), KIND_AT (adhan or banner), KIND_ADHKAR (reminder). Re-armed on boot, time change and package update |
| `Banner` | A `TYPE_APPLICATION_OVERLAY` pill at top centre for 10 s, with no focus |
| `AdhanActivity` | Full screen, `AUDIOFOCUS_GAIN_TRANSIENT` (so other apps pause and resume), optional volume, BACK/ESC/HOME/TV/STOP end it. Falls back to `DecodePlayer` |
| `DecodePlayer` | MediaExtractor → Android's software decoder → AudioTrack, for files the vendor player refuses |
| `Voices` | Recordings in `files/adhan/` or `assets/adhan/`; Arabic labels for known ids; `makkah.*` is the default |
| `NoorDream` | Screensaver: verse/hadith or adhkar each minute, clock, Hijri date, next prayer; drifts against burn-in |
| `SettingsActivity` | The Arabic settings list (place, method, Asr, alerts, adhkar, adhan, voices, volume, tests, screensaver) |
| `AdhkarActivity` | Reader: OK counts, ◀ ▶ move between adhkar, ▲ ▼ switch morning/evening. It has its own launcher tile "الأذكار" |
| `Ui`, `Fonts` | The green glow, gold, the eight-pointed star; Plex and Amiri |

## Provider keys

`city, clock, clock_ampm, fajr…isha (+ _ampm), sunrise, next, next_name, countdown, weekday, gregorian, hijri,
period, ramadan_title/value/note, verse_kind/text/ref/quran, adhkar (when due), weather_temp/text/hilo/icon`.
The launcher reads these keys by name, so add keys freely but don't rename them.

## Useful commands

```bash
# The receiver can be fired by hand: kind 1 banner, 2 adhan, 3 adhkar reminder; prayer 0,2,3,4,5
adb shell 'am broadcast -n com.axen.noor/.Scheduler\$Receiver -a com.axen.noor.ALARM --ei kind 2 --ei prayer 5 --ez test true'
adb shell am start -a com.axen.noor.SETTINGS
adb shell am start -n com.axen.noor/.AdhkarActivity
adb shell am start -n com.android.systemui/.Somnambulator      # screensaver now
adb logcat -s Noor
```

## Rebuilding the data

`data/build_data.py` builds `assets/` (quran-uthmani.txt, hadith.json, countries.tsv, cities.tsv) from:
Tanzil `quran-uthmani.txt`, AhmedBaset/hadith-json `nawawi40.json` + `qudsi40.json`, and GeoNames
`cities5000.txt`, `countryInfo.txt`, `admin1CodesASCII.txt` (Babel is needed for the Arabic country names).
The built assets are already in `noor/`, so rebuild only to change the data.
