# Keyboard2DPad — Fire TV Keyboard Controller

**Target:** Amazon Fire TV Stick 4K (1st gen) · Fire OS 6.7.1 · Android API 25 / Android 7.1.2 · `armeabi-v7a`

Keyboard2DPad turns a physical USB/Bluetooth **keyboard** into Fire TV navigation —
a keyboard sibling to [Mouse2DPad](../Mouse2DPad).

```
Physical Keyboard
      ↓
Fire OS key input
      ↓
Keyboard2DPad  (KeyInputEngine → MouseAction → DpadOutputEngine)
      ↓
Fire TV navigation   (BACK / HOME via Accessibility; all via adb bridge)
      ↓
Fire TV Home / Apps
```

## Default key map (fully remappable in Settings)

| Physical key | Action |
|---|---|
| Up / Down / Left / Right arrow | DPAD_UP / DOWN / LEFT / RIGHT |
| **Enter** | Select (DPAD_CENTER) |
| **Esc** | Home |
| **Backspace** | Back |
| **Tab** | Menu (Fire TV "blue" menu, KEYCODE 119) |
| **F12** (configurable) | Toggle controller ON/OFF from the keyboard |

**Capture model:** when the controller is ON, mapped keys are captured and converted
to navigation (no-passthrough); when OFF they pass through normally. The **Toggle key**
(F12) always works, so you can arm/disarm capture from the keyboard itself.

## Key difference vs Mouse2DPad

A keyboard delivers discrete `KeyEvent`s to the focused app — and, unlike the mouse
`kcmouse` buttons (which Fire OS consumed at the pointer layer on this device),
**keyboards DO reliably deliver keys to a foreground app**. So Keyboard2DPad captures
arrows / Enter / Esc / Backspace / Tab reliably while it has focus.

## Output limitation (same honest platform truth as Mouse2DPad)

A non-root app cannot inject raw global keycodes on Fire OS 6.7.1. So:
- **While focused:** mapped keys → navigation output via `DpadOutputEngine`
  (BACK/HOME via the AccessibilityService if enabled; MENU + D-pad via the output sink,
  all logged as `OUT: <TYPE>` on tag `Key2DPad`).
- **Global control of other apps:** `scripts/adb_nav.py` reads the `Key2DPad` log and
  issues real `adb shell input keyevent` (incl. `MENU=119`) — the proven non-root path.
- **Root:** OS-level key remap (`/system/usr/keylayout` overrides) makes it fully
  native. See `docs/MECHANISM.md`.

Controller is **OFF by default** after install and never auto-enables.

## Project layout

```
Keyboard2DPad/
├── app/src/main/java/com/keyboard2dpad/
│   ├── MainActivity.java            # main screen + key capture (dispatchKeyEvent)
│   ├── KeyTestActivity.java         # Phase 1 key diagnostic screen
│   ├── SettingsActivity.java        # remap UI
│   ├── Prefs.java                   # config + per-key remap
│   ├── ForegroundController.java    # wires KeyInputEngine → output; logs OUT:
│   ├── engine/{KeyInputEngine,MouseAction,DpadOutputEngine}.java
│   └── service/Key2DPadAccessibilityService.java
├── app/src/main/res/ & AndroidManifest.xml
├── scripts/adb_nav.py               # ADB keyevent bridge (tag Key2DPad, MENU=119)
├── docs/MECHANISM.md                # mechanism + verified findings
├── BUILD.md · TESTING.md
└── root/                            # root key-layout prep (system keymap override)
```

## Quick build & install

See `BUILD.md`. With the Android SDK + JDK 17 on PATH:

```bash
gradle :app:assembleDebug
adb connect XXX.XXX.XXX.XXX:5555
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.keyboard2dpad/.MainActivity
```

## Quick test

Open the app → **KEY TEST** screens shows raw key events as you press keys. Enable the
controller → arrows produce `OUT: DPAD_*`, Enter → `OUT: SELECT`, Esc → `OUT: HOME`,
Backspace → `OUT: BACK`, Tab → `OUT: MENU`. Run `scripts/adb_nav.py` on the PC to turn
those into real global keyevents. Full plan in `TESTING.md`.
