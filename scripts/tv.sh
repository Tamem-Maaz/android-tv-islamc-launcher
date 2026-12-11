#!/usr/bin/env bash
# TV=<ip> tv.sh probe            read-only facts about the set
# TV=<ip> tv.sh shot <name>      screenshot to shots/<name>.png (works on firmware that prefixes screencap)
# TV=<ip> tv.sh rebind-home      re-register cleanyourtv's Home helper after a launcher update
# TV=<ip> tv.sh home             open the launcher
set -euo pipefail
. "$(dirname "$0")/_adb.sh"
case "${1:-}" in
  probe)
    a shell 'echo "model: $(getprop ro.product.model)  brand: $(getprop ro.product.brand)  chip: $(getprop ro.board.platform)$(getprop ro.hardware | sed "s/^/ \//")"
      echo "android: $(getprop ro.build.version.release) (SDK $(getprop ro.build.version.sdk))  build: $(getprop ro.build.type)/$(getprop ro.build.tags)"
      echo "ro.adb.secure: [$(getprop ro.adb.secure)]"
      echo "ram: $(grep MemTotal /proc/meminfo)"
      echo "display: $(wm size | tail -1)  $(wm density | tail -1)"
      echo "home: $(cmd package resolve-activity --brief -c android.intent.category.HOME -a android.intent.action.MAIN | tail -1)"
      echo "vendors:"; pm list packages | sed "s/package://" | cut -d. -f1-3 | sort | uniq -c | sort -rn | head -12
      echo "noor: $(pm list packages com.axen.noor | head -1)  launcher: $(pm list packages com.gathin.tvhome | head -1)"' ;;
  shot)
    mkdir -p shots; a shell screencap -p /sdcard/_shot.png; a pull /sdcard/_shot.png "shots/${2:-shot}.png" >/dev/null; a shell rm /sdcard/_shot.png
    echo "shots/${2:-shot}.png" ;;
  rebind-home)
    a shell 'settings put secure enabled_accessibility_services ""; sleep 1
      settings put secure enabled_accessibility_services com.gathin.tvhome/.HomeKeyService
      settings put secure accessibility_enabled 1; sleep 2
      n=$(dumpsys accessibility | grep -c HomeKeyService); echo "HomeKeyService bound entries: $n"' ;;
  home) a shell am start -n com.gathin.tvhome/.MainActivity >/dev/null; echo ok ;;
  *) sed -n 2,5p "$0"; exit 2 ;;
esac
