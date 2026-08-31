package com.keyboard2dpad;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.keyboard2dpad.engine.MouseAction;
import com.keyboard2dpad.service.Key2DPadAccessibilityService;

/**
 * Keyboard2DPad main screen. While focused it receives physical keyboard
 * KeyEvents via dispatchKeyEvent. When the controller is ON, mapped keys
 * (arrows / Enter / Esc / Backspace / Tab) are captured and converted to
 * navigation actions; when OFF they pass through. The physical Toggle key
 * (default F12) always flips the controller on/off.
 */
public final class MainActivity extends Activity implements ForegroundController.Listener {

    private static final String TAG = "Key2DPad";

    private ForegroundController controller;
    private TextView statusBadge, tvKeyStatus, tvOutputStatus, tvAccessibility;
    private Button btnEnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_main);

        statusBadge = findViewById(R.id.statusBadge);
        tvKeyStatus = findViewById(R.id.tvKeyStatus);
        tvOutputStatus = findViewById(R.id.tvOutputStatus);
        tvAccessibility = findViewById(R.id.tvAccessibilityStatus);
        btnEnable = findViewById(R.id.btnEnable);

        controller = new ForegroundController(this);
        controller.addListener(this);

        findViewById(R.id.btnEnable).setOnClickListener(v -> toggleController());
        findViewById(R.id.btnTest).setOnClickListener(v ->
                startActivity(new Intent(this, KeyTestActivity.class)));
        findViewById(R.id.btnSelfTest).setOnClickListener(v -> runSelfTest());
        findViewById(R.id.btnSettings).setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));
        findViewById(R.id.btnEmergency).setOnClickListener(v -> emergencyStop());

        // Keep focus so the activity receives keys.
        findViewById(android.R.id.content).setFocusable(true);
        findViewById(android.R.id.content).setFocusableInTouchMode(true);
        findViewById(android.R.id.content).requestFocus();

        updateUi();
    }

    /** Capture every key event while the app is focused. */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        // When the controller is ON, mapped keys are consumed (no-passthrough).
        if (controller.isEnabled()) {
            boolean consumed = controller.onKeyEvent(event);
            if (consumed) return true;
        } else {
            // Even when OFF, always allow the physical Toggle key to arm the
            // controller. Feed everything that is mapped.
            if (event.getAction() == KeyEvent.ACTION_DOWN
                    && event.getRepeatCount() == 0) {
                if (controller.onKeyEvent(event)) return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private void toggleController() {
        controller.setEnabled(!controller.isEnabled());
        updateUi();
    }

    private void emergencyStop() {
        controller.setEnabled(false);
        updateUi();
        Toast.makeText(this, "EMERGENCY STOP — controller off.", Toast.LENGTH_SHORT).show();
    }

    /** SELF TEST — simulate each mapped key through the real engine path. */
    private void runSelfTest() {
        boolean wasEnabled = controller.isEnabled();
        if (!wasEnabled) controller.setEnabled(true);
        Log.i(TAG, "=== SELF TEST START (controller "
                + (controller.isEnabled() ? "ON" : "OFF") + ") ===");
        controller.feedKeyDown(KeyEvent.KEYCODE_DPAD_UP);
        controller.feedKeyDown(KeyEvent.KEYCODE_DPAD_DOWN);
        controller.feedKeyDown(KeyEvent.KEYCODE_DPAD_LEFT);
        controller.feedKeyDown(KeyEvent.KEYCODE_DPAD_RIGHT);
        controller.feedKeyDown(KeyEvent.KEYCODE_ENTER);
        controller.feedKeyDown(KeyEvent.KEYCODE_ESCAPE);
        controller.feedKeyDown(KeyEvent.KEYCODE_DEL);
        controller.feedKeyDown(KeyEvent.KEYCODE_TAB);
        Log.i(TAG, "=== SELF TEST END ===");
        if (!wasEnabled) {
            controller.setEnabled(false);
            updateUi();
        }
        Toast.makeText(this, "Self-test done. See logcat.", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateUi();
    }

    @Override
    public void onAction(MouseAction action, boolean enabled) {
        if (action != null) {
            Log.i(TAG, (enabled ? "OUT: " : "SKIP-off: ") + action.type.name());
        }
    }

    @Override
    public void onToggle(boolean nowEnabled) {
        runOnUiThread(this::updateUi);
    }

    private void updateUi() {
        boolean on = controller.isEnabled();
        statusBadge.setText(on ? R.string.status_on : R.string.status_off);
        statusBadge.setBackgroundResource(on ? R.drawable.status_badge_on : R.drawable.status_badge_off);
        btnEnable.setText(on ? R.string.btn_disable : R.string.btn_enable);
        tvKeyStatus.setText("Keyboard: " + (keyboardDetected() ? "● Detected" : "○ Not detected"));
        tvOutputStatus.setText(on ? "Output: ● Navigation Active" : "Output: ○ Standby");
        boolean a11y = isAccessibilityEnabled();
        tvAccessibility.setText(a11y
                ? "Accessibility service: ● enabled (Home/Back OK)"
                : "Accessibility service: ○ disabled — Home/Back via ADB");
        tvAccessibility.setTextColor(getColor(a11y ? R.color.k2d_ok : R.color.k2d_warn));
    }

    private boolean keyboardDetected() {
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice d = InputDevice.getDevice(id);
            if (d != null && (d.getSources() & InputDevice.SOURCE_KEYBOARD) != 0) return true;
        }
        return false;
    }

    private boolean isAccessibilityEnabled() {
        ComponentName cmp = new ComponentName(this, Key2DPadAccessibilityService.class);
        String enabled = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (enabled == null) return false;
        return flatten(enabled).contains(flatten(cmp.flattenToString()));
    }

    private static String flatten(String s) {
        return s == null ? "" : s.replace(":", "").replace("/", "");
    }
}
