# Keyboard2DPad — On-TV To-Do (run when the Fire TV is reachable)

Everything here requires the Fire TV Stick 4K on the network, i.e. paused until
the TV is reachable (e.g. back home). The project is already **built, installed
and verified** (package `com.keyboard2dpad`, minSdk 24 / targetSdk 25, leanback
launcher). These are the remaining on-device checks and improvements.

---

## 0. Reconnect + make sure it is up to date
```bash
adb connect XXX.XXX.XXX.XXX:5555
adb devices
# The app should already be installed; if not:
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.keyboard2dpad/.MainActivity
```

## 1. Basic launch sanity
- [ ] App opens and shows the main screen (CONTROLLER OFF, "Keyboard: ● Detected").

## 2. KEY TEST — confirm key delivery (Phase 1)
- [ ] Press TEST KEYBOARD. Press each arrow, Enter, Esc, Backspace, Tab.
- [ ] Each key appears as a `KEYCODE_*` line (proof Fire OS delivers keys to the app).
- [ ] Confirm the app detects the keyboard ("Keyboard: ● Detected").

## 3. Default mapping (controller ON)
- [ ] Up/Down/Left/Right → `OUT: DPAD_UP/DOWN/LEFT/RIGHT`
- [ ] Enter → `OUT: SELECT`
- [ ] Esc → `OUT: HOME`
- [ ] Backspace → `OUT: BACK`
- [ ] Tab → `OUT: MENU`
- Watch: `adb logcat -s Key2DPad:*`

## 4. Toggle key (F12)
- [ ] With controller OFF, press F12 → controller turns ON.
- [ ] Press F12 again → controller OFF.
- [ ] While OFF, keys pass through; while ON, mapped keys are captured (no double-input).

## 5. Remap (Settings)
- [ ] Open SETTINGS; change e.g. Backspace → Select.
- [ ] Press Backspace → now `OUT: SELECT`.
- [ ] Change the Toggle key pick and confirm it still toggles.
- [ ] Restore defaults.

## 6. Global control via ADB bridge
- [ ] Run on the PC: `python scripts/adb_nav.py XXX.XXX.XXX.XXX:5555`
- [ ] With controller ON, press keys → the script issues real `input keyevent`
      (arrows→19/20/21/22, Select→23, Back→4, Home→3, Menu→119) to the focused app.

## 7. Accessibility for global BACK/HOME (optional)
- [ ] Fire OS Settings → Accessibility → Downloaded apps → **Keyboard2DPad Controller** → Enable.
- [ ] Re-test Esc (Home) and Backspace (Back) — should now act globally via the service.

## 8. Emergency / safety
- [ ] Controller starts OFF after reboot/install.
- [ ] EMERGENCY STOP disables immediately; no more `OUT:` after it.
- [ ] With controller OFF, keyboard is a normal keyboard.

---

## Backlog / nice-to-have (no TV needed to design)
- [ ] Add a physical-key remap "enable live" indicator on the main screen
      (which action each key currently maps to).
- [ ] Chase-hold: hold an arrow to auto-repeat D-pad steps (currently 1 step/press) —
      useful if the readout is per-press. Decide on config.
- [ ] Optional: expose SELF TEST result on-screen (toast list) in case logcat is
      not convenient.

## Notes
- If any mapping fails, capture diagnostic output:
  `adb logcat -d -s Key2DPad:* Key2DPadTester:*`
  and edit the relevant source under
  `app/src/main/java/com/keyboard2dpad/` (engine/KeyInputEngine.java for mapping).
- The machine/toolchain stays as-is (JDK 17, Gradle 8.2, SDK) — rebuild offline:
  `gradle :app:assembleDebug :app:assembleRelease --offline`
