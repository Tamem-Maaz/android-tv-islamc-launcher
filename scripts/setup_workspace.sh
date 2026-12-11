#!/usr/bin/env bash
# setup_workspace.sh <dir>: clone cleanyourtv at the pinned commit into <dir>/cleanyourtv, apply the Noor
# launcher patch and copy Noor in as addons/noor. Safe to re-run: an existing checkout is left as it is.
set -euo pipefail
SKILL=$(cd "$(dirname "$0")/.." && pwd)
DIR=${1:?usage: setup_workspace.sh <dir>}
mkdir -p "$DIR"; C="$DIR/cleanyourtv"
if [ ! -d "$C/.git" ]; then
  git clone -q https://github.com/Gathin23/cleanyourtv "$C"
  git -C "$C" checkout -q "$(cat "$SKILL/launcher-patch/BASE_COMMIT")"
fi
if git -C "$C" apply --check "$SKILL/launcher-patch/noor-panel.patch" 2>/dev/null; then
  git -C "$C" apply "$SKILL/launcher-patch/noor-panel.patch"; echo "patch applied"
elif git -C "$C" apply --reverse --check "$SKILL/launcher-patch/noor-panel.patch" 2>/dev/null; then
  echo "patch already applied"
else
  echo "patch does not apply: is $C at $(cat "$SKILL/launcher-patch/BASE_COMMIT")?" >&2; exit 1
fi
rsync -a --delete --exclude build --exclude .gradle "$SKILL/noor/" "$C/addons/noor/"
echo "workspace ready: $C"
echo "next: $(dirname "$0")/build.sh $C"
