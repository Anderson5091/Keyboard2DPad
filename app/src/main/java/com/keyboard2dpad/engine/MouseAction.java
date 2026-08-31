package com.keyboard2dpad.engine;

/**
 * A discrete, normalised action produced by {@link KeyInputEngine} and consumed
 * by {@link DpadOutputEngine}. Mirrors Mouse2DPad's MouseAction and adds MENU.
 */
public final class MouseAction {

    public enum Type {
        DPAD_UP,
        DPAD_DOWN,
        DPAD_LEFT,
        DPAD_RIGHT,
        SELECT,      // DPAD_CENTER
        BACK,
        HOME,
        MENU,        // Fire TV menu button (KEYCODE_MENU = 82 / DPAD menu)
        SCROLL_UP,
        SCROLL_DOWN,
    }

    public final Type type;
    public final String origin;

    public MouseAction(Type type, String origin) {
        this.type = type;
        this.origin = origin;
    }

    @Override
    public String toString() {
        return type.name() + " (" + origin + ")";
    }
}
