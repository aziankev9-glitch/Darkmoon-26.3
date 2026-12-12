package ru.zhukhly.towerbot;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this); root.setOrientation(1); root.setPadding(dp(22), dp(28), dp(22), dp(20)); root.setBackgroundColor(0xFF0B1020);
        TextView title = new TextView(this); title.setText("ЖУХЛЫЙ БОТ"); title.setTextColor(0xFFFF6B32); title.setTextSize(28); title.setGravity(Gravity.CENTER); title.setPadding(0,dp(8),0,dp(18)); root.addView(title);
        TextView info = new TextView(this); info.setText("Плавающее меню для игры «Башня». Сначала включи службу управления касаниями, затем разреши показ поверх окон."); info.setTextColor(0xFFE7EAF2); info.setTextSize(16); info.setPadding(0,0,0,dp(20)); root.addView(info);
        add(root, "1. Включить управление касаниями", v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        add(root, "2. Разрешить поверх приложений", v -> { if (!Settings.canDrawOverlays(this)) startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:"+getPackageName()))); });
        add(root, "3. Запустить плавающее меню", v -> { if (Settings.canDrawOverlays(this)) startService(new Intent(this, OverlayService.class)); else startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:"+getPackageName()))); });
        TextView note = new TextView(this); note.setText("Версия 0.1 alpha · Доступно плавающее меню и тест касания по центру. Автораспознавание и автопрохождение ещё не реализованы."); note.setTextColor(0xFFADB6CA); note.setTextSize(13); note.setPadding(0,dp(18),0,0); root.addView(note);
        setContentView(root);
    }
    private void add(LinearLayout root, String text, View.OnClickListener l) { Button b=new Button(this); b.setText(text); b.setAllCaps(false); b.setOnClickListener(l); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=dp(10); root.addView(b,p); }
}
