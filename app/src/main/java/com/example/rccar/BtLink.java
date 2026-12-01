package com.example.rccar;

import android.bluetooth.BluetoothSocket;

import java.io.IOException;
import java.io.OutputStream;

/**
 * 蓝牙连接的单例：整个 App 共用一条 socket。
 *
 * 页面之间跳转时不会断连，控制页和编辑页都从这里拿。
 */
public class BtLink {

    private static final BtLink INSTANCE = new BtLink();

    public static BtLink get() {
        return INSTANCE;
    }

    private BluetoothSocket socket;
    private OutputStream out;
    private String deviceName = "";

    private BtLink() {
    }

    public synchronized void attach(BluetoothSocket s, String name) throws IOException {
        socket = s;
        out = s.getOutputStream();
        deviceName = name == null ? "" : name;
    }

    public synchronized boolean isConnected() {
        return socket != null && socket.isConnected() && out != null;
    }

    public synchronized String deviceName() {
        return deviceName;
    }

    /** 发送一个字符。失败返回 false（通常是对方断开）。 */
    public synchronized boolean send(char ch) {
        if (out == null) {
            return false;
        }
        try {
            out.write(ch);
            out.flush();
            return true;
        } catch (IOException e) {
            close();
            return false;
        }
    }

    public synchronized void close() {
        try {
            if (out != null) {
                out.close();
            }
        } catch (IOException ignored) {
        }
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException ignored) {
        }
        out = null;
        socket = null;
        deviceName = "";
    }
}
