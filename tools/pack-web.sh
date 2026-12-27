#!/bin/bash
# Packs the browser game as one zip, ready to drop on Netlify or any web host: bash tools/pack-web.sh [where]
set -euo pipefail
cd "$(dirname "$0")/.."; out="$(realpath -m "${1:-out/mud-beast-web.zip}")"; cd web; mkdir -p "$(dirname "$out")"; rm -f "$out"
zip -qX "$out" index.html icon.png $(grep -oE '<script src="[^"]+"' index.html | cut -d'"' -f2)
unzip -l "$out"
