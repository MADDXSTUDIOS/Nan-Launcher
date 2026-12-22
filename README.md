# The Nan Launcher

By Phoenix Software. A temporary two-button Android tablet launcher:
**Sky Go** or **ITVX**, nothing else. Made for Aaron's nan in hospital.

- Two huge buttons, clock, one instruction: "Tap what you want to watch. Press Home to come back here."
- Registers as a Home app (CATEGORY_HOME): set it as the default Home app and
  the Home button always returns to the two buttons.
- No lock/kiosk mode: easy to undo when she's home (Settings > Apps > Default apps > Home app).
- Friendly message if an app isn't installed.

Packages: Sky Go `com.bskyb.skygo`, ITVX `air.ITVMobilePlayer`
(declared in the manifest `<queries>` block for Android 11+ package visibility).

## Build

Needs JDK 17 + Android SDK (compileSdk 35). Open in Android Studio, or:

    gradle :app:assembleDebug

APK lands in `app/build/outputs/apk/debug/`. Install on the tablet, sign in to
Sky Go and ITVX first, sort the hospital Wi-Fi, then set The Nan Launcher as
the default Home app.

## Status

v0.1.0 scaffold (2026-12-22). Not yet compiled: no JDK/Android SDK on the
build machine where it was written. First compile is the next step.
