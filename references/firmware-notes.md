# Firmware notes (learned on the AXEN mt5867, CVTE, Android 11)

Read these when the TV does something odd. Each note says what was seen and what fixed it.

| Seen | Cause | Fix |
|---|---|---|
| `ro.adb.secure` empty: port 5555 accepts any device with no prompt | userdebug/test-keys firmware | Keep ADB open only while working; close it at handover and confirm with `tools/adb-closed.py` |
| Home on the stock home (or on the new launcher right after boot) opens Live TV; a second press returns | CVTE firmware maps Home to TV when Home is already in front | Firmware behaviour; the user tests on the real remote |
| After a reboot the stock home (`com.cvte.tv.launcher.mosaix`) stays | The new launcher is not direct-boot aware; CVTE starts its own first | Reinstall with `HOME_KEY_SERVICE=1` in a separate pass and set `stock_home_redirect` in device.json. About 7 s of stock home at boot is unavoidable, because disabling mosaix is forbidden on CVTE |
| After `adb install -r` of the launcher, Home shows the stock home | Android unbinds the accessibility helper on update; the setting still lists it | `scripts/tv.sh rebind-home` (clear `enabled_accessibility_services`, set it again, `accessibility_enabled 1`) |
| Android's Home chooser after the first install | No default Home yet | The user picks the launcher → Always on the real remote |
| `screencap -p` through `exec-out` gives an invalid PNG | The firmware prints a text prefix | Use `tools/tv.py --screenshot` or screencap to /sdcard and pull (`scripts/tv.sh shot` does this) |
| `appops set … SCHEDULE_EXACT_ALARM` → "Unknown operation" | That op starts in Android 12 | Ignore on Android 11; exact alarms need no grant there |
| An adhan WebM (Opus) is silent: `MediaPlayerNative error (1,-5003)`, "Prepare failed" | MediaTek's `mstplayer` cannot decode Opus | Noor falls back to `DecodePlayer` (MediaExtractor + `OMX.google.opus.decoder` + AudioTrack). MP3 avoids it altogether |
| Netflix missing from the dock | It is the phone app (`com.netflix.mediaclient`), with no leanback entry | List it in `library_apps` and `dock_apps` |
| A plain `View` spacer in a horizontal LinearLayout pushed a header to mid-screen | An unsized View measures to the full height | Give spacers an explicit height (1 px) |
| The gold divider covered the adhan verse | `addView(view, wrap_content params)` on a background-only View fills the space | Use `Ui.rule()` params with a fixed size |
| Lines that open with a digit render left to right (the weather line) | The launcher has no `supportsRtl`, so the text direction is taken from the first character | Prefix the line with RLM `‏` |
| The launcher shows English pills | No locale set | `"locale": "ar"` in the theme; `res/values-ar/bools.xml` mirrors the menu bar and grid |
| Python `urllib` hung on Wikimedia DASH segments | Many small requests on pyenv Python | Plan the URLs in Python, fetch with `curl` (`scripts/fetch_free_adhan.sh`) |
| Wikimedia "too many requests" | Rate limit on the API and thumbnails | Fetch `upload.wikimedia.org/.../thumb/.../1920px-…` directly, 4–5 s apart |

## Board families

- **CVTE (`com.cvte.*`)**:
  - Live TV: `com.cvte.tv.setting/.TvSettingActivity`.
  - Source picker: `com.cvte.tv.globalui/.InputSourceActivity` (set as `source_panel_service`).
  - Keep `com.cvte.tv.launcher.*` enabled.
- **Packages that were safe to disable on the AXEN**: `examples/axen-mt5867/axen-batch1.txt` and `axen-batch2.txt`.
  - That covers the pictorial/steward/demo apps, `com.google.android.feedback`, `com.creative.fastscreen.tv`,
    `com.mediatek.androidbox` and the Seraphic web engine.
  - The family did not use beIN, which needs that engine.
