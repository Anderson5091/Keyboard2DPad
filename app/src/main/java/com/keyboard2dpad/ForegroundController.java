package com.keyboard2dpad;

import android.content.Context;
import android.util.Log;
import android.view.KeyEvent;

import com.keyboard2dpad.engine.DpadOutputEngine;
import com.keyboard2dpad.engine.KeyInputEngine;
import com.keyboard2dpad.engine.MouseAction;
import com.keyboard2dpad.service.Key2DPadAccessibilityService;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * ForegroundController wires the reusable pipeline together for the activity:
 *
 *   KeyEvent (from the focused window)
 *        |
 *        v
 *   KeyInputEngine  --remap-->  MouseAction   (or Toggle -> controller on/off)
 *        |
 *        v
 *   DpadOutputEngine  ---->  Fire TV navigation (Accessibility global actions)
 *        |
 *        v
 *   "OUT: <TYPE>" log  (consumed by adb_nav.py for global keyevent injection)
 *
 * The controller is OFF by default. While OFF, mapped keys pass through the app
 * normally (no-passthrough is only active when ON). The physical Toggle key
 * always arms/disarms the controller.
 */
public final class ForegroundController {

    public interface Listener {
        void onAction(MouseAction action, boolean enabled);
        void onToggle(boolean nowEnabled);
    }

    private static final String TAG = "Key2DPad";

    private final Prefs prefs;
    private final KeyInputEngine input;
    private final DpadOutputEngine output;
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();

    public ForegroundController(Context context) {
        Context app = context.getApplicationContext();
        this.prefs = new Prefs(app);
        this.input = new KeyInputEngine(prefs);
        this.output = new DpadOutputEngine(new AccessibilitySinkBridge(), new LogSink());
        this.input.addListener(this::onKeyAction);
        this.input.setToggleListener(this::toggleController);
    }

    public KeyInputEngine getInputEngine() { return input; }
    public Prefs getPrefs() { return prefs; }

    public boolean isEnabled() { return prefs.isControllerEnabled(); }

    public void setEnabled(boolean enabled) {
        prefs.setControllerEnabled(enabled);
        Log.i(TAG, enabled ? "Controller enabled." : "Controller disabled; keys pass through.");
        for (Listener l : listeners) {
            try { l.onToggle(enabled); } catch (Exception ignored) {}
        }
    }

    public void addListener(Listener l) { if (l != null && !listeners.contains(l)) listeners.add(l); }
    public void removeListener(Listener l) { listeners.remove(l); }

    /**
     * Called for every key event from the activity. When the controller is ON,
     * mapped keys are consumed and turned into actions (no-passthrough); when
     * OFF they are not consumed and pass through normally. The Toggle key always
     * flips state and is consumed.
     */
    public boolean onKeyEvent(KeyEvent event) {
        return input.processKeyEvent(event);
    }

    private void toggleController() {
        setEnabled(!isEnabled());
    }

    private void onKeyAction(MouseAction action) {
        boolean enabled = isEnabled();
        if (enabled) {
            output.execute(action);
        }
        for (Listener l : listeners) {
            try { l.onAction(action, enabled); } catch (Exception ignored) {}
        }
    }

    /** Feed synthetic key events for the SELF TEST — same engine path as real keys. */
    public boolean feedKeyDown(int keyCode) {
        long now = android.os.SystemClock.uptimeMillis();
        KeyEvent ev = new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0);
        return input.processKeyEvent(ev);
    }

    // ------------------------------------------------------------------
    // Bridge to the AccessibilityService for global BACK/HOME, else LogSink.
    // ------------------------------------------------------------------

    private final class AccessibilitySinkBridge implements DpadOutputEngine.SinkBridge {
        @Override public boolean isServiceReady() { return Key2DPadAccessibilityService.isRunning(); }
        @Override public boolean performBack() {
            Key2DPadAccessibilityService s = Key2DPadAccessibilityService.instance();
            return s != null && s.performBack();
        }
        @Override public boolean performHome() {
            Key2DPadAccessibilityService s = Key2DPadAccessibilityService.instance();
            return s != null && s.performHome();
        }
        @Override public boolean injectTap(int x, int y) {
            Key2DPadAccessibilityService s = Key2DPadAccessibilityService.instance();
            return s != null && s.injectTap(x, y);
        }
        @Override public void forwardEvent(MouseAction action) { /* ADB script observes logcat */ }
    }

    private static final class LogSink implements DpadOutputEngine.ActionSink {
        @Override public void onDpad(MouseAction.Type t) { Log.i(TAG, "OUTPUT (log sink): " + t.name()); }
        @Override public void onBack() { Log.i(TAG, "OUTPUT (log sink): BACK"); }
        @Override public void onHome() { Log.i(TAG, "OUTPUT (log sink): HOME"); }
        @Override public void onMenu() { Log.i(TAG, "OUTPUT (log sink): MENU"); }
        @Override public void onScroll(boolean up) { Log.i(TAG, "OUTPUT (log sink): SCROLL " + (up ? "UP" : "DOWN")); }
    }
}
