#!/bin/bash
# Installs the game on the connected phone or emulator, plays a little, turns the phone, leaves and comes back. Pictures go to shots/.
set -uo pipefail
mkdir -p shots; APP=io.github.mhashem.mudbeast; adb install -r out/mud-beast.apk || exit 1; adb logcat -c
read W H < <(adb shell wm size | sed -n 's/.*: \([0-9]*\)x\([0-9]*\).*/\1 \2/p' | tail -1); D=$(adb shell wm density | sed -n 's/.*: \([0-9]*\).*/\1/p' | tail -1); echo "screen ${W}x$H density $D"
dp() { echo $(( $1 * D / 160 )); }
shot() { adb exec-out screencap -p > "shots/$1.png"; }
# why Android says the game ended, then its crash report, then what was logged about the game. The last lines of the whole log hold less than a second
alive() { adb shell pidof $APP > /dev/null || { echo "the game closed: $1"; adb shell dumpsys activity exit-info $APP | head -60; echo "== crash report"; adb logcat -d -b crash | tail -120; echo "== about the game"; adb logcat -d -b main,system,events | grep -iE "mudbeast|libgdx|lowmemorykiller|lmkd|am_kill|am_proc_died|am_crash|am_anr|AudioTrack|AAudio|libc +:" | tail -120; adb shell dumpsys meminfo | grep -E "Total RAM|Free RAM"; adb logcat -d > shots/log.txt; exit 1; }; }
adb logcat -G 16M || true
adb shell settings put secure immersive_mode_confirmations confirmed; adb shell am start -W -n $APP/mudbeast.android.MainActivity; sleep 12; alive start; shot 1-home
# started from nothing again and again: the pictures and sounds are made while the game opens
for i in $(seq ${STARTS:-5}); do adb shell am force-stop $APP; adb shell am start -W -n $APP/mudbeast.android.MainActivity > /dev/null; sleep 7; alive "start $i"; done; echo "started ${STARTS:-5} more times"
adb shell input tap $((W * 5 / 8)) $((H - $(dp 40))); sleep 3; shot 2-levels
adb shell input tap $((W * 3 / 8)) $((H - $(dp 40))); sleep 3; shot 3-garage
adb shell input tap $((W * 7 / 8)) $((H - $(dp 40))); sleep 2
adb shell input tap $((W / 2)) $((H - $(dp 215))); sleep 6; alive ride; shot 4-ride
adb shell input swipe $((W - $(dp 60))) $((H - $(dp 80))) $((W - $(dp 60))) $((H - $(dp 80))) 2500; shot 5-gas; alive gas
adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1; sleep 5; alive turn; shot 6-turned
adb shell input swipe $((H - $(dp 60))) $((W - $(dp 80))) $((H - $(dp 60))) $((W - $(dp 80))) 1500; shot 7-turned-gas
adb shell input keyevent KEYCODE_HOME; sleep 3; adb shell am start -W -n $APP/mudbeast.android.MainActivity; sleep 8; alive return; shot 8-back
adb shell input keyevent KEYCODE_BACK; sleep 2; alive "back button"; shot 9-back-button
adb shell settings put system user_rotation 0; sleep 3; adb shell am start -a android.intent.action.SEND -t text/plain -n $APP/mudbeast.android.MainActivity --es android.intent.extra.TEXT "WW1:D000jd:"; sleep 5; alive "shared message"; shot 10-shared
adb shell dumpsys gfxinfo $APP | grep -E "Total frames|Janky" ; adb logcat -d > shots/log.txt; if grep -E "FATAL EXCEPTION|GL error|no sound" shots/log.txt; then exit 1; fi; echo "all good"
