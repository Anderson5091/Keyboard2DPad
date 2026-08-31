# Keyboard2DPad — Build Guide

Builds a native Android APK for the Fire TV Stick 4K (1st gen), Fire OS 6.7.1,
Android API 25, `armeabi-v7a`.

**Outputs**
```
app/build/outputs/apk/debug/app-debug.apk
app/build/outputs/apk/release/app-release.apk
```

## Requirements
| Tool | Version | Notes |
|---|---|---|
| JDK | 17 (Temurin) | AGP 8.x requirement; app targets Java 8 at runtime |
| Android SDK | compileSdk 34, build-tools 34 | minSdk 24 / targetSdk 25 |
| ADB | any | platform-tools; device at XXX.XXX.XXX.XXX:5555 |

No Google Play Services, no Play Store, no root, no internet at runtime.

## Build
With `ANDROID_HOME` set (the shared toolchain lives under
`C:\Users\ander\android-sdk` and `C:\Users\ander\mouse2dpad-tools`):

```bash
export JAVA_HOME="C:\\Users\\ander\\mouse2dpad-tools\\jdk17\\jdk-17.0.20.1+1"
export PATH="$JAVA_HOME/bin:C:\\Users\\ander\\mouse2dpad-tools\\gradle\\gradle-8.2\\bin:$PATH"
export ANDROID_HOME="C:\\Users\\ander\\android-sdk"
cd Keyboard2DPad
gradle :app:assembleDebug :app:assembleRelease --offline
```

The `--offline` flag uses the local Gradle cache + the `local-repo` Maven folder
(already warmed by the Mouse2DPad build); release lint is disabled in
`app/build.gradle`.

Verify:
```bash
aapt2 dump badging app/build/outputs/apk/debug/app-debug.apk | grep -E "package|sdkVersion|targetSdkVersion"
```
Expect `package: com.keyboard2dpad`, `sdkVersion:'24'`, `targetSdkVersion:'25'`.

## Install & launch
```bash
adb connect XXX.XXX.XXX.XXX:5555
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.keyboard2dpad/.MainActivity
```

Debug logs: `adb logcat -s Key2DPad:*`

## Notes
- The AccessibilityService must be enabled in Fire OS Settings → Accessibility →
  Downloaded applications → **Keyboard2DPad Controller** for global BACK/HOME.
- `scripts/adb_nav.py` provides global keyevent bridging (non-root, tag `Key2DPad`).
