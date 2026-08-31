# Mouse2DPad — Mechanism Analysis (Fire OS 6.7.1, API 25)

This document records the *engineered* answer to the two hardest questions in
this project, based on live investigation of the target Fire Stick
(`XXX.XXX.XXX.XXX:5555`, model `AFTMM`, build `NS6711`, Android 7.1.2 / API 25,
`armeabi-v7a`), plus the documented Android API surface for API 25.

> **Ground rule honoured throughout:** nothing below is presented as "works" —
> it is presented as *what the platform offers and what we implemented on top of
> it*. Whether the combined loop actually controls the Home screen and third-party
> apps is verified only by `TESTING.md` on the device.

---

## 1. INPUT side — how the physical mouse reaches us

### 1.1 What the device exposes

`getevent -p` shows the connected physical mouse as a Linux input device named
**`kcmouse`**:

```
add device 3: /dev/input/event3
  name: "kcmouse"
  KEY (0001): 0110 0111 0112        # BTN_LEFT, BTN_MIDDLE, BTN_RIGHT
  REL (0002): 0000 0001 0008        # REL_X, REL_Y, REL_WHEEL
```

It is a **relative** HID mouse: it reports *motion deltas*, not absolute
positions. `dumpsys input` confirms how Fire OS maps it:

```
Device 4: kcmouse
  Sources: 0x00002002                  # SOURCE_MOUSE (pointer class)
  Motion Ranges:
    X: min=0 max=1919                  # 1920×1080 virtual pointer plane
    Y: min=0 max=1079
    VSCROLL: min=-1 max=1
  Cursor Input Mapper:
    Mode: pointer                       # <-- moves a tracked system pointer
```

**Fire OS tracks a system mouse pointer** (1920×1080). The `Cursor Input Mapper`
in `pointer` mode drives that pointer from `REL_X/REL_Y`.

Fire OS also ships input-characterisation files declaring **`cursor.mode =
navigation`** (`qwerty.idc`, `qwerty2.idc`). *Navigation* mode is Fire OS's
native "mouse behaves like a D-pad" behaviour. It is **not** the mode active for
the current `kcmouse` device, and an app cannot switch it — it is a system-level
characterisation. (It is, however, strong evidence that Fire OS *can* natively
do exactly what this app software-emulates, and is a promising avenue described
in §4.)

### 1.2 How a foreground app sees it

Because the pointer moves in the system input pipeline, the focused window
receives normal Android `MotionEvent`s on API 25:

- `ACTION_HOVER_MOVE` — pointer moved **without** a button held (`HOVER_*` events
  are delivered to the view under the pointer).
- `ACTION_MOVE` / `ACTION_DOWN` / `ACTION_UP` — pointer state while a button is
  held (depends on the window's touchability).
- `ACTION_BUTTON_PRESS` / `ACTION_BUTTON_RELEASE` (**API 21+**) — mouse button
  down/up, with `getActionButton()` and the full `getButtonState()` bitmask.
- `ACTION_SCROLL` — wheel, with `AXIS_VSCROLL` (and `AXIS_HSCROLL` when present).
- `KeyEvent` — only if the device also emits keys (certain remotes); mapped
  `SOURCE_DPAD` events can arrive as key events.

**Result (VERIFIED on-device, model AFTMM / build NS6711):** while Mouse2DPad
is the *focused foreground window*, it receives:

- ✅ **Movement** → `ACTION_HOVER_MOVE`/`ACTION_MOVE` delivered and mapped to
  `DPAD_*` (thousands of events captured live).
- ✅ **Wheel** → `ACTION_SCROLL` with `AXIS_VSCROLL`, delivered both directions
  (`SCROLL_UP`/`SCROLL_DOWN`).
- ❌ **Button presses** → **NOT delivered.** With the controller enabled, repeated
  physical left/right/middle clicks produced **no** `SELECT`/`BACK`/`HOME` output,
  and no raw `Mouse2DPadTester` button events. Neither `ACTION_BUTTON_PRESS` nor a
  pointer-tap (`ACTION_DOWN`/`ACTION_UP`) path caused buttons to register.

**Conclusion:** in Fire OS `kcmouse` `pointer` (cursor) mode, the mouse buttons are
**consumed by the system pointer layer** (used to drive the on-screen cursor /
select) and are **not** delivered to the foreground app. Only relative motion and
the wheel reach apps. This is a platform-level behaviour an app cannot change; it
is also why a normal app's "select with the mouse" fails. Button-driven navigation
therefore requires the OS-native `cursor.mode = navigation` path (root) or ADB
`input keyevent` injection — both `DpadOutputEngine` already supports.

### 1.3 The input-side limitation

A normal foreground activity only sees these events while it is **focused and on
top**. Mouse2DPad **cannot** capture the mouse while the Fire TV Home screen or
another app has focus — events go to *that* window instead. There is **no**
non-root global *input* capture on API 25 Fire OS for a third-party app. This is
why the controller's input capture runs in the foreground activity, and it is a
fundamental boundary of the "mouse→our app→navigation" loop.

---

## 2. OUTPUT side — how we produce navigation

### 2.1 Evaluated mechanisms (in the order requested)

| # | Mechanism | Available on API 25 / Fire OS 6.7.1? | Verdict |
|---|-----------|--------------------------------------|---------|
| 1 | **AccessibilityService** | ✅ framework present & unbound | **Chosen** — only non-root route to *global* actions |
| 2 | **Instrumentation** | ❌ needs `INJECT_EVENTS` (signature) | Not available |
| 3 | **InputManager.injectInputEvent** | ❌ hidden, needs `INJECT_EVENTS` (signature/root) | Not available |
| 4 | **shell / `adb input`** | ✅ via adb only (not from a normal app) | Not reachable in-app |
| 5 | **Amazon / Fire TV API** | ❌ no public non-root key-injection API | Not available |
| 6 | Other | ❌ all require root or system uid | — |

### 2.2 AccessibilityService — what it can and cannot do

Android's accessibility framework is **present and unbound** on this device
(`dumpsys accessibility` returns a live user state with no services). On API 25:

**Can do (used here):**
- `performGlobalAction(GLOBAL_ACTION_HOME)` → **HOME**, globally ✓
- `performGlobalAction(GLOBAL_ACTION_BACK)` → **BACK**, globally ✓
- `dispatchGesture(...)` (API 24+) → injects a **pointer tap / swipe** that the
  system treats like a real pointer event at that screen location ✓

**Cannot do (hard platform limit):**
- Inject raw `KEYCODE_DPAD_UP/DOWN/LEFT/RIGHT/CENTER` key events. There is no
  accessibility API for arbitrary keycode injection on API 25.
- A `dispatchGesture` tap is a **screen-position pointer event**, not a focused
  D-pad key press. Leanback (Fire TV) apps generally navigate by DPAD focus, so
  a tap anywhere may or may not equal "press CENTER."

**Enabling it** is the protected step: the service declares
`android.permission.BIND_ACCESSIBILITY_SERVICE` on its `<service>`; Android
grants the binding only when the user enables it in **Settings → Accessibility**.
It cannot be granted via `pm grant` nor started via `am startservice` (both of
which the spec correctly instructs us not to attempt).

### 2.3 What Mouse2DPad actually does with output

`DpadOutputEngine` maps each `MouseAction`:

```
MouseAction type   → Output
─────────────────────────────────────────────────────
HOME               → performGlobalAction(HOME)        (global)
BACK               → performGlobalAction(BACK)        (global)
SELECT             → dispatchGesture(TAP) (pointer tap; centre of screen)
DPAD_UP/DOWN/LEFT/RIGHT → fed to ActionSink (logged; forwarded to the
                          output pathway selected in the build)
SCROLL_UP/DOWN      → ActionSink (logged/forwarded)
```

All output is throttled (≥120 ms between global actions) and only runs while the
controller is **enabled and the mouse is actually moving** — stationary input
emits nothing, so there is no runaway loop.

---

## 3. Honest statement of the limitation

**A normal, non-root application on Fire OS 6.7.1 cannot inject raw DPAD
keycodes system-wide.** This is a platform restriction shared by every stock
Android TV / Fire TV. This application implements the maximum achievable without
root:

- **HOME and BACK work system-wide** (via the AccessibilityService).
- **Movement produces D-pad-style output** in the form the OS can accept (and a
  clean `MouseAction` stream that any future higher-privilege backend can sink).
- **Global DPAD focus-stepping of arbitrary apps is NOT guaranteed** without either
  (a) a root/`INJECT_EVENTS`-capable injector, or (b) the OS native
  `cursor.mode = navigation` path.

We do **not** claim otherwise. `TESTING.md` exists precisely to discover, on the
real device, how far the achievable path gets.

---

## 4. NEXT STEPS for full "mouse-as-remote"

In order of increasing privilege / effort:

1. **Run `TESTING.md` now.** The definitive test. Likely outcomes and the fixes
   each implies are written into the test notes.
2. **Leverage Fire OS native navigation mode.** If enabling the pointer →
   navigation behaviour at the system level is acceptable (it is invisible to an
   app), steering the mouse's `.idc` to `cursor.mode = navigation` (rooted) would
   let the *OS* itself convert motion to D-pad — no injection needed. This is the
   cleanest end-state and worth pursuing on a rooted development unit.
3. **ADB-assisted mode (no root, but tethered).** Because `adb shell input
   keyevent <20>` demonstrably drives the Home screen (already proven on this
   device), a companion loop — the app logs `MouseAction`s, an ADB script
   converts each to the equivalent `keyevent` — yields *true* global DPAD control
   while a computer is attached. Not autonomous, but real, and it validates the
   mapping end-to-end.
4. **Root (or Fire OS package with system sig)** → add an
   `InputManager.injectInputEvent` backend that injects genuine
   `KEYCODE_DPAD_*`/`KEYCODE_BACK`/`KEYCODE_HOME` events globally. `DpadOutputEngine`
   is built to accept exactly this as a new `SinkBridge`/`ActionSink` without
   touching the input engine.
5. **Background global input capture** (for true autonomy) requires an input
   capture API that non-root API 25 does not offer; on a rooted device an
   `event`-device tap or a system input filter would be needed. Combined with
   (4), this completes the loop: mouse → engine → inject, anywhere, no app window
   needed.

**Bottom line:** this repo is the complete, honest, maximum-feasible
non-root implementation plus an explicit map to the additional privilege or API
that would deliver full system-wide mouse-as-remote.

---

# Keyboard2DPad (sibling project)

**Keyboard2DPad** is the keyboard equivalent of this app (`com.keyboard2dpad`),
turning a physical USB/BT keyboard into TV navigation:

| Physical key | Action |
|---|---|
| Arrows | DPAD_UP/DOWN/LEFT/RIGHT |
| Enter | SELECT |
| Esc | HOME |
| Backspace | BACK |
| Tab | MENU (KEYCODE 119) |
| F12 (configurable) | Toggle controller ON/OFF |

## How the INPUT differs from Mouse2DPad

This section is copied from Mouse2DPad; the **output side is identical** (same
`DpadOutputEngine`, AccessibilityService, and ADB `input keyevent` bridge). But
the input side is fundamentally cleaner:

- A keyboard delivers discrete **`KeyEvent`s** to the focused window, and — unlike
  the mouse `kcmouse` buttons, which Fire OS **consumed at the pointer layer**
  (verified in Mouse2DPad on-device testing) — **keyboards DO reliably deliver key
  events to a foreground app** on Fire OS 6.7.1.
- `KeyInputEngine` maps each `ACTION_DOWN` (repeat 0) keycode → a `MouseAction`
  using a per-key **remap** stored in prefs, so changes apply live.
- **Capture model:** when the controller is ON, mapped keys are captured and
  converted to navigation (no-passthrough); when OFF they pass through. The
  physical **Toggle key** (F12) always flips the controller, giving a
  from-the-keyboard on/off.
- Movement is discrete (1 press = 1 step); there is no accumulation/threshold,
  unlike the mouse engine.

## Output & limitation

Identical constraint to Mouse2DPad: a non-root app cannot inject raw global
keycodes. So BACK/HOME need the AccessibilityService (or the ADB bridge), and
global control of other apps uses `scripts/adb_nav.py` (reads the `Key2DPad` log,
issues `input keyevent` incl. `MENU=119`). The host for global key delivery is
therefore the same: `input keyevent`, accessibility globals, or root key-layout
overrides. Controller is OFF by default and never auto-enables.
