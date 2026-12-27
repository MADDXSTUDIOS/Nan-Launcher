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
fam; tap 950 258; sleep 4; foc settings; shot 09settings; tap 300 390; sleep 3; foc sub; shot 10sub
adb shell input keyevent HOME; sleep 3; foc relocked; adb shell am start -a android.settings.SETTINGS; sleep 1; foc blocked_again
adb shell input swipe 640 2 640 600 300; shot 11shade
fam; tap 580 628; shot 12toggle; tap 1190 64; shot 13stacked
tap 640 420; sleep 3; foc itvx; shot 14itvx; tap 108 400; sleep 2; foc back
fam; tap 950 416; shot 15power; adb shell input keyevent BACK
fam; tap 950 574; sleep 5; foc exit; shot 16exit
adb shell input keyevent HOME; sleep 2; foc after_exit; shot 17afterexit
adb shell am start -n $P/.MainActivity; sleep 3; foc stays_unlocked
adb shell input swipe 1192 76 1192 76 3500; sleep 1; tap 404 239; tap 640 239; tap 876 239; tap 404 357; tap 876 593; shot 18pausedmenu; tap 950 574; sleep 3; foc locked_again
adb logcat -d | grep -E "NanLauncher|FATAL" | tail; 
adb shell reboot; adb wait-for-device; sleep 50; foc after_reboot; shot 19reboot
fam; tap 950 652; sleep 1; shot 20remove; adb shell uiautomator dump /sdcard/u.xml; XY=$(adb shell cat /sdcard/u.xml | grep -oE 'text="(REMOVE|Remove)"[^>]*bounds="[^"]*"' | grep -oE '[0-9]+' | tail -4 | tr '\n' ' '); set -- $XY; tap $((($1+$3)/2)) $((($2+$4)/2)); sleep 3; foc removed; adb shell dpm list-owners; adb uninstall $P
adb logcat -d | grep -E "NanLauncher|AndroidRuntime|FATAL" | tail -60
python3 -c "import glob" ; exit 0
