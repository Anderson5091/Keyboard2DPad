package com.keyboard2dpad;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Typed configuration for Keyboard2DPad: controller state, the remappable key
 * map, and the toggle key. All in one SharedPreferences file, read live on each
 * key event so changes apply immediately.
 */
public final class Prefs {

    /** Target actions a physical source key can map to. */
    public static final int ACT_DPAD_UP = 0;
    public static final int ACT_DPAD_DOWN = 1;
    public static final int ACT_DPAD_LEFT = 2;
    public static final int ACT_DPAD_RIGHT = 3;
    public static final int ACT_SELECT = 4;
    public static final int ACT_BACK = 5;
    public static final int ACT_HOME = 6;
    public static final int ACT_MENU = 7;
    public static final int ACT_DISABLED = 8;
    public static final int ACT_TOGGLE = 9;

    private static final String FILE = "keyboard2dpad_prefs";
    private static final String KEY_CONTROLLER_ENABLED = "controller_enabled";
    private static final String KEY_TOGGLE = "toggle_key";
    private static final String KEY_DEBUG = "debug_logging";

    // Per-source-key remap storage.
    private static final String[] SRC = {
        "arrow_up", "arrow_down", "arrow_left", "arrow_right",
        "enter", "esc", "backspace", "tab"
    };

    private final SharedPreferences sp;

    public Prefs(Context ctx) {
        sp = ctx.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public boolean isControllerEnabled() {
        return sp.getBoolean(KEY_CONTROLLER_ENABLED, false); // default OFF
    }

    public void setControllerEnabled(boolean enabled) {
        sp.edit().putBoolean(KEY_CONTROLLER_ENABLED, enabled).apply();
    }

    /** Remap lookups: source index -> action id (defaults as requested). */
    public int actionForSource(int src) {
        int def;
        switch (src) {
            case 0: def = ACT_DPAD_UP; break;
            case 1: def = ACT_DPAD_DOWN; break;
            case 2: def = ACT_DPAD_LEFT; break;
            case 3: def = ACT_DPAD_RIGHT; break;
            case 4: def = ACT_SELECT; break;
            case 5: def = ACT_HOME; break;
            case 6: def = ACT_BACK; break;
            case 7: def = ACT_MENU; break;
            default: def = ACT_DISABLED; break;
        }
        return sp.getInt(SRC[src], def);
    }

    public void setActionForSource(int src, int action) {
        sp.edit().putInt(SRC[src], action).apply();
    }

    public String sourceName(int src) {
        if (src >= 0 && src < SRC.length) return SRC[src];
        return "source" + src;
    }

    /** The toggle key's keycode (default F12). */
    public int getToggleKey() {
        return sp.getInt(KEY_TOGGLE, android.view.KeyEvent.KEYCODE_F12);
    }

    public void setToggleKey(int keycode) {
        sp.edit().putInt(KEY_TOGGLE, keycode).apply();
    }

    public int getSourceIndexForKeyCode(int keyCode) {
        switch (keyCode) {
            case android.view.KeyEvent.KEYCODE_DPAD_UP: return 0;
            case android.view.KeyEvent.KEYCODE_DPAD_DOWN: return 1;
            case android.view.KeyEvent.KEYCODE_DPAD_LEFT: return 2;
            case android.view.KeyEvent.KEYCODE_DPAD_RIGHT: return 3;
            case android.view.KeyEvent.KEYCODE_ENTER:
            case android.view.KeyEvent.KEYCODE_NUMPAD_ENTER: return 4;
            case android.view.KeyEvent.KEYCODE_ESCAPE: return 5;
            case android.view.KeyEvent.KEYCODE_DEL: return 6;
            case android.view.KeyEvent.KEYCODE_TAB: return 7;
            default: return -1;
        }
    }

    public boolean isDebugLogging() { return sp.getBoolean(KEY_DEBUG, true); }
    public void setDebugLogging(boolean on) { sp.edit().putBoolean(KEY_DEBUG, on).apply(); }

    /** Human label for an action id (settings + status display). */
    public static String actionLabel(int a, java.util.Locale loc) {
        switch (a) {
            case ACT_DPAD_UP: return "D-pad Up";
            case ACT_DPAD_DOWN: return "D-pad Down";
            case ACT_DPAD_LEFT: return "D-pad Left";
            case ACT_DPAD_RIGHT: return "D-pad Right";
            case ACT_SELECT: return "Select";
            case ACT_BACK: return "Back";
            case ACT_HOME: return "Home";
            case ACT_MENU: return "Menu";
            case ACT_TOGGLE: return "Toggle On/Off";
            default: return "Disabled";
        }
    }
}
