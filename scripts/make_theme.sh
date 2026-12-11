#!/usr/bin/env bash
# make_theme.sh <device.json> <out dir>: theme/islamic.json + this TV's keys (dock, hidden apps…) + wallpapers.
set -euo pipefail
SKILL=$(cd "$(dirname "$0")/.." && pwd)
DEV=${1:?usage: make_theme.sh <device.json> <out dir>}; OUT=${2:?out dir}
mkdir -p "$OUT"; rsync -a "$SKILL/theme/wallpapers" "$SKILL/theme/CREDITS.md" "$OUT/"
python3 - "$SKILL/theme/islamic.json" "$DEV" "$OUT/config.json" <<'PY'
import json, sys
base = json.load(open(sys.argv[1], encoding="utf-8")); dev = json.load(open(sys.argv[2], encoding="utf-8"))
base.update(dev)
json.dump(base, open(sys.argv[3], "w", encoding="utf-8"), ensure_ascii=False, indent=2)
print("theme:", sys.argv[3], len(base), "keys")
PY
echo "push with: cd <cleanyourtv> && TV_HOST=<ip> tools/theme.sh $OUT"
