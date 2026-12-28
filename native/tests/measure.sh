#!/bin/bash
# measuring only
set -uo pipefail
APP=io.github.mhashem.mudbeast; A=$APP/mudbeast.android.MainActivity; [ "$(adb shell getprop ro.build.version.sdk | tr -d "\r")" -lt 26 ] && BUF=main,system; adb install -r out/mud-beast.apk || exit 1; adb logcat -G 16M; adb logcat -c
pid() { adb shell pidof $APP | tr -d '\r'; }
logs() { adb logcat -d -b ${BUF:-main,system,events,crash} -v threadtime | grep -E " opening *:| mudbeast *:| AndroidGraphics *:| AndroidRuntime|GdxInput|am_proc_(start|died).*mudbeast|wm_(relaunch|on_paused|on_resume|on_create).*mudbeast|mudbeast.*(ANR|not responding)|am_anr" | grep -v "OGL ext\|Managed" | cut -c1-${1:-900}; adb logcat -c; }
adb shell settings put secure immersive_mode_confirmations confirmed
echo "##### FRESH"; adb shell am start -W -n $A; sleep 14; [ -n "$(pid)" ] && echo "RESULT fresh open" || { echo "RESULT fresh CLOSED"; adb shell dumpsys activity exit-info $APP | grep -m1 reason; }; logs 2500
adb exec-out screencap -p > /tmp/s.png; (which convert || sudo apt-get install -y -q imagemagick) > /dev/null 2>&1; convert /tmp/s.png -resize 540x -quality 70 /tmp/s.jpg; echo "SHOT $(base64 -w0 /tmp/s.jpg)"
try() { # name, seconds until home
  adb shell am force-stop $APP; sleep 1; adb shell "am start -n $A > /dev/null; sleep $2; input keyevent 3"; P=$(pid); sleep 7; Q=$(pid); adb shell am start -n $A > /dev/null; sleep 5; R=$(pid); [ -n "$P" ] && [ "$P" = "$Q" ] && [ "$Q" = "$R" ] && echo "RESULT $1 home after $2 open" || echo "RESULT $1 home after $2 CLOSED ($P,$Q,$R)"; logs 1500; }
echo "##### HOME"; for s in 0.2 0.5 1 1.5 2 3; do try calm $s; done
echo "##### OVERLAY"; adb shell am force-stop $APP; adb shell "am start -n $A > /dev/null; sleep 1; cmd overlay enable --user 0 com.android.internal.systemui.navbar.threebutton"; sleep 9; [ -n "$(pid)" ] && echo "RESULT overlay open" || echo "RESULT overlay CLOSED"; logs 1500; adb shell cmd overlay list | grep navbar
echo "##### TRAIL"; adb shell am force-stop $APP; adb shell "am start -a android.intent.action.SEND -t text/plain -n $A --es android.intent.extra.TEXT WW1:P09: > /dev/null; sleep 16"; logs 700; adb exec-out screencap -p > /tmp/s.png; convert /tmp/s.png -resize 540x -quality 70 /tmp/s.jpg; echo "SHOT $(base64 -w0 /tmp/s.jpg)"
echo "##### BUSY"; adb shell "(while :; do :; done) & (while :; do :; done) & sleep 170; kill %1 %2" & sleep 1; for s in 0.2 0.5 1 1.5 2 3 4; do try busy $s; done; wait
echo "measured"
