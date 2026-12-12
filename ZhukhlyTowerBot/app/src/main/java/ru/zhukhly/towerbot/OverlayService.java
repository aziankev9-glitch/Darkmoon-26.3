package ru.zhukhly.towerbot;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;

public class OverlayService extends Service {
    private WindowManager wm; private View panel; private WindowManager.LayoutParams params; private boolean expanded=false;
    private int dp(float x){return (int)(x*getResources().getDisplayMetrics().density+0.5f);}
    @Override public void onCreate(){ super.onCreate(); wm=(WindowManager)getSystemService(WINDOW_SERVICE); showBubble(); }
    private WindowManager.LayoutParams lp(int w,int h){return new WindowManager.LayoutParams(w,h,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);}
    private TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(size);t.setGravity(Gravity.CENTER);return t;}
    private void showBubble(){
        TextView bubble=text("Ж",22); bubble.setBackgroundColor(0xEEFF642E); bubble.setPadding(dp(16),dp(10),dp(16),dp(10));
        params=lp(dp(58),dp(58)); params.gravity=Gravity.TOP|Gravity.END; params.x=dp(12); params.y=dp(180);
        bubble.setOnClickListener(v->{if(expanded) closePanel(); else openPanel();}); wm.addView(bubble,params);
        bubble.setOnTouchListener(new View.OnTouchListener(){float sx,sy;int ox,oy; public boolean onTouch(View v,android.view.MotionEvent e){if(e.getAction()==0){sx=e.getRawX();sy=e.getRawY();ox=params.x;oy=params.y;return false;} if(e.getAction()==2){params.x=ox-(int)(e.getRawX()-sx);params.y=oy+(int)(e.getRawY()-sy);wm.updateViewLayout(bubble,params);return true;}return false;}});
        panel=bubble;
    }
    private void openPanel(){
        if(expanded)return; expanded=true; if(panel!=null)wm.removeView(panel);
        LinearLayout box=new LinearLayout(this); box.setOrientation(1); box.setPadding(dp(12),dp(10),dp(12),dp(10)); box.setBackgroundColor(0xF0182034);
        TextView head=text("ЖУХЛЫЙ БОТ  •  0.1",17); box.addView(head);
        TextView state=text("ОЖИДАНИЕ ИГРЫ",12); state.setTextColor(0xFFFFB18D); box.addView(state);
        Button tap=new Button(this);tap.setText("ТЕСТ: НАЖАТЬ ПО ЦЕНТРУ");tap.setAllCaps(false);tap.setOnClickListener(v->{boolean ok=TapAccessibilityService.tapCenter();state.setText(ok?"ТЕСТОВОЕ КАСАНИЕ ОТПРАВЛЕНО":"ВКЛЮЧИ СЛУЖБУ ДОСТУПНОСТИ");});box.addView(tap);
        Button close=new Button(this);close.setText("СВЕРНУТЬ В Ж");close.setAllCaps(false);close.setOnClickListener(v->{closePanel();});box.addView(close);
        TextView foot=text("Автопрохождение — следующий этап разработки",11);foot.setTextColor(0xFFB8C2D8);box.addView(foot);
        params=lp(dp(250),-2);params.gravity=Gravity.TOP|Gravity.END;params.x=dp(10);params.y=dp(160);wm.addView(box,params);panel=box;
    }
    private void closePanel(){if(!expanded)return;expanded=false;if(panel!=null)wm.removeView(panel);showBubble();}
    @Override public int onStartCommand(Intent i,int f,int id){return START_STICKY;}
    @Override public void onDestroy(){if(panel!=null)wm.removeView(panel);super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}
