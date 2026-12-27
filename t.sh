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
adb shell dpm set-device-owner $P/.AdminReceiver
adb shell am start -n $P/.MainActivity; adb shell input keyevent HOME; sleep 3; foc locked
adb shell am start -a android.settings.SETTINGS; sleep 2; foc settings_blocked; shot 09settings
adb shell input swipe 640 2 640 600 300; shot 10shade; foc shade
adb shell input keyevent APP_SWITCH; sleep 1; foc recents; shot 11recents
tap 950 400; sleep 3; foc itvx_locked; shot 12itvxlocked; adb shell input swipe 640 2 640 600 300; shot 13itvxshade
tap 108 400; sleep 2; foc back_locked; shot 14home
adb shell input swipe 1192 76 1192 76 3500; sleep 1; tap 404 239; tap 640 239; tap 876 239; tap 404 357; tap 876 593; shot 15familylocked
tap 950 230; sleep 3; foc fam_settings; shot 16tabletsettings; adb shell input keyevent HOME; sleep 2; foc relocked
tap 1100 712; tap 950 550; sleep 3; adb shell dumpsys power | grep mWakefulness=; adb shell input keyevent WAKEUP; sleep 3; foc woke; shot 17woke
adb shell input swipe 1192 76 1192 76 3500; sleep 1; tap 404 239; tap 640 239; tap 876 239; tap 404 357; tap 876 593
tap 950 230; sleep 3; foc set_again; tap 300 390; sleep 3; foc settings_sub; shot 18sub; adb shell input keyevent HOME; sleep 4; foc relocked2
adb shell input swipe 1192 76 1192 76 3500; sleep 1; tap 404 239; tap 640 239; tap 876 239; tap 404 357; tap 876 593
tap 300 625; tap 1190 64; shot 19stacked
adb shell settings put global captive_portal_https_url https://example.com/; adb shell settings put global captive_portal_http_url http://example.com/; adb shell settings put global captive_portal_fallback_url http://example.com/; adb shell settings put global captive_portal_other_fallback_urls http://example.com/
adb shell svc data disable; adb shell svc wifi disable; sleep 4; shot 20nowifi; adb shell svc wifi enable; sleep 20
adb shell dumpsys connectivity | grep -E "WIFI.*CAPTIVE|WIFI CONNECTED" | head -3 | cut -c1-300; shot 21portal; foc portal
tap 640 650; adb exec-out screencap -p > shots/22page.png; foc page; sleep 8; foc after_page; shot 23after
adb logcat -d | grep -E "NanLauncher|AndroidRuntime|FATAL" | tail -60
python3 -c "import glob" ; exit 0
