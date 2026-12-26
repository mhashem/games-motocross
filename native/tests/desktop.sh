#!/bin/bash
# Starts the desktop game on a pretend screen, plays with the keyboard and mouse, and keeps pictures in shots/.
set -uo pipefail
mkdir -p shots; desktop/build/install/desktop/bin/desktop > shots/log.txt 2>&1 & sleep 15
shot() { import -window root "shots/$1.png"; }
read X Y < <(xdotool search --name "." getwindowgeometry --shell 2>/dev/null | awk -F= '/^X/{x=$2}/^Y/{y=$2}END{print x, y}')
echo "window at $X $Y"; shot 1-home
xdotool mousemove $((X + 550)) $((Y + 440)) click 1; sleep 5; shot 2-ride; xdotool keydown Right; sleep 2.5; shot 3-gas; xdotool keyup Right; xdotool key Escape; sleep 1; shot 4-pause
pgrep -f mudbeast.desktop.Desktop > /dev/null || { echo "the game closed"; cat shots/log.txt; exit 1; }
if grep -E "Exception|no sound" shots/log.txt | grep -v "AL lib\|no sound"; then cat shots/log.txt; exit 1; fi; echo "all good"
