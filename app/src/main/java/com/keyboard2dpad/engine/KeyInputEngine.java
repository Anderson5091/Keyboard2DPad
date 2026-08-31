package com.keyboard2dpad.engine;

import android.view.KeyEvent;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.keyboard2dpad.Prefs;

/**
 * KeyInputEngine — converts physical keyboard {@link KeyEvent}s into discrete
 * {@link MouseAction}s using the user-configurable remap map.
 *
 * Unlike a mouse (noisy motion), a keyboard emits one discrete event per press,
 * so each mapped key press maps 1:1 to one action. Mapped codes are those in
 * Prefs.getSourceIndexForKeyCode(): arrows, Enter, Esc, BackSpace, Tab.
 *
 * A key feature is the TOGGLE key (default F12): on key-down it flips the
 * controller on/off and is consumed, giving the user a from-the-keyboard on/off
 * when capture is "no-passthrough".
 */
public final class KeyInputEngine {

    public interface Listener {
        void onKeyAction(MouseAction action);
    }

    /** Called for the toggle key so the controller can be armed/disarmed. */
    public interface ToggleListener {
        void onToggle();
    }

    private final List<Listener> listeners = new CopyOnWriteArrayList<>();
    private ToggleListener toggleListener;
    private final Prefs prefs;

    public KeyInputEngine(Prefs prefs) {
        this.prefs = prefs;
    }

    public void addListener(Listener l) {
        if (l != null && !listeners.contains(l)) listeners.add(l);
    }
    public void removeListener(Listener l) { listeners.remove(l); }
    public void setToggleListener(ToggleListener l) { this.toggleListener = l; }

    /**
     * @return true if this key event was consumed (either mapped to an action,
     *         or it was the toggle key). When false, the caller should let the
     *         key pass through normally.
     */
    public boolean processKeyEvent(KeyEvent event) {
        if (event == null) return false;
        final int action = event.getAction();
        if (action != KeyEvent.ACTION_DOWN) return false;
        // Keep it discrete: ignore auto-repeat from a held key.
        if (event.getRepeatCount() != 0) return true; // consumed (held) — no more repeats

        final int keyCode = event.getKeyCode();

        // Toggle key always works (even when controller is off) so the user can
        // turn the controller on from the keyboard.
        if (keyCode == prefs.getToggleKey()) {
            if (toggleListener != null) toggleListener.onToggle();
            return true;
        }

        int src = prefs.getSourceIndexForKeyCode(keyCode);
        if (src < 0) return false; // unmapped key -> passthrough

        int act = prefs.actionForSource(src);
        if (act == Prefs.ACT_DISABLED) return false; // explicitly disabled
        if (act == Prefs.ACT_TOGGLE) {
            if (toggleListener != null) toggleListener.onToggle();
            return true;
        }

        MouseAction out = toAction(act, src, keyCode);
        if (out != null) emit(out);
        return true;
    }

    private MouseAction toAction(int act, int src, int keyCode) {
        String origin = PrefsKeyName(keyCode, src);
        switch (act) {
            case Prefs.ACT_DPAD_UP: return new MouseAction(MouseAction.Type.DPAD_UP, origin);
            case Prefs.ACT_DPAD_DOWN: return new MouseAction(MouseAction.Type.DPAD_DOWN, origin);
            case Prefs.ACT_DPAD_LEFT: return new MouseAction(MouseAction.Type.DPAD_LEFT, origin);
            case Prefs.ACT_DPAD_RIGHT: return new MouseAction(MouseAction.Type.DPAD_RIGHT, origin);
            case Prefs.ACT_SELECT: return new MouseAction(MouseAction.Type.SELECT, origin);
            case Prefs.ACT_BACK: return new MouseAction(MouseAction.Type.BACK, origin);
            case Prefs.ACT_HOME: return new MouseAction(MouseAction.Type.HOME, origin);
            case Prefs.ACT_MENU: return new MouseAction(MouseAction.Type.MENU, origin);
            default: return null;
        }
    }

    private String PrefsKeyName(int keyCode, int src) {
        String n = prefs.sourceName(src);
        return n + "(" + keyCode + ")";
    }

    private void emit(MouseAction action) {
        for (Listener l : listeners) {
            try { l.onKeyAction(action); } catch (Exception ignored) {}
        }
    }
}
