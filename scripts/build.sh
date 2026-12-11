#!/usr/bin/env bash
# build.sh <cleanyourtv dir>: Docker build of the patched launcher and Noor; checks the launcher size gate.
set -euo pipefail
C=$(cd "${1:?usage: build.sh <cleanyourtv dir>}" && pwd); cd "$C"
mkdir -p work
tools/docker-build.sh > work/launcher-build.log 2>&1 || { tail -30 work/launcher-build.log; exit 1; }
tools/docker-build.sh addons/noor > work/noor-build.log 2>&1 || { tail -30 work/noor-build.log; exit 1; }
L=launcher/app/build/outputs/apk/release/app-release.apk; N=addons/noor/app/build/outputs/apk/release/app-release.apk
size() { stat -f %z "$1" 2>/dev/null || stat -c %s "$1"; }
echo "launcher: $C/$L ($(size $L) B)"; echo "noor:     $C/$N ($(size $N) B)"
[ "$(size $L)" -lt 655360 ] || echo "WARNING: launcher over cleanyourtv's 640 KB gate"
