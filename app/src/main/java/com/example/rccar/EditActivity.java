package com.example.rccar;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * 第三页：编辑每个按钮的发送字符。
 *
 * STM32 端「收到的字节就是指令」，所以一个按钮只需要两个值：
 *   按下发什么、松开发什么。
 */
public class EditActivity extends Activity {

    private LinearLayout rows;
    private final EditText[] pressFields = new EditText[BtnConfig.KEYS.length];
    private final EditText[] releaseFields = new EditText[BtnConfig.KEYS.length];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit);
        rows = findViewById(R.id.rows);

        buildRows();

        findViewById(R.id.btnSave).setOnClickListener(v -> save());
        findViewById(R.id.btnReset).setOnClickListener(v -> {
            BtnConfig.resetAll(this);
            buildRows();
            Toast.makeText(this, "已恢复默认（F B L R A D S）", Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    private void buildRows() {
        rows.removeAllViews();

        TextView head = new TextView(this);
        head.setText("按钮          按下发送      松开发送");
        head.setTextSize(12);
        head.setPadding(0, 0, 0, 12);
        rows.addView(head);

        for (int i = 0; i < BtnConfig.KEYS.length; i++) {
            final int index = i;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, 10, 0, 10);

            TextView name = new TextView(this);
            name.setText(BtnConfig.NAMES[index]);
            name.setTextSize(15);
            name.setPadding(0, 0, 12, 0);
            row.addView(name, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            EditText press = makeField(String.valueOf(BtnConfig.press(this, index)));
            pressFields[index] = press;
            row.addView(press);

            TextView gap = new TextView(this);
            gap.setText("   ");
            row.addView(gap);

            EditText release = makeField(String.valueOf(BtnConfig.release(this, index)));
            releaseFields[index] = release;
            row.addView(release);

            rows.addView(row);
        }
    }

    private EditText makeField(String value) {
        EditText et = new EditText(this);
        et.setText(value);
        et.setTextSize(15);
        et.setGravity(Gravity.CENTER);
        et.setFilters(new InputFilter[]{new InputFilter.LengthFilter(1)});
        et.setWidth(140);
        return et;
    }

    private void save() {
        char[] press = new char[BtnConfig.KEYS.length];
        char[] release = new char[BtnConfig.KEYS.length];

        for (int i = 0; i < BtnConfig.KEYS.length; i++) {
            String p = pressFields[i].getText().toString().trim();
            String r = releaseFields[i].getText().toString().trim();

            if (p.isEmpty() || r.isEmpty()) {
                Toast.makeText(this, BtnConfig.NAMES[i] + "：不能留空", Toast.LENGTH_SHORT).show();
                return;
            }
            char pc = p.charAt(0);
            char rc = r.charAt(0);
            if (pc > 127 || rc > 127) {
                Toast.makeText(this, BtnConfig.NAMES[i] + "：必须是英文/数字字符（STM32 只认单个字节）",
                        Toast.LENGTH_LONG).show();
                return;
            }
            press[i] = pc;
            release[i] = rc;
        }

        for (int i = 0; i < BtnConfig.KEYS.length; i++) {
            BtnConfig.set(this, i, press[i], release[i]);
        }
        Toast.makeText(this, "已保存，返回控制页生效", Toast.LENGTH_SHORT).show();
        finish();
    }
}
