# What the launcher patch changes

`launcher-patch/noor-panel.patch` applies to cleanyourtv at `launcher-patch/BASE_COMMIT`. When Noor is not
installed the launcher looks exactly as before: everything is gated on `NoorPanel.available()`.

| File | Change |
|---|---|
| `NoorPanel.java` (new) | Builds the RTL panel in code, mirrored by hand because the launcher has no `supportsRtl`. It contains: the clock with ص/م, the dates and the weather; five prayer cards (Fajr on the right; the next prayer green with a countdown chip; Fajr also shows sunrise); a Ramadan card; and a verse/hadith/adhkar card. It reads `content://com.axen.noor.state/today` on a background thread once a minute and on change notifications. Fonts (IBM Plex Sans Arabic, Amiri Quran) are loaded from Noor's resources, so the launcher stays under its 640 KB gate. `static period` gives the wallpaper player the prayer period |
| `MainActivity.java` | Adds the panel behind the grid and fades it as the grid scrolls. Hides the stock clock block (alpha 0, keeping its size). Adds the "مواقيت الصلاة" pill left of Inputs, which opens `com.axen.noor.SETTINGS`. Starts and stops the panel in onResume/onPause |
| `WallpaperMood.java` | Adds the `fajr`, `day` and `maghrib` mood keys (`night` already exists) |
| `WallpaperPlayer.java` | Uses Noor's prayer period for `wallpaper_moods` when it has one. With Noor, the photo credit moves to the top-left in small type |
| `AndroidManifest.xml` | A `<queries><package android:name="com.axen.noor"/>` entry, for package visibility on Android 11+ |
| `res/layout-ar/activity_main.xml` | A copy of `layout-iw` (the mirrored header) for Arabic |
| `res/values-ar/bools.xml` | `rtl_app_grid` and `rtl_menu_bar` set to true |
| `res/drawable/ic_moon.xml`, `strings.xml` | The pill's icon and the `prayer_times` string |

Text sizes for the panel are in `NoorPanel.build()`. The cards row is 170dp high and fits a 720p screen with
`rows_below_dock: 0`. If a TV runs at a different density, check that the cards end above the dock.

To regenerate the patch after editing a working tree:
`git add -N <new files>; git diff -- launcher > noor-panel.patch; git reset -q -- launcher`.
