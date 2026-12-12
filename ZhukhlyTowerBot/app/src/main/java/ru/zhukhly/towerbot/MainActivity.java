package ru.zhukhly.towerbot;

import android.app.Activity;
import android.content.*;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public class MainActivity extends Activity {
    private static final int CAPTURE_REQUEST=42;
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(22),dp(28),dp(22),dp(20));root.setBackgroundColor(0xFF0B1020);
        TextView title=new TextView(this);title.setText("ЖУХЛЫЙ БОТ");title.setTextColor(0xFFFF6B32);title.setTextSize(28);title.setGravity(Gravity.CENTER);title.setPadding(0,dp(8),0,dp(18));root.addView(title);
        TextView info=new TextView(this);info.setText("Для автоигры нужны три разрешения: управление касаниями, показ поверх окон и захват экрана. Захват используется только для поиска движущейся коробки.");info.setTextColor(0xFFE7EAF2);info.setTextSize(16);info.setPadding(0,0,0,dp(20));root.addView(info);
        add(root,"1. Включить управление касаниями",v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        add(root,"2. Разрешить поверх приложений",v->{if(!Settings.canDrawOverlays(this))startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));});
        add(root,"3. Разрешить анализ экрана и запустить",v->{
            if(!Settings.canDrawOverlays(this)){startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));return;}
            MediaProjectionManager m=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
            startActivityForResult(m.createScreenCaptureIntent(),CAPTURE_REQUEST);
        });
        add(root,"ВЫЙТИ ИЗ ПРИЛОЖЕНИЯ",v->{
            stopService(new Intent(this,ScreenCaptureService.class));
            stopService(new Intent(this,OverlayService.class));
            finishAndRemoveTask();
        });
        TextView note=new TextView(this);note.setText("Версия 0.2 beta · Автоигра отслеживает цветные элементы в зоне движения и нажимает при пересечении центра. Точность зависит от графики и скорости игры; гарантии 50/50 пока нет.");note.setTextColor(0xFFADB6CA);note.setTextSize(13);note.setPadding(0,dp(18),0,0);root.addView(note);
        setContentView(root);
    }
    private void add(LinearLayout root,String text,View.OnClickListener l){Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setOnClickListener(l);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);root.addView(b,p);}
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==CAPTURE_REQUEST && result==RESULT_OK && data!=null){
            Intent capture=new Intent(this,ScreenCaptureService.class);capture.putExtra(ScreenCaptureService.EXTRA_RESULT,result);capture.putExtra(ScreenCaptureService.EXTRA_DATA,data);
            if(android.os.Build.VERSION.SDK_INT>=26)startForegroundService(capture);else startService(capture);
            startService(new Intent(this,OverlayService.class));
            Toast.makeText(this,"Захват экрана подключён. Открой игру и нажми АВТОИГРА.",Toast.LENGTH_LONG).show();
        }else if(request==CAPTURE_REQUEST){Toast.makeText(this,"Без разрешения анализа экрана автоигра не запустится",Toast.LENGTH_LONG).show();}
    }
}
