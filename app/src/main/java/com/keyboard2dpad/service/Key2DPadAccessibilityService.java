package com.keyboard2dpad.service;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;

import com.keyboard2dpad.engine.DpadOutputEngine;
import com.keyboard2dpad.engine.MouseAction;

/**
 * The only non-root mechanism available on Fire OS 6.7.1 for performing GLOBAL
 * navigation actions (Home, Back) from behind another app's window.
 *
 * This service performs NO screen-content reading (canRetrieveWindowContent is
 * off). It exists purely to:
 *   - performGlobalAction(HOME)  -> home
 *   - performGlobalAction(BACK)  -> back
 *   - dispatchGesture(TAP)       -> select / pointer taps
 *
 * CRITICAL: it must be enabled by the user in Fire OS Settings ->
 * Accessibility -> Downloaded Applications -> Keyboard2DPad Controller. It cannot
 * be started with 'am startservice' and its BIND_ACCESSIBILITY_SERVICE binding
 * cannot be granted with 'pm grant' — Android protects those honours.
 *
 * Threading note: the service API requires calls on the main thread. The main
 * activity reaches this instance through {@link #instance()} once bound.
 */
public final class Key2DPadAccessibilityService extends AccessibilityService
        implements DpadOutputEngine.SinkBridge {

    private static final String TAG = "Key2DPad";

    /** Singleton reference so the main activity can drive output. */
    private static volatile Key2DPadAccessibilityService instance;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /** Throttle to prevent runaway / auto-repeat. Min gap (ms) between global actions. */
    private static final long MIN_OUTPUT_GAP_MS = 120;
    private long lastBackAt, lastHomeAt, lastTapAt;

    public static Key2DPadAccessibilityService instance() {
        return instance;
    }

    public static boolean isRunning() {
        return instance != null;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
        Log.i(TAG, "Accessibility service connected (Key2DPadController).");
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // We are passive: nothing to do with window/hover events directly.
        // Input is captured by the foreground activity (see MainActivity);
        // this service only provides the global output path.
    }

    @Override
    public void onInterrupt() {
        Log.w(TAG, "Accessibility service interrupted.");
    }

    @Override
    public boolean onUnbind(android.content.Intent intent) {
        instance = null;
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        instance = null;
        super.onDestroy();
    }

    // ------------------------------------------------------------------
    // SinkBridge implementation (called from DpadOutputEngine.execute)
    // ------------------------------------------------------------------

    @Override
    public boolean isServiceReady() {
        return instance == this && isServiceBound();
    }

    private boolean isServiceBound() {
        // If we are alive and connected, we are bound.
        return true;
    }

    @Override
    public boolean performBack() {
        final long now = android.os.SystemClock.uptimeMillis();
        if (now - lastBackAt < MIN_OUTPUT_GAP_MS) return true; // throttled, treated as handled
        lastBackAt = now;
        mainHandler.post(() -> performGlobalAction(GLOBAL_ACTION_BACK));
        return true;
    }

    @Override
    public boolean performHome() {
        final long now = android.os.SystemClock.uptimeMillis();
        if (now - lastHomeAt < MIN_OUTPUT_GAP_MS) return true;
        lastHomeAt = now;
        mainHandler.post(() -> performGlobalAction(GLOBAL_ACTION_HOME));
        return true;
    }

    @Override
    public boolean injectTap(int x, int y) {
        final long now = android.os.SystemClock.uptimeMillis();
        if (now - lastTapAt < MIN_OUTPUT_GAP_MS) return true;
        lastTapAt = now;
        if (x == 0 && y == 0) {
            // Tap at the centre of the screen (1920x1080 leanback).
            android.graphics.Point size = new android.graphics.Point();
            android.view.WindowManager wm = (android.view.WindowManager)
                    getSystemService(WINDOW_SERVICE);
            if (wm != null) wm.getDefaultDisplay().getSize(size);
            x = size.x / 2;
            y = size.y / 2;
        }
        final int tapX = x;
        final int tapY = y;
        mainHandler.post(() -> {
            Path path = new Path();
            path.moveTo(tapX, tapY);
            GestureDescription gd = new GestureDescription.Builder()
                    .addStroke(new GestureDescription.StrokeDescription(path, 0, 80))
                    .build();
            try {
                dispatchGesture(gd, null, null);
            } catch (Exception e) {
                Log.e(TAG, "dispatchGesture failed: " + e.getMessage());
            }
        });
        return true;
    }

    @Override
    public void forwardEvent(MouseAction action) {
        // Realised by the app's ForegroundController; see MainActivity.
    }
}
