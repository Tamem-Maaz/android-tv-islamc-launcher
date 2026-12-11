---
name: android-tv-islamc-launcher
description: Turn an Android TV / Google TV set into a clean Islamic home screen over ADB, the way it was done on an AXEN (CVTE, MediaTek) TV. Debloat with cleanyourtv, install its launcher patched with an Arabic right-to-left prayer panel, and install the Noor companion app. Noor computes prayer times offline, alerts before each prayer, and plays a full-screen adhan that pauses whatever is playing. It also has a Quran/hadith screensaver and morning and evening adhkar with a counter. Wallpapers of the holy mosques change with the prayer times. Use this skill whenever someone wants prayer times, adhan, adhkar, Quran verses or an Islamic/Arabic home screen on a TV, or wants to repeat "what we did on the AXEN" on another TV. Also use it for requests like "مواقيت الصلاة على الشاشة", "أذان على التلفاز", "أذكار الصباح والمساء على الشاشة", "شاشة رئيسية إسلامية", "نظّف التلفاز وثبّت المشغّل", even when the TV brand is different or they only mention one of these features.
---

# Islamic launcher for Android TV

This skill rebuilds, on any Android TV set reachable over ADB, the setup first made on an AXEN SMART_TV
(CVTE board, MediaTek mt5867, Android 11, 1 GB RAM):

- **Debloat**: vendor junk disabled with [cleanyourtv](https://github.com/Gathin23/cleanyourtv). Packages are disabled, never uninstalled, and every step can be undone.
- **Launcher**: cleanyourtv's launcher, patched (`launcher-patch/noor-panel.patch`) to draw an Arabic RTL home screen with:
  - a 12-hour clock with Arabic digits, the Gregorian and Hijri dates, and the weather;
  - the five prayers, with the next one in green and a countdown;
  - a Ramadan countdown card;
  - a card that shows a verse or hadith, or the adhkar during their times;
  - a "مواقيت الصلاة" pill that opens Noor.
- **Noor** (`noor/`, package `com.axen.noor`): the companion app that does the work.
  - Prayer times computed offline (PrayTimes algorithm, method per country, 8,221 cities with Arab cities in Arabic).
  - Pre-prayer banner over any app.
  - Full-screen adhan: takes the audio focus so YouTube and Netflix pause and resume; BACK or EXIT stops it.
  - Screensaver (DreamService) showing verses, hadith or adhkar.
  - Morning and evening adhkar: a reader with a counter, plus a reminder 30 minutes after Fajr and after Asr.
  - Settings screen in Arabic.
  - Weather from Open-Meteo, the only network use.
  - Publishes its state at `content://com.axen.noor.state/today`.
- **Theme** (`theme/`): prayer-period wallpapers with on-screen credits.
  - Fajr: Al-Aqsa. Day: the Kaaba. Maghrib: Sheikh Zayed Mosque. Night: the Prophet's Mosque.

## Ground rules (they protect a family TV)

1. **Ask before every change to the TV.** The user's standing rule was "ask me before any change". Reading
   (probe, `dumpsys`, screenshots) is free. Installing, disabling, granting, pushing files, rebooting and
   closing ADB each get a short yes first. A yes covers that step only.
2. **cleanyourtv's safety rules apply in full.** Read `<cleanyourtv>/PROMPT.md` and `AGENTS.md` before
   debloating. Disable, never uninstall. Back up first. Never start factory or test packages. Keep the Home
   guard. On CVTE boards keep the stock launcher enabled.
3. **Keep network ADB open until the user says the work is done**, then close it as PROMPT.md describes, and
   tell them how to reopen it (see `references/after-handover.md`).
4. **Adhan recordings are copyrighted.** Use files the user supplies, or freely licensed ones from Wikimedia
   Commons (`scripts/fetch_free_adhan.sh`). Never download from random sites.
5. Talk to the user in their language (Arabic on the first TV), and keep the jargon out.

## What you need

- The TV's IP. Network/ADB debugging must be on (Developer options; tap Build number 7 times to show them).
- Docker (builds use cleanyourtv's `tools/docker-build.sh`, with no Android SDK needed), git and python3.
- `adb` on PATH or at `~/Library/Android/platform-tools/adb`. The scripts find it themselves.
- Set `TV=<ip>` (port 5555 is assumed) for every script below.

## Workflow

Work through the phases in order and keep a task list the user can follow. Each phase ends with a screenshot
(`scripts/tv.sh shot <name>`) so the user sees progress.

### 1. Connect and probe (read-only)

```bash
TV=192.168.1.50 scripts/tv.sh probe
```

This prints the model, chip, Android SDK, RAM, `ro.adb.secure`, the current Home, and the vendor families
(`com.cvte.*`, `com.mediatek.*`, `com.tcl.*`…). Stop if the SDK is below 26 (cleanyourtv's `minSdk`).
On a TV that isn't Android at all (Tizen, webOS…), cleanyourtv's PROMPT.md says what to do.

### 2. Workspace and build

```bash
scripts/setup_workspace.sh ~/tv-work/<tv-name>     # clones cleanyourtv at the pinned commit, applies the patch, adds noor/
scripts/build.sh ~/tv-work/<tv-name>/cleanyourtv   # Docker build of launcher + Noor, checks the 640 KB launcher gate
```

The patch is pinned to `launcher-patch/BASE_COMMIT`. If `git apply` fails on a newer cleanyourtv, check out
the pinned commit; the script already does. Only re-port the patch if the user asks for upstream changes.
The parts of the patch are described in `references/launcher-patch.md`.

### 3. Debloat (cleanyourtv's PROMPT.md, step by step)

Follow PROMPT.md on the real TV. In short:

- Back up into `backup/<date>/`.
- Ask in one checklist question which services the family uses.
- Disable in small batches with `tools/disable.sh`, and take a screenshot between batches.

`examples/axen-mt5867/` holds the two batches used on the AXEN, a starting point for CVTE/MediaTek sets.
Never reuse a list blindly on another board: read `dumpsys package` for anything unclear and ask.

### 4. Launcher as Home

First install through cleanyourtv's script, which has the Home guard:

```bash
cd <cleanyourtv> && SKIP_BUILD=1 STOCK_LAUNCHER=none TV_HOST=$TV launcher/build-and-install.sh
```

- **STOCK_LAUNCHER:** use `none` on CVTE (the stock launcher stays enabled there); elsewhere, as PROMPT.md says.
- **Home chooser:** if Android shows one, the user picks the new launcher → "Always" on the real remote.
- **Reboot once and check:**
  - Home and ADB are back.
  - `cmd package resolve-activity --brief -c android.intent.category.HOME -a android.intent.action.MAIN`
    names `com.gathin.tvhome/.MainActivity`.
- **If the TV boots into the stock home:** in a *separate* pass after that reboot, reinstall with
  `HOME_KEY_SERVICE=1` (the remote-key helper plus `stock_home_redirect`). Never in the same pass as the first
  install: a JVC set hung at boot when both were done at once.

### 5. Noor

```bash
TV=$TV scripts/install_noor.sh <cleanyourtv>/addons/noor/app/build/outputs/apk/release/app-release.apk
```

This installs Noor and grants `SYSTEM_ALERT_WINDOW` through appops. Without that permission the banner and the
background adhan screen cannot appear on Android 10+. It sets `com.axen.noor/.NoorDream` as the screensaver.
It prints whether every step took.

Then ask the user to set the country and city on the TV. Noor → الدولة / المدينة (Country / City); the
defaults are Saudi Arabia, Abha. The calculation method and the Asr school follow the country automatically.

### 6. Theme and wallpapers

```bash
scripts/make_theme.sh <device.json> ~/tv-work/<tv-name>/theme   # theme/islamic.json + this TV's dock etc.
cd <cleanyourtv> && TV_HOST=$TV tools/theme.sh ~/tv-work/<tv-name>/theme
```

`device.json` holds the TV-specific keys: `dock_apps`, `hidden_apps`, `library_apps`, `source_panel_service`,
`stock_home_redirect`, `app_labels`… Build it from what is installed. `examples/axen-mt5867/device.json` is the
AXEN one. More pictures, and how the prayer-period moods work: `references/customizing.md`.

### 7. Adhan voices

Recordings live on the TV in `/sdcard/Android/data/com.axen.noor/files/adhan/`. A file's name is its id, and
known names get an Arabic label (`makkah`, `madinah`, `alafasy`, `egypt`, `aqsa`…; see `Voices.java`).
`makkah.*` is the default voice.

```bash
TV=$TV scripts/push_adhan.sh makkah=/path/haram.mp3 madinah=/path/nabawi.mp3 "الشيخ-ناصر-القطامي=/path/qatami.mp3"
TV=$TV scripts/push_adhan.sh --only makkah=... madinah=...   # also removes every other voice
scripts/fetch_free_adhan.sh ./adhan-free                      # CC0/CC BY/CC BY-SA recordings from Wikimedia Commons
```

Prefer MP3. MediaTek's vendor player cannot decode Opus (WebM). Noor falls back to Android's software decoder
(`DecodePlayer`), but MP3 avoids the problem entirely.

### 8. Verify on the TV

```bash
TV=$TV scripts/verify.sh      # screenshots: home, settings, banner, adhan screen, screensaver, adhkar reader
```

Look at every screenshot yourself before saying it works. Check that:

- The panel fits above the dock.
- The next prayer is the green card.
- The wallpaper matches the period.
- The credit shows at the top-left.
- BACK leaves the adhan screen and the TV returns to `com.gathin.tvhome`.

Then ask the user to check what only a person can, on the real remote:

- The Home button from inside an app.
- An adhan over a playing YouTube video: Noor settings → "تجربة الأذان بعد ٣٠ ثانية", then start a video.
- That they actually hear the adhan.

### 9. Updates later

- **Re-register the Home helper after every launcher update** (`adb install -r` of the launcher):
  `TV=$TV scripts/tv.sh rebind-home`. The update switches the accessibility helper off, and the stock home
  then shows on Home.
- **Noor updates** need nothing extra: its alarms re-arm on `MY_PACKAGE_REPLACED`.

### 10. Hand over

When the user says the screen work is done, close network ADB as PROMPT.md describes. That means:

- debugging off;
- a reboot;
- `tools/adb-closed.py <ip>` must say closed.

Then explain how to reopen it: `references/after-handover.md`.

## Changing things

Read `references/noor.md` before changing Noor. It covers:

- the classes;
- the provider keys the launcher reads;
- the prefs;
- text sizes;
- adhkar times and the reminder delay;
- how to add adhkar (`noor/app/src/main/assets/adhkar.json`);
- how to rebuild the data (`data/build_data.py`).

Quirks learned on real firmware, and their fixes: `references/firmware-notes.md`. Read it when something on the
TV behaves oddly; most surprises are already there.

Licences for the Quran text, hadith, GeoNames, fonts, wallpapers and recordings: `references/licensing.md`.
Keep the credits visible.
