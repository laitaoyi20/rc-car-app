package com.example.rccar;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

/**
 * 第二页：遥控（强制横屏）。
 *
 * 按钮行为是「点动」：
 *   按下 → 发字符，并每 150ms 重复一次（抗丢包）
 *   松开 → 停止重复，发一次松开码（默认 S = 停车）
 *
 * 离开页面、切后台都会主动发一次停车码，避免小车失控。
 */
public class ControlActivity extends Activity {

    private static final int REPEAT_MS = 150;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable repeatTask;
    private TextView status;

    private final int[] BUTTON_IDS = {
            R.id.btnForward, R.id.btnBackward, R.id.btnLeft, R.id.btnRight,
            R.id.btnSpinLeft, R.id.btnSpinRight, R.id.btnStop
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_control);
        status = findViewById(R.id.status);

        for (int i = 0; i < BUTTON_IDS.length; i++) {
            bind(BUTTON_IDS[i], i);
        }

        findViewById(R.id.btnEdit).setOnClickListener(v ->
                startActivity(new Intent(ControlActivity.this, EditActivity.class)));

        refreshStatus();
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

    /** 绑定一个按钮：按下发 press 码并开始重复，松开发 release 码 */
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
        final char code = BtnConfig.press(this, index);
        if (!BtLink.get().send(code)) {
            warnDisconnected();
            return;
        }
        startRepeat(code);
    }

    private void onRelease(int index) {
        stopRepeat();
        BtLink.get().send(BtnConfig.release(this, index));
    }

    private void startRepeat(final char code) {
        stopRepeat();
        repeatTask = new Runnable() {
            @Override
            public void run() {
                if (!BtLink.get().send(code)) {
                    stopRepeat();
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
        Toast.makeText(this, "蓝牙已断开，小车可能已停车", Toast.LENGTH_SHORT).show();
    }

    /** 离开页面 / 切后台：先停车，再停重复任务 */
    private void emergencyStop() {
        stopRepeat();
        BtLink.get().send(BtnConfig.press(this, 6));   // 6 = 刹车按钮
    }

    @Override
    protected void onPause() {
        super.onPause();
        emergencyStop();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopRepeat();
    }
}
