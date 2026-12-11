#!/usr/bin/env bash
# TV=<ip> install_noor.sh <noor apk>: install or update Noor, allow it over other apps, make it the screensaver.
set -euo pipefail
. "$(dirname "$0")/_adb.sh"
APK=${1:?usage: install_noor.sh <apk>}
a install -r "$APK" | tail -1
a shell appops set com.axen.noor SYSTEM_ALERT_WINDOW allow
a shell appops set com.axen.noor SCHEDULE_EXACT_ALARM allow >/dev/null 2>&1 || true   # Android 12+ only
a shell settings put secure screensaver_components com.axen.noor/.NoorDream
a shell settings put secure screensaver_enabled 1
a shell 'echo "overlay: $(appops get com.axen.noor SYSTEM_ALERT_WINDOW)"; echo "screensaver: $(settings get secure screensaver_components)"'
a shell 'am broadcast -n com.axen.noor/.Scheduler\$Receiver -a com.axen.noor.RESCHEDULE' >/dev/null   # any non-alarm action re-arms the alarms
echo "now set the country and city on the TV: Noor → الدولة / المدينة"
