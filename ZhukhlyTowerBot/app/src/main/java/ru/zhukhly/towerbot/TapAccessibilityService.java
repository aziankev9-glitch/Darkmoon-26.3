package ru.zhukhly.towerbot;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.graphics.Point;
import android.view.Display;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

public class TapAccessibilityService extends AccessibilityService {
    private static volatile TapAccessibilityService instance;

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }
    @Override public void onInterrupt() { }

    @Override public void onDestroy() {
        if (instance == this) instance = null;
        super.onDestroy();
    }

    public static boolean tapCenter() {
        TapAccessibilityService service = instance;
        if (service == null) return false;
        try {
            WindowManager manager = (WindowManager) service.getSystemService(WINDOW_SERVICE);
            if (manager == null) return false;
            Display display = manager.getDefaultDisplay();
            Point size = new Point();
            display.getRealSize(size);
            if (size.x <= 0 || size.y <= 0) return false;

            Path path = new Path();
            path.moveTo(size.x / 2f, size.y / 2f);
            GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(path, 0, 80);
            return service.dispatchGesture(
                new GestureDescription.Builder().addStroke(stroke).build(),
                null,
                null
            );
        } catch (RuntimeException e) {
            return false;
        }
    }
}
