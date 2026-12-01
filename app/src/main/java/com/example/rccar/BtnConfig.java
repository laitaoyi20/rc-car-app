package com.example.rccar;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 按钮配置：每个按钮"按下"和"松开"分别发什么字符。
 *
 * 注意：STM32 端收到的字节本身就是指令，所以"连接信号"和"发送信号"是同一个东西，
 * 这里只存发送值。
 */
public class BtnConfig {

    /** 7 个按钮的键、显示名、默认按下码、默认松开码 */
    public static final String[] KEYS = {
            "forward", "backward", "left", "right", "spin_left", "spin_right", "stop"
    };
    public static final String[] NAMES = {
            "前进", "后退", "左转", "右转", "原地左旋", "原地右旋", "刹车"
    };
    public static final char[] DEFAULT_PRESS = {'F', 'B', 'L', 'R', 'A', 'D', 'S'};
    public static final char DEFAULT_RELEASE = 'S';

    private static final String PREF = "btn_config";

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static char press(Context c, int index) {
        String v = sp(c).getString(KEYS[index] + "_press", null);
        return (v == null || v.isEmpty()) ? DEFAULT_PRESS[index] : v.charAt(0);
    }

    public static char release(Context c, int index) {
        String v = sp(c).getString(KEYS[index] + "_release", null);
        return (v == null || v.isEmpty()) ? DEFAULT_RELEASE : v.charAt(0);
    }

    public static void set(Context c, int index, char press, char release) {
        sp(c).edit()
                .putString(KEYS[index] + "_press", String.valueOf(press))
                .putString(KEYS[index] + "_release", String.valueOf(release))
                .apply();
    }

    public static void resetAll(Context c) {
        sp(c).edit().clear().apply();
    }

    /** 十六进制展示，例如 F -> 0x46 */
    public static String hex(char ch) {
        return String.format("0x%02X", (int) ch);
    }
}
