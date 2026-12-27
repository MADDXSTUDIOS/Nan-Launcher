set -x
mkdir -p shots; P=uk.phoenixsoftware.nanlauncher
shot(){ sleep 2; adb exec-out screencap -p > shots/$1.png; }
tap(){ adb shell input tap $1 $2; sleep 0.6; }
foc(){ echo "== $1"; adb shell dumpsys window | grep -E "mCurrentFocus"; adb shell dumpsys activity activities | grep -E "mLockTaskModeState|topResumedActivity" ; }
adb shell wm size 1280x800; adb shell wm density 160; adb shell settings put global window_animation_scale 0
adb install -r real.apk; adb install -r fake.apk
adb logcat -c
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell cmd package set-home-activity $P/.MainActivity
adb shell settings put secure enabled_accessibility_services $P/$P.PowerService; adb shell settings put secure accessibility_enabled 1
adb shell am start -W -n $P/.MainActivity; sleep 4; shot 01home; foc home
adb shell input swipe 1192 76 1192 76 800; shot 02shorthold
adb shell input swipe 1192 76 1192 76 3500; shot 03pin
for k in 1 2; do tap 404 239; tap 640 239; tap 876 239; tap 404 357; [ $k = 1 ] && shot 04typed; tap 876 593; done; shot 05family
adb shell input keyevent BACK; sleep 1
tap 1100 712; shot 06off; tap 320 550; sleep 1
tap 950 400; sleep 4; shot 07itvx; foc itvx
tap 108 400; sleep 2; shot 08backhome; foc back
fam(){ adb shell input keyevent HOME; sleep 2; adb shell input swipe 1192 76 1192 76 3500; sleep 1; tap 404 239; tap 640 239; tap 876 239; tap 404 357; tap 876 593; sleep 1; }
adb shell dpm set-device-owner $P/.AdminReceiver
adb shell am start -n $P/.MainActivity; sleep 3; foc locked
btn(){ adb shell uiautomator dump /sdcard/u.xml >/dev/null; set -- $(adb shell cat /sdcard/u.xml | tr '>' '\n' | grep -i "text=\"$1\"" | grep -oE 'bounds="[^"]*"' | grep -oE '[0-9]+' | tail -4); echo "btn $*"; tap $((($1+$3)/2)) $((($2+$4)/2)); }
fam; tap 950 416; sleep 1; btn "power menu"; sleep 3; foc powermenu; shot 09powermenu; adb shell input keyevent BACK; sleep 21; foc after_power
fam; tap 950 652; sleep 2; shot 10remove; btn "remove"; sleep 4; foc removed; shot 11removed
echo "== owners"; adb shell dpm list-owners; echo "== uninstall"; adb uninstall $P
adb logcat -d | grep -E "NanLauncher|FATAL" | tail
exit 0
