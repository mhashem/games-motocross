#!/bin/bash
# Packs the desktop game as a Mac app with its own Java inside, starts it, and keeps a picture of it. Run on a Mac after :desktop:installDist.
set -euo pipefail
rm -rf out icon.iconset; mkdir -p out icon.iconset
for s in 16 32 128 256; do sips -z $s $s store/icon-512.png --out icon.iconset/icon_${s}x${s}.png >/dev/null; sips -z $((s*2)) $((s*2)) store/icon-512.png --out icon.iconset/icon_${s}x${s}@2x.png >/dev/null; done
iconutil -c icns icon.iconset -o icon.icns
jpackage --type app-image --name "Mud Beast" --app-version "$1" --input desktop/build/install/desktop/lib --main-jar desktop.jar --main-class mudbeast.desktop.Desktop --icon icon.icns --dest out --java-options -XstartOnFirstThread --java-options -Xmx512m --add-modules java.base,java.desktop,java.logging,jdk.unsupported --mac-package-identifier io.github.mhashem.mudbeast
codesign --force --deep --sign - "out/Mud Beast.app"
"out/Mud Beast.app/Contents/MacOS/Mud Beast" > out/log.txt 2>&1 & pid=$!
sleep 20; screencapture -x out/screen.png || true
if kill -0 $pid 2>/dev/null; then kill $pid; if grep Exception out/log.txt; then exit 1; fi; echo "it runs"
elif grep -q "suitable pixel format" out/log.txt; then rm -f out/screen.png; echo "::notice::This Mac has no graphics chip (GitHub's are virtual), so the app got as far as opening its window and no further. The picture of the desktop game comes from the Linux job."
else echo "the game stopped by itself"; cat out/log.txt; exit 1; fi
ditto -c -k --keepParent "out/Mud Beast.app" out/mud-beast-mac.zip; rm -rf "out/Mud Beast.app"
