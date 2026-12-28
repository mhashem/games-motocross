#!/bin/bash
# measuring only: the old and the new game in turn on the same phone
APP=io.github.mhashem.mudbeast; adb logcat -G 16M; adb shell settings put secure immersive_mode_confirmations confirmed; [ "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" -lt 26 ] && BUF="-b main -b events" || BUF="-b main,events"
adb install -r out/old.apk > /dev/null; adb shell am start -n $APP/mudbeast.android.MainActivity > /dev/null; sleep 20 # the phone itself settles
for r in 1 2 3; do for v in old new; do adb shell am force-stop $APP; adb install -r out/$v.apk > /dev/null; sleep 4; for i in 1 2 3 4; do adb logcat -c; adb shell am force-stop $APP; sleep 1; adb shell am start -n $APP/mudbeast.android.MainActivity > /dev/null; for w in $(seq 30); do adb logcat -d -s mudbeast:I | grep -q "open after" && break; sleep 1; done; sleep 3; echo "TRY $v $r $i"; adb logcat -d $BUF | grep -E "am_proc_start.*mudbeast|open after|wm_relaunch.*mudbeast|am_proc_died.*mudbeast" | cut -c1-200; done; done; done
echo compared
