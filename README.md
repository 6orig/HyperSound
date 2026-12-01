# HyperSound

Total system sound customization via Xposed — targeting the **system framework (android / PhoneWindowManager)**.

## Hooks
- **PhoneWindowManager**: screen on/off (`interceptWakeUpOrSuspend`, `wakeUpFromPower`, `suspendPower`), power-key lock
- **PowerManager**: `wakeUp` / `goToSleep`
- **Fingerprint / Biometric**: auth success/fail
- **SoundPool / AudioManager**: touch feedback, keyboard, camera shutter, NFC, screenshot, volume change
- **BatteryService / SystemUI**: low battery, charging, low storage, notifications
- **ActivityManagerService**: boot sequence (`systemReady`)
- **Camera2**: shutter

## Events (18)
Screen On · Screen Off · Lock · Unlock · Fingerprint Success · Fingerprint Fail · Boot · Low Battery · Volume Change · Screenshot · Charging · Notification · Low Storage · Camera Shutter · NFC · Touch Feedback · Keyboard · System Error

## UI
- **Material You** (DynamicColors, Material3, `Theme.Material3.DayNight.NoActionBar`)
- **Floating bar with real liquid glass**: `RenderEffect` blur + refraction chain + gradient reflection/highlight overlays, draggable overlay (`TYPE_APPLICATION_OVERLAY`)
- **Polished animations**: every click triggers bounce / pulse / spring-in via `AnimationHelper`

## Build (GitHub Actions)
Push to `main` or `arena/**` → `.github/workflows/build.yml` builds `assembleDebug` on `ubuntu-latest` (JDK 17, Android SDK) and uploads the APK artifact. On `main` it also publishes a GitHub Release.

## Install
1. Download the APK from Actions artifacts / Releases
2. Install, enable in LSPosed/Xposed, select scope: `android`, `com.android.systemui`, `com.android.camera2`
3. Reboot, open HyperSound, pick sounds per event, enable floating bar
