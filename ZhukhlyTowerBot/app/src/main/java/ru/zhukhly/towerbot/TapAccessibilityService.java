package ru.zhukhly.towerbot;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.view.Display;
import android.view.accessibility.AccessibilityEvent;

public class TapAccessibilityService extends AccessibilityService {
    private static TapAccessibilityService instance;
    @Override protected void onServiceConnected() { super.onServiceConnected(); instance=this; }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }
    @Override public void onInterrupt() { }
    @Override public void onDestroy() { if(instance==this) instance=null; super.onDestroy(); }
    public static boolean tapCenter() {
        if(instance==null) return false;
        Display d=instance.getDisplay(); if(d==null) return false;
        android.graphics.Point size=new android.graphics.Point(); d.getRealSize(size);
        Path path=new Path(); path.moveTo(size.x/2f,size.y/2f);
        GestureDescription.StrokeDescription stroke=new GestureDescription.StrokeDescription(path,0,65);
        return instance.dispatchGesture(new GestureDescription.Builder().addStroke(stroke).build(),null,null);
    }
}
