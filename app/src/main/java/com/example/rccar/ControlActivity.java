package com.example.rccar;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

/**
 * 第二页：遥控（强制横屏）。
 *
 * 按下 → 发一帧命令，并每 150 ms 重发（抗丢包）
 * 松开 → 发松开命令（默认 0x00 停止）
 * 离开页面 → 发停车帧
 *
 * 小车端有 500ms 超时保护，所以重发间隔必须小于 500ms。
 */
public class ControlActivity extends Activity {

    private static final int REPEAT_MS = 150;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable repeatTask;

    private TextView status;
    private TextView speedLabel;
    private SeekBar speedBar;

    private int speed = 50;
    private int holdingCmd = -1;

    private final int[] BUTTON_IDS = {
            R.id.btnForward, R.id.btnBackward, R.id.btnLeft, R.id.btnRight,
            R.id.btnSpinLeft, R.id.btnSpinRight, R.id.btnStop
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_control);

        status = findViewById(R.id.status);
        speedLabel = findViewById(R.id.speedLabel);
        speedBar = findViewById(R.id.speedBar);

        speed = BtnConfig.speed(this);
        speedBar.setProgress(speed);
        updateSpeedLabel();

        speedBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                speed = progress;
                updateSpeedLabel();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                BtnConfig.setSpeed(ControlActivity.this, speed);
            }
        });

        for (int i = 0; i < BUTTON_IDS.length; i++) {
            bind(BUTTON_IDS[i], i);
        }

        findViewById(R.id.btnEdit).setOnClickListener(v ->
                startActivity(new Intent(ControlActivity.this, EditActivity.class)));

        refreshStatus();
    }

    private void updateSpeedLabel() {
        speedLabel.setText("速度 " + speed);
    }

    private void refreshStatus() {
        if (BtLink.get().isConnected()) {
            status.setText("已连接：" + BtLink.get().deviceName());
            status.setTextColor(0xFF15803D);
        } else {
            status.setText("已断开");
            status.setTextColor(0xFFC0392B);
        }
    }

    private void bind(int viewId, final int index) {
        View view = findViewById(viewId);
        view.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.setPressed(true);
                    onPress(index);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.setPressed(false);
                    onRelease(index);
                    return true;
                default:
                    return false;
            }
        });
    }

    private void onPress(int index) {
        int cmd = BtnConfig.pressCmd(this, index);
        if (!BtLink.get().sendFrame(cmd, speed)) {
            warnDisconnected();
            return;
        }
        holdingCmd = cmd;
        startRepeat();
    }

    private void onRelease(int index) {
        stopRepeat();
        holdingCmd = -1;
        BtLink.get().sendFrame(BtnConfig.releaseCmd(this, index), 0);
    }

    /** 每 150ms 重发一次当前按住的动作，速度取滑块当前值 */
    private void startRepeat() {
        stopRepeat();
        repeatTask = new Runnable() {
            @Override
            public void run() {
                if (holdingCmd < 0) {
                    return;
                }
                if (!BtLink.get().sendFrame(holdingCmd, speed)) {
                    stopRepeat();
                    holdingCmd = -1;
                    warnDisconnected();
                    return;
                }
                handler.postDelayed(this, REPEAT_MS);
            }
        };
        handler.postDelayed(repeatTask, REPEAT_MS);
    }

    private void stopRepeat() {
        if (repeatTask != null) {
            handler.removeCallbacks(repeatTask);
            repeatTask = null;
        }
    }

    private void warnDisconnected() {
        refreshStatus();
        Toast.makeText(this, "蓝牙已断开，小车会在 0.5 秒内自动停车", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopRepeat();
        holdingCmd = -1;
        BtLink.get().sendStop();
    }

    @Override
    protected void onResume() {
        super.onResume();
        speed = BtnConfig.speed(this);
        speedBar.setProgress(speed);
        updateSpeedLabel();
        refreshStatus();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopRepeat();
    }
}
