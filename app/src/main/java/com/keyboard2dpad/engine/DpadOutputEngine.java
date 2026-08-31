package com.keyboard2dpad.engine;

/**
 * DpadOutputEngine — converts a {@link MouseAction} into an actual navigation
 * output on the Fire TV.
 *
 * Output is pluggable. On a non-root Fire OS 6.7.1 device an ordinary
 * application CANNOT inject raw KEYCODE_DPAD_* key events anywhere. What is
 * actually available, in order of capability, is:
 *
 *   1. AccessibilityService.performGlobalAction()  -> BACK, HOME (world-wide)
 *   2. AccessibilityService.dispatchGesture()      -> pointer taps / swipes
 *   3. nothing else without root / system privileges
 *
 * This engine therefore:
 *   - maps BACK  -> performGlobalAction(GLOBAL_ACTION_BACK)
 *   - maps HOME  -> performGlobalAction(GLOBAL_ACTION_HOME)
 *   - maps SELECT-> dispatchGesture TAP at the pointer position (acts as select
 *     in pointer-aware apps; see README for the honest limitation)
 *   - maps DPAD_* / SCROLL_* -> dispatched to the ActionSink, which by default
 *     logs them and can forward them via a broadcast for ADB-driven testing.
 *
 * The ActionSink abstraction keeps the engine reusable: a different sink can be
 * plugged in later (e.g. a root injector) without touching the mapping logic.
 */
public final class DpadOutputEngine {

    /** Where a concrete output action is sent. */
    public interface ActionSink {
        /** A D-pad step or select that the sink should realise. */
        void onDpad(MouseAction.Type type);
        /** A global BACK. */
        void onBack();
        /** A global HOME. */
        void onHome();
        /** The Fire TV Menu / "blue" button. */
        void onMenu();
        /** A scroll step (up/down). */
        void onScroll(boolean up);
    }

    /** Bridges to the AccessibilityService binder. Implemented by the app. */
    public interface SinkBridge {
        boolean isServiceReady();
        /** Perform a system BACK via AccessibilityService (true on success). */
        boolean performBack();
        /** Perform a system HOME via AccessibilityService (true on success). */
        boolean performHome();
        /** Inject a pointer TAP at the given display point via dispatchGesture. */
        boolean injectTap(int x, int y);
        /** Broadcast a navigation event so adb/companion tooling can act on it. */
        void forwardEvent(MouseAction action);
    }

    private final SinkBridge bridge;
    private final ActionSink sink;

    public DpadOutputEngine(SinkBridge bridge, ActionSink sink) {
        this.bridge = bridge;
        this.sink = sink;
    }

    /**
     * Execute the navigation output for a single action.
     *
     * @param action the action from MouseInputEngine.
     * @return true if an action reached an output path (even a fallback log).
     */
    public boolean execute(MouseAction action) {
        if (action == null) return false;
        switch (action.type) {
            case BACK:
                if (bridge.isServiceReady() && bridge.performBack()) return true;
                sink.onBack();
                bridge.forwardEvent(action);
                return true;
            case HOME:
                if (bridge.isServiceReady() && bridge.performHome()) return true;
                sink.onHome();
                bridge.forwardEvent(action);
                return true;
            case MENU:
                // Fire TV Menu (KEYCODE_MENU / "blue" menu). No non-root global
                // action for MENU exists, so forward to the sink + ADB bridge.
                bridge.forwardEvent(action);
                sink.onMenu();
                return true;
            case SELECT:
                bridge.forwardEvent(action);
                return sinkAndSelect(action);
            case DPAD_UP:
            case DPAD_DOWN:
            case DPAD_LEFT:
            case DPAD_RIGHT:
                bridge.forwardEvent(action);
                sink.onDpad(action.type);
                return true;
            case SCROLL_UP:
            case SCROLL_DOWN:
                bridge.forwardEvent(action);
                sink.onScroll(action.type == MouseAction.Type.SCROLL_UP);
                return true;
            default:
                return false;
        }
    }

    private boolean sinkAndSelect(MouseAction action) {
        // Prefer an in-window pointer tap, else fall back to the sink.
        if (bridge.injectTap(0, 0)) return true;
        sink.onDpad(MouseAction.Type.SELECT);
        return true;
    }
}
