#!/usr/bin/env bash
# TV=<ip> push_adhan.sh [--only] id=/path/file.mp3 ...
# Copies recordings to Noor's folder on the TV as <id>.<ext>. makkah.* is the default voice; known ids get
# Arabic labels (makkah, madinah, alafasy, egypt, aqsa…); an Arabic id with dashes is shown with spaces.
# --only removes every other recording first. Prefer MP3 (MediaTek players cannot decode Opus).
set -euo pipefail
. "$(dirname "$0")/_adb.sh"
D=/sdcard/Android/data/com.axen.noor/files/adhan
ONLY=0; [ "${1:-}" = "--only" ] && { ONLY=1; shift; }
[ $# -gt 0 ] || { sed -n 2,5p "$0"; exit 2; }
a shell mkdir -p "$D"
KEEP=()
for pair in "$@"; do
  id=${pair%%=*}; f=${pair#*=}; ext=${f##*.}
  [ -f "$f" ] || { echo "missing: $f" >&2; exit 1; }
  a push "$f" "$D/$id.$ext" | tail -1; KEEP+=("$id.$ext")
done
if [ $ONLY = 1 ]; then
  for x in $(a shell ls "$D" | tr -d '\r'); do
    keep=0; for k in "${KEEP[@]}"; do [ "$x" = "$k" ] && keep=1; done
    [ $keep = 0 ] && a shell rm "$D/$x" && echo "removed $x"
  done
fi
a shell ls "$D"
