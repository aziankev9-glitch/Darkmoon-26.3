package ru.zhukhly.towerbot;

import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class OverlayService extends Service {
    private WindowManager windowManager;
    private View currentView;
    private boolean expanded = false;

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (windowManager == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (currentView == null) showBubble();
        return START_NOT_STICKY;
    }

    private WindowManager.LayoutParams layoutParams(int width, int height) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
            width, height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        );
        p.gravity = Gravity.TOP | Gravity.END;
        p.x = dp(12);
        p.y = dp(180);
        return p;
    }

    private TextView makeText(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextColor(Color.WHITE);
        t.setTextSize(size);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private void attach(View view, WindowManager.LayoutParams params) {
        try {
            windowManager.addView(view, params);
            currentView = view;
        } catch (WindowManager.BadTokenException | SecurityException | IllegalStateException e) {
            currentView = null;
            stopSelf();
        }
    }

    private void detachCurrent() {
        View old = currentView;
        currentView = null;
        if (old != null && windowManager != null) {
            try {
                if (old.isAttachedToWindow()) windowManager.removeViewImmediate(old);
            } catch (IllegalArgumentException | IllegalStateException ignored) {
                // View was already detached by Android.
            }
        }
    }

    private void showBubble() {
        expanded = false;
        TextView bubble = makeText("Ж", 22);
        bubble.setBackgroundColor(0xEEFF642E);
        bubble.setPadding(dp(16), dp(10), dp(16), dp(10));
        bubble.setOnClickListener(v -> showPanel());
        attach(bubble, layoutParams(dp(58), dp(58)));
    }

    private void showPanel() {
        if (expanded) return;
        detachCurrent();
        expanded = true;

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        box.setBackgroundColor(0xF0182034);

        TextView head = makeText("ЖУХЛЫЙ БОТ  •  0.1", 17);
        box.addView(head);

        TextView state = makeText("ОЖИДАНИЕ ИГРЫ", 12);
        state.setTextColor(0xFFFFB18D);
        box.addView(state);

        Button tap = new Button(this);
        tap.setText("ТЕСТ: НАЖАТЬ ПО ЦЕНТРУ");
        tap.setAllCaps(false);
        tap.setOnClickListener(v -> {
            boolean sent = TapAccessibilityService.tapCenter();
            state.setText(sent ? "КАСАНИЕ ОТПРАВЛЕНО" : "ВКЛЮЧИ СЛУЖБУ ДОСТУПНОСТИ");
        });
        box.addView(tap);

        Button minimize = new Button(this);
        minimize.setText("СВЕРНУТЬ В Ж");
        minimize.setAllCaps(false);
        minimize.setOnClickListener(v -> {
            detachCurrent();
            showBubble();
        });
        box.addView(minimize);

        TextView foot = makeText("Автопрохождение — следующий этап разработки", 11);
        foot.setTextColor(0xFFB8C2D8);
        box.addView(foot);

        WindowManager.LayoutParams p = layoutParams(dp(250), WindowManager.LayoutParams.WRAP_CONTENT);
        p.y = dp(160);
        attach(box, p);
    }

    @Override public void onDestroy() {
        detachCurrent();
        windowManager = null;
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
