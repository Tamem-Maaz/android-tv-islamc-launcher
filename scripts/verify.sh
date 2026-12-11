#!/usr/bin/env bash
# TV=<ip> verify.sh: screenshots of every Noor surface into shots/ (look at each one before saying it works).
set -euo pipefail
. "$(dirname "$0")/_adb.sh"
T="$(dirname "$0")/tv.sh"
fire() { a shell "am broadcast -n com.axen.noor/.Scheduler\\\$Receiver -a com.axen.noor.ALARM --ei kind $1 --ei prayer $2 --ez test true" >/dev/null; }
"$T" home >/dev/null; sleep 4; "$T" shot v1-home
fire 1 5; sleep 2; "$T" shot v2-banner
fire 2 5; sleep 3; "$T" shot v3-adhan; a shell input keyevent BACK; sleep 2
a shell dumpsys activity activities | grep -m1 mFocusedApp | sed 's/^ */after BACK: /'
a shell am start -a com.axen.noor.SETTINGS >/dev/null; sleep 2; "$T" shot v4-settings; a shell input keyevent BACK
a shell am start -n com.axen.noor/.AdhkarActivity >/dev/null; sleep 2; "$T" shot v5-adhkar; a shell input keyevent BACK
a shell am start -n com.android.systemui/.Somnambulator >/dev/null; sleep 4; "$T" shot v6-screensaver; a shell input keyevent BACK
a logcat -d -s Noor:W | tail -5
