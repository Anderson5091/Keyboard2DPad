package com.keyboard2dpad;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Settings / remap screen. Each physical source key cycles through its possible
 * target actions with a TV-friendly click-to-cycle button. Changes apply live.
 */
public final class SettingsActivity extends Activity {

    private Prefs prefs;

    // source index -> row id
    private static final int[] ROW_IDS = {
        R.id.rowArrowUp, R.id.rowArrowDown, R.id.rowArrowLeft, R.id.rowArrowRight,
        R.id.rowEnter, R.id.rowEsc, R.id.rowBackspace, R.id.rowTab
    };
    // source index -> short label
    private static final String[] LABELS = {
        "Up arrow", "Down arrow", "Left arrow", "Right arrow",
        "Enter", "Esc", "Backspace", "Tab"
    };
    // Toggle key row (id rowToggle) handled separately (not one of the 8 remaps).
    private static final int TOGGLE_ROW = R.id.rowToggle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        prefs = new Prefs(this);

        for (int src = 0; src < ROW_IDS.length; src++) {
            addRemapRow(ROW_IDS[src], LABELS[src], src);
        }

        // Toggle key: cycles through a small set of sensible default keys.
        final int[] toggleCandidates = {
                android.view.KeyEvent.KEYCODE_F12,
                android.view.KeyEvent.KEYCODE_F8,
                android.view.KeyEvent.KEYCODE_BACK,
        };
        Button btnToggle = tvButton("Toggle key: " + keyName(prefs.getToggleKey()));
        btnToggle.setOnClickListener(v -> {
            int cur = prefs.getToggleKey();
            int next = toggleCandidates[0];
            for (int i = 0; i < toggleCandidates.length; i++) {
                if (toggleCandidates[i] == cur) {
                    next = toggleCandidates[(i + 1) % toggleCandidates.length];
                    break;
                }
            }
            prefs.setToggleKey(next);
            btnToggle.setText("Toggle key: " + keyName(next));
        });
        LinearLayout rowToggle = findViewById(TOGGLE_ROW);
        rowToggle.addView(btnToggle, fullWidth());

        findViewById(R.id.btnSettingsBack).setOnClickListener(v -> finish());
    }

    private void addRemapRow(int rowId, String label, final int src) {
        LinearLayout row = findViewById(rowId);
        Button btn = tvButton(label + ": " + Prefs.actionLabel(prefs.actionForSource(src),
                getResources().getConfiguration().locale));
        btn.setOnClickListener(v -> {
            int cur = prefs.actionForSource(src);
            int next = (cur + 1) % 10; // ACT_* ids 0..9
            prefs.setActionForSource(src, next);
            btn.setText(label + ": " + Prefs.actionLabel(ptx(src),
                    getResources().getConfiguration().locale));
        });
        row.addView(btn, fullWidth());
    }

    private int ptx(int src) { return prefs.actionForSource(src); }

    private String keyName(int keyCode) {
        return android.view.KeyEvent.keyCodeToString(keyCode).replace("KEYCODE_", "");
    }

    private Button tvButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(24);
        b.setTextColor(0xFFF0F3F8);
        b.setBackgroundResource(R.drawable.btn_primary);
        b.setMinHeight(96);
        b.setPadding(32, 16, 32, 16);
        b.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        return b;
    }

    private LinearLayout.LayoutParams fullWidth() {
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 8, 0, 8);
        return lp;
    }
}
