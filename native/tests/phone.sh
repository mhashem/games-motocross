#!/bin/bash
# Installs the game on the connected phone or emulator, plays a little, turns the phone, leaves and comes back. Pictures go to shots/.
set -uo pipefail
mkdir -p shots; APP=io.github.mhashem.mudbeast; adb install -r out/mud-beast.apk || exit 1; adb logcat -c
read W H < <(adb shell wm size | sed -n 's/.*: \([0-9]*\)x\([0-9]*\).*/\1 \2/p' | tail -1); D=$(adb shell wm density | sed -n 's/.*: \([0-9]*\).*/\1/p' | tail -1); echo "screen ${W}x$H density $D"
dp() { echo $(( $1 * D / 160 )); }
shot() { adb exec-out screencap -p > "shots/$1.png"; }
# why Android says the game ended, then its crash report, then what was logged about the game. The last lines of the whole log hold less than a second.
# An emulator can lose its line to adb for a moment ("device offline"): then ask once more. A game that closed is still gone
alive() { adb shell pidof $APP > /dev/null || { sleep 5; timeout 60 adb wait-for-device; adb shell pidof $APP > /dev/null; } || { echo "the game closed: $1"; adb shell dumpsys activity exit-info $APP | head -60; echo "== crash report"; adb logcat -d -b crash | tail -120; echo "== about the game"; adb logcat -d -b main,system,events | grep -iE "mudbeast|libgdx|AndroidGraphics|AndroidRuntime|GdxInput|lowmemorykiller|lmkd|am_kill|am_proc_died|am_crash|am_anr|AudioTrack|AAudio|libc +:" | tail -120; adb shell dumpsys meminfo | grep -E "Total RAM|Free RAM"; adb logcat -d > shots/log.txt; exit 1; }; }
adb logcat -G 16M || true
adb shell settings put secure immersive_mode_confirmations confirmed; adb shell am start -W -n $APP/mudbeast.android.MainActivity; sleep 12; alive start; shot 1-home
# The player leaves, turns the phone, or Android changes something, at any moment while the game opens; then comes back. The game must be the same one, and finish opening. Android closes a game whose drawing thread is busy for 4 s (#36)
now() { adb shell pidof $APP | tr -d '\r'; }
opened() { adb logcat -d -s mudbeast:I | grep "open after" | grep -E "[( ]$1[ )]" | sed 's/.*open after/open after/' | tail -1; }
opening() { # what happens, seconds after the process began, command on the phone, command that undoes it
  adb shell am force-stop $APP; sleep 1; P=$(adb shell "am start -n $APP/mudbeast.android.MainActivity > /dev/null; until pidof $APP; do sleep 0.1; done; sleep $2; $3 > /dev/null 2>&1" | tr -d '\r' | head -1); sleep 5; [ "$(now)" = "$P" ] || { adb shell am force-stop $APP; alive "$1 $2 s after it began to open"; }
  adb shell "$4" > /dev/null 2>&1; for i in $(seq 25); do T=$(opened $P); [ -n "$T" ] && break; sleep 1; done; [ -n "$T" ] && [ "$(now)" = "$P" ] || { adb shell am force-stop $APP; alive "$1 $2 s after it began to open, then back"; }; echo "$1 after $2 s: $T"
  L=$(echo "$T" | sed 's/.*longest frame \([0-9]*\) ms.*/\1/'); [ "$L" -lt 3500 ] || { echo "one frame took $L ms while the game opened: a pause in it would close the game"; exit 1; }; }
BACK="am start -n $APP/mudbeast.android.MainActivity"; B=$(date +%s)
opening "nothing" 0 true true; for t in 0.2 0.5 1 1.5 2 3; do opening "home key" $t "input keyevent 3" "$BACK"; done
adb shell settings put system accelerometer_rotation 0; opening "turned" 1 "settings put system user_rotation 1" "settings put system user_rotation 0"
# the pictures of the whole phone change, as with a new wallpaper: our screen must stay, not be made anew. Android 7 has no such thing
if [ "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" -ge 31 ]; then BAR=com.android.internal.systemui.navbar.threebutton; adb logcat -b events -c; opening "new theme" 1 "cmd overlay enable $BAR" "cmd overlay disable $BAR"; if adb logcat -d -b events | grep "wm_relaunch.*mudbeast"; then echo "Android made our screen anew"; exit 1; fi; fi
echo "opened again and again for $(($(date +%s) - B)) s"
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
