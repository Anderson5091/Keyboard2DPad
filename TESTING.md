# Keyboard2DPad — Test Plan (Fire OS 6.7.1)

Run on the Fire TV Stick 4K (model `AFTMM`, build `NS6711`). Preconditions: app
installed & launched, physical USB/BT keyboard connected.

---

## Test 1 — Launch
**Steps:** open Keyboard2DPad.
**Expected:** opens, main screen renders (CONTROLLER OFF, "Keyboard: ● Detected",
buttons ENABLE / TEST KEYBOARD / SELF TEST / SETTINGS / EMERGENCY STOP).
**Result:** ____

## Test 2 — KEY TEST captures keys
**Steps:** ENABLE → TEST KEYBOARD → press each key.
**Expected:** raw `KEYCODE_*` events appear on the Key Tester screen and in
logcat (`tag Key2DPad`), e.g. pressing Right shows `KEYCODE_DPAD_RIGHT`.
**Result:** ____

## Test 3 — Arrows → D-pad
**Steps:** controller ON, press Up/Down/Left/Right.
**Expected:** `OUT: DPAD_UP / DOWN / LEFT / RIGHT` in logcat.
**Result:** ____

## Test 4 — Enter = Select
**Steps:** press Enter.
**Expected:** `OUT: SELECT`.
**Result:** ____

## Test 5 — Esc = Home
**Steps:** press Esc.
**Expected:** `OUT: HOME`.
**Result:** ____

## Test 6 — Backspace = Back
**Steps:** press Backspace.
**Expected:** `OUT: BACK`.
**Result:** ____

## Test 7 — Tab = Menu
**Steps:** press Tab.
**Expected:** `OUT: MENU`.
**Result:** ____

## Test 8 — Toggle key
**Steps:** press F12 (default toggle) with controller OFF then ON.
**Expected:** controller flips ON/OFF each press; logcat shows
"Controller enabled." / "Controller disabled.".
**Result:** ____

## Test 9 — No-passthrough vs passthrough
**Steps:** controller ON, press a mapped key and an unmapped letter; then OFF.
**Expected:** ON → mapped keys consumed (only `OUT:`), letters pass through;
OFF → all keys pass through.
**Result:** ____

## Test 10 — Global control via ADB bridge
**Steps:** run `python scripts/adb_nav.py XXX.XXX.XXX.XXX:5555`, controller ON.
**Expected:** each `OUT:` produces a real `input keyevent` (arrows→19/20/21/22,
SELECT→23, BACK→4, HOME→3, MENU→119) on the focused window.
**Result:** ____

## Test 11 — Emergency / safety
- [ ] Controller starts OFF after install/reboot (never auto-enables).
- [ ] EMERGENCY STOP immediately disables.
- [ ] With controller OFF, keyboard behaves as a normal keyboard.

---

## What the results tell us
| Tests 2–8 pass | Keyboard2DPad captures the physical keyboard and maps every key correctly |
|---|---|
| Test 9 pass     | Capture/no-passthrough toggles correctly via the Toggle key |
| Test 10 pass    | Global navigation works through the ADB bridge |
| Any fail        | Investigate that specific mapping / capture path |
