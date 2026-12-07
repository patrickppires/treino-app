#!/usr/bin/env bash
# Capture every debug gallery screen from a running emulator.
# Usage: tools/capture_gallery.sh <out-dir> [suffix]
set -euo pipefail
OUT="$1"; SUFFIX="${2:-}"
mkdir -p "$OUT"
SCREENS="home selector review birth parq termo blocked picker active history samu suggestion"
for s in $SCREENS; do
  adb shell am start -W -S -n br.com.malhou.debug/br.com.malhou.debug.GalleryActivity --es screen "$s" >/dev/null
  sleep 3
  adb exec-out screencap -p > "$OUT/${s}${SUFFIX}.png"
done
