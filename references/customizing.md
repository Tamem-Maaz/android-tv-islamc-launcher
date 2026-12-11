# Customizing per TV or family

## Wallpapers
- Prepare photos with cleanyourtv's `tools/wallpaper_prep.py SRC DST --brightness 0.55 --gradient 0.55`
  (it needs Pillow; any venv with Pillow works). That crops to 1280×720, darkens the picture and stays under
  300 KB.
- Name the files `NN.jpg`. Add a line to `wallpapers/captions.txt` (`NN.jpg<TAB>الوصف · المصوّر, الرخصة`) and a
  line to `CREDITS.md`.
- Group them in `wallpaper_moods`: `fajr`, `day`, `maghrib`, `night`. `morning` and `evening` are the fallback
  without Noor.
- Use only pictures that are free to show (CC0/CC BY/CC BY-SA from Wikimedia Commons, credited on screen).

## Dock and apps (`device.json`)
- `dock_apps`: package names, first one on the right in Arabic.
- `library_apps`: apps without a leanback entry, such as the Netflix phone app.
- `hidden_apps`: keyboards, the stock launcher and the like.
- In the TV's own UI, long-press a tile for Move / Replace / Remove from Home.

## Noor defaults
- Default place: `Prefs.java` (SA, Abha). Set the real city on the TV rather than changing the code.
- Alerts: on, 10 minutes before. Adhan: on for the five prayers. Volume: the TV's current volume.
- Adhkar reminder: on. Change `Adhkar.REMIND_AFTER` for another delay and `Adhkar.due()` for other windows.
- Text sizes:
  - home panel: `NoorPanel.build()`;
  - reader: `AdhkarActivity`;
  - screensaver: `NoorDream`;
  - settings: `SettingsActivity.row()`.

## Adhan voices
- Files go in `files/adhan/<id>.mp3`. Add an Arabic label for a new id in `Voices.label()`, or give the file an
  Arabic name with dashes (`الشيخ-ناصر-القطامي.mp3` shows as «الشيخ ناصر القطامي»).
