package com.movtery.zalithlauncher.input; // TODO: doi cho khop package trong repo cua ban

import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Tu lap phim giong Windows (do tre lap + toc do lap), thay cho cach lap cua Android.
 *
 * Cach dung (trong noi nhan KeyEvent cua game, vi du MinecraftGLSurface / dispatchKeyEvent):
 *
 *   private final KeyRepeatHelper repeatHelper = new KeyRepeatHelper((keyCode, event) -> {
 *       // Goi dung ham ban dang dung de gui phim xuong game, vi du:
 *       // CallbackBridge.sendKeycode(...) hoac ham gui phim hien co trong code ban
 *   });
 *
 *   if (repeatHelper.handle(event)) return true; // da xu ly xong, khong xu ly them
 *
 * Gia tri delay / interval lay tu cai dat (2 thanh truot):
 *   repeatHelper.setInitialDelayMs(250..1000);
 *   repeatHelper.setRepeatIntervalMs(15..100);
 */
public class KeyRepeatHelper {

    public interface RepeatSender {
        /** Gui mot lan nhan phim lap lai xuong game. */
        void onRepeat(int keyCode, KeyEvent originalDownEvent);
    }

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<Integer, Runnable> running = new HashMap<>();
    private final RepeatSender sender;

    private volatile long initialDelayMs = 500; // giong Windows (khoang 500ms)
    private volatile long repeatIntervalMs = 33; // khoang 30 ky tu/giay

    public KeyRepeatHelper(RepeatSender sender) {
        this.sender = sender;
    }

    public void setInitialDelayMs(long ms) {
        initialDelayMs = Math.max(0, ms);
    }

    public void setRepeatIntervalMs(long ms) {
        repeatIntervalMs = Math.max(5, ms);
    }

    /**
     * Goi ham nay dau tien khi nhan KeyEvent.
     * @return true neu la su kien lap cua Android (da bo qua), khi do khong can gui xuong game.
     *         false neu la su kien binh thuong, hay xu ly nhu cu.
     */
    public boolean handle(KeyEvent event) {
        final int keyCode = event.getKeyCode();

        switch (event.getAction()) {
            case KeyEvent.ACTION_DOWN:
                if (event.getRepeatCount() > 0) {
                    return true; // bo qua kieu lap cua Android
                }
                if (isModifier(keyCode)) {
                    return false; // Shift, Ctrl, Alt khong can lap
                }
                startRepeat(keyCode, event);
                return false;

            case KeyEvent.ACTION_UP:
                stopRepeat(keyCode);
                return false;

            default:
                return false;
        }
    }

    /** Goi khi mat focus, dong game hoac tam dung de tranh phim bi ket. */
    public void stopAll() {
        for (Runnable r : running.values()) {
            handler.removeCallbacks(r);
        }
        running.clear();
    }

    private void startRepeat(final int keyCode, final KeyEvent downEvent) {
        stopRepeat(keyCode);

        Runnable task = new Runnable() {
            @Override
            public void run() {
                sender.onRepeat(keyCode, downEvent);
                handler.postDelayed(this, repeatIntervalMs);
            }
        };
        running.put(keyCode, task);
        handler.postDelayed(task, initialDelayMs);
    }

    private void stopRepeat(int keyCode) {
        Runnable task = running.remove(keyCode);
        if (task != null) {
            handler.removeCallbacks(task);
        }
    }

    private static boolean isModifier(int keyCode) {
        return KeyEvent.isModifierKey(keyCode);
    }
}
