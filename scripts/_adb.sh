# Sourced by the other scripts: finds adb and connects to $TV (ip, or ip:port; port 5555 by default).
ADB=$(command -v adb || true)
[ -z "$ADB" ] && [ -x "$HOME/Library/Android/platform-tools/adb" ] && ADB="$HOME/Library/Android/platform-tools/adb"
[ -z "$ADB" ] && [ -x "$HOME/Android/Sdk/platform-tools/adb" ] && ADB="$HOME/Android/Sdk/platform-tools/adb"
[ -z "$ADB" ] && { echo "adb not found: install Android platform-tools" >&2; exit 2; }
[ -z "${TV:-}" ] && { echo "set TV=<tv ip>" >&2; exit 2; }
case "$TV" in *:*) SERIAL="$TV" ;; *) SERIAL="$TV:5555" ;; esac
"$ADB" connect "$SERIAL" >/dev/null 2>&1 || true
a() { "$ADB" -s "$SERIAL" "$@"; }
