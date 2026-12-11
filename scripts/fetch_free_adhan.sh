#!/usr/bin/env bash
# fetch_free_adhan.sh <out dir>: freely licensed adhan recordings from Wikimedia Commons (licences below).
# Videos are reduced to their audio stream (Opus/WebM) where Commons offers one; WAV/OGA come as MP3.
set -euo pipefail
OUT=${1:?usage: fetch_free_adhan.sh <out dir>}; mkdir -p "$OUT"
PLAN="$(dirname "$0")/plan_audio.py"; UA="android-tv-islamic-launcher/1.0"
fetch() {
  python3 -I "$PLAN" "$1" > "$OUT/.urls" || { echo "skip $2"; return; }
  : > "$OUT/$2"
  while read -r u; do curl -sf --retry 3 -A "$UA" "$u" >> "$OUT/$2" || echo "failed part of $2"; done < "$OUT/.urls"
  echo "$2  ($3)"
}
fetch "File:Adhan, Great Mosque of Mecca - Jan 21, 2013.webm" makkah.webm "CC BY 3.0, Seyfula Islam"
fetch "File:Llamada a oración Mezquita Hassan II.wav" morocco.mp3 "CC BY-SA 4.0, Fraguando"
fetch "File:Adhan in Istanbul.webm" istanbul.webm "CC0, Viceskeeni2"
fetch "File:Islamic call to worship.oga" mahfoudou.mp3 "CC BY-SA 4.0, Mahfoudou"
fetch "File:The Adhan - Muslim Call to Prayer - Aaqib Azeez.mp3" aaqib-azeez.mp3 "CC0, Atcovi"
rm -f "$OUT/.urls"
# Without a DASH audio stream (only video): "Maghrib Adhan at the Masjid al Haram, Mecca - 25 Feb, 2012.webm"
# (CC BY 3.0) and "Eid al-Fitr Fajr azan at Malmö Mosque - 19 August 2012.webm" (CC BY 3.0): download their
# 240p derivative by hand if wanted. Noor plays them through DecodePlayer.
