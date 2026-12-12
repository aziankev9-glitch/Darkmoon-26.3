package ru.zhukhly.towerbot;

import android.app.Service;
import android.content.*;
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
    private boolean auto=false;
    private TextView state;
    private BroadcastReceiver statusReceiver;
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}

    @Override public void onCreate(){
        super.onCreate();
        windowManager=(WindowManager)getSystemService(WINDOW_SERVICE);
        statusReceiver=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){
            if(state!=null) state.setText(i.getStringExtra("status"));
        }};
        registerReceiver(statusReceiver,new IntentFilter("ru.zhukhly.towerbot.STATUS"));
    }
    @Override public int onStartCommand(Intent i,int f,int id){if(currentView==null)showBubble();return START_NOT_STICKY;}
    private WindowManager.LayoutParams lp(int w,int h){
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(w,h,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.TOP|Gravity.END;p.x=dp(12);p.y=dp(180);return p;
    }
    private TextView txt(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(size);t.setGravity(Gravity.CENTER);return t;}
    private void attach(View v,WindowManager.LayoutParams p){
        try{windowManager.addView(v,p);currentView=v;}catch(RuntimeException e){currentView=null;stopSelf();}
    }
    private void detach(){View v=currentView;currentView=null;if(v!=null)try{if(v.isAttachedToWindow())windowManager.removeViewImmediate(v);}catch(RuntimeException ignored){}}
    private void showBubble(){TextView b=txt("Ж",22);b.setBackgroundColor(0xEEFF642E);b.setPadding(dp(16),dp(10),dp(16),dp(10));b.setOnClickListener(v->showPanel());attach(b,lp(dp(58),dp(58)));}
    private void showPanel(){
        detach();LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(12),dp(10),dp(12),dp(10));box.setBackgroundColor(0xF0182034);
        box.addView(txt("ЖУХЛЫЙ БОТ · 0.2",17));
        state=txt("ГОТОВ К АВТОИГРЕ",12);state.setTextColor(0xFFFFB18D);box.addView(state);
        Button play=new Button(this);play.setText("АВТОИГРА: ВЫКЛ");play.setAllCaps(false);
        play.setOnClickListener(v->{auto=!auto;play.setText(auto?"ОСТАНОВИТЬ АВТОИГРУ":"АВТОИГРА: ВЫКЛ");
            Intent i=new Intent(ScreenCaptureService.ACTION_AUTO);i.putExtra(ScreenCaptureService.EXTRA_ENABLED,auto);sendBroadcast(i);
            if(state!=null)state.setText(auto?"ПОИСК ДВИЖУЩЕЙСЯ КОРОБКИ…":"АВТОИГРА ОСТАНОВЛЕНА");});
        box.addView(play);
        Button test=new Button(this);test.setText("ТЕСТ: НАЖАТЬ ПО ЦЕНТРУ");test.setAllCaps(false);
        test.setOnClickListener(v->{boolean ok=TapAccessibilityService.tapCenter();if(state!=null)state.setText(ok?"ТЕСТОВОЕ КАСАНИЕ ОТПРАВЛЕНО":"ВКЛЮЧИ СЛУЖБУ ДОСТУПНОСТИ");});box.addView(test);
        Button min=new Button(this);min.setText("СВЕРНУТЬ В Ж");min.setAllCaps(false);min.setOnClickListener(v->{detach();showBubble();});box.addView(min);
        Button exit=new Button(this);exit.setText("ВЫЙТИ ИЗ БОТА");exit.setAllCaps(false);
        exit.setOnClickListener(v->{
            Intent stop=new Intent(ScreenCaptureService.ACTION_AUTO);stop.putExtra(ScreenCaptureService.EXTRA_ENABLED,false);sendBroadcast(stop);
            stopService(new Intent(this,ScreenCaptureService.class));
            stopSelf();
        });box.addView(exit);
        TextView foot=txt("Автоигра · beta",10);foot.setTextColor(0xFFB8C2D8);box.addView(foot);
        WindowManager.LayoutParams p=lp(dp(260),WindowManager.LayoutParams.WRAP_CONTENT);p.y=dp(160);attach(box,p);
    }
    @Override public void onDestroy(){if(statusReceiver!=null)unregisterReceiver(statusReceiver);detach();super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}
