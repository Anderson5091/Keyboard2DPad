package com.keyboard2dpad;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * PHASE 1 — KEY2DPAD KEY TESTER. Shows, live, every KeyEvent the focused window
 * receives from a physical keyboard: keycode, KEYCODE_* name, action, source,
 * repeat count. Keyboards DO deliver KeyEvents to a focused app on Fire OS.
 */
public final class KeyTestActivity extends Activity {

    private TextView tvKeyStatus, tvLastKey, tvLog;
    private ScrollView logScroll;
    private boolean paused;

    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_key_test);

        tvKeyStatus = findViewById(R.id.tvKeyStatus);
        tvLastKey = findViewById(R.id.tvLastKey);
        tvLog = findViewById(R.id.tvLog);
        logScroll = findViewById(R.id.logScroll);

        Button btnClear = findViewById(R.id.btnClear);
        Button btnPause = findViewById(R.id.btnPause);
        Button btnBack = findViewById(R.id.btnBack);

        btnClear.setOnClickListener(v -> tvLog.setText(""));
        btnPause.setOnClickListener(v -> {
            paused = !paused;
            btnPause.setText(paused ? R.string.tester_resume : R.string.tester_pause);
        });
        btnBack.setOnClickListener(v -> finish());
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            tvKeyStatus.setText("Keyboard input received.");
            tvLastKey.setText(KeyEvent.keyCodeToString(event.getKeyCode())
                    + " (keyCode=" + event.getKeyCode() + ")");
            log("DOWN  " + KeyEvent.keyCodeToString(event.getKeyCode())
                    + "  code=" + event.getKeyCode()
                    + "  repeat=" + event.getRepeatCount()
                    + "  src=" + Integer.toHexString(event.getSource()));
        } else if (event.getAction() == KeyEvent.ACTION_UP) {
            log("UP    " + KeyEvent.keyCodeToString(event.getKeyCode())
                    + "  code=" + event.getKeyCode());
        }
        return false; // do not consume — pass through for testing
    }

    private void log(final String line) {
        if (paused) return;
        handler.post(() -> {
            String cur = tvLog.getText().toString();
            if (!cur.equals("(press arrow / enter / esc / backspace / tab keys...)")) {
                cur = cur + "\n";
            } else {
                cur = "";
            }
            tvLog.setText(cur + line);
            logScroll.post(() -> logScroll.fullScroll(ScrollView.FOCUS_DOWN));
        });
    }
}
