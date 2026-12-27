# The Nan Launcher

By Phoenix Software. A two-button Android tablet launcher: **Sky Go** or **ITVX**, nothing else.

- Two huge buttons, a big clock, the day and part of the day.
- **Floating Home button** over Sky Go and ITVX, fullscreen video included.
- **Turn off** asks first, then switches the screen off.
- **Wi-Fi sign-in:** if the Wi-Fi wants a sign-in, the buttons give way to one "Sign in to Wi-Fi" button. The Wi-Fi's own page opens inside the launcher and closes once the internet works.
- **Family menu:** hold the padlock for 3 seconds, then enter the PIN. You choose the PIN the first time.

## Setup

1. Uninstall any older build (each build so far had a different signing key), then install this one.
2. Sign in to Sky Go and ITVX.
3. Hold the padlock, choose a PIN, then tap "Switch on the floating Home button" and turn on "The Nan Launcher buttons".
4. Set The Nan Launcher as the Home app.

### Locking it down (optional)

Take every account off the tablet, then with USB debugging on:

    adb shell dpm set-device-owner uk.phoenixsoftware.nanlauncher/.AdminReceiver

Open the launcher, then add the accounts back (family menu > Tablet settings).
Before uninstalling a locked copy, use family menu > "Remove the lock for good".

## Build

JDK 17 and Android SDK 35: `gradle :app:assembleRelease`. GitHub Actions builds every push; pushes to main also publish the APK under Releases.

For updates that install over the top, add repo secrets `KEYSTORE_B64` and `KEYSTORE_PASSWORD` (key alias `nan`).

The font is Atkinson Hyperlegible, SIL Open Font License (see `licenses/`).
