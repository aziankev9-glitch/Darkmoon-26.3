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
import android.widget.Toast;

public class MainActivity extends Activity {
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(28), dp(22), dp(20));
        root.setBackgroundColor(0xFF0B1020);

        TextView title = new TextView(this);
        title.setText("ЖУХЛЫЙ БОТ");
        title.setTextColor(0xFFFF6B32);
        title.setTextSize(28);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(8), 0, dp(18));
        root.addView(title);

        TextView info = new TextView(this);
        info.setText("1. Разреши показ поверх окон.\n2. Включи службу Жухлого Бота в специальных возможностях.\n3. Вернись сюда и запусти плавающее меню.");
        info.setTextColor(0xFFE7EAF2);
        info.setTextSize(16);
        info.setPadding(0, 0, 0, dp(20));
        root.addView(info);

        add(root, "1. Включить управление касаниями", v ->
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        add(root, "2. Разрешить поверх приложений", v -> {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            } else Toast.makeText(this, "Разрешение уже выдано", Toast.LENGTH_SHORT).show();
        });

        add(root, "3. Запустить плавающее меню", v -> {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
                return;
            }
            try {
                startService(new Intent(this, OverlayService.class));
                Toast.makeText(this, "Плавающее меню запускается", Toast.LENGTH_SHORT).show();
            } catch (RuntimeException e) {
                Toast.makeText(this, "Не удалось запустить меню: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        TextView note = new TextView(this);
        note.setText("Версия 0.1.1 alpha · Плавающее меню и тест касания по центру. Автораспознавание коробок и автопрохождение пока не реализованы.");
        note.setTextColor(0xFFADB6CA);
        note.setTextSize(13);
        note.setPadding(0, dp(18), 0, 0);
        root.addView(note);
        setContentView(root);
    }

    private void add(LinearLayout root, String text, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setOnClickListener(listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(10);
        root.addView(button, params);
    }
}
