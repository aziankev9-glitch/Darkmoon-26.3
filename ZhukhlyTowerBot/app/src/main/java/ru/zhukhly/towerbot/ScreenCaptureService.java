package ru.zhukhly.towerbot;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.*;
import android.view.WindowManager;
import java.nio.ByteBuffer;

public class ScreenCaptureService extends Service {
    public static final String ACTION_AUTO = "ru.zhukhly.towerbot.AUTO";
    public static final String EXTRA_ENABLED = "enabled";
    public static final String EXTRA_RESULT = "result";
    public static final String EXTRA_DATA = "data";
    private MediaProjection projection;
    private VirtualDisplay virtualDisplay;
    private ImageReader reader;
    private HandlerThread thread;
    private Handler handler;
    private boolean auto = false;
    private long lastTap = 0;
    private float previousX = Float.NaN;
    private int screenW, screenH;
    private BroadcastReceiver receiver;

    @Override public void onCreate() {
        super.onCreate();
        thread = new HandlerThread("tower-cv");
        thread.start();
        handler = new Handler(thread.getLooper());
        receiver = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                auto = i.getBooleanExtra(EXTRA_ENABLED, false);
                previousX = Float.NaN;
                sendStatus(auto ? "ПОИСК КОРОБКИ…" : "АВТОИГРА ОСТАНОВЛЕНА");
            }
        };
        registerReceiver(receiver, new IntentFilter(ACTION_AUTO));
    }

    @Override public int onStartCommand(Intent intent, int flags, int id) {
        if (intent == null || !intent.hasExtra(EXTRA_RESULT) || !intent.hasExtra(EXTRA_DATA)) {
            stopSelf(); return START_NOT_STICKY;
        }
        createNotification();
        try {
            MediaProjectionManager m = (MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
            Intent data = intent.getParcelableExtra(EXTRA_DATA);
            projection = m.getMediaProjection(intent.getIntExtra(EXTRA_RESULT, Activity.RESULT_CANCELED), data);
            if (projection == null) { sendStatus("НЕ УДАЛОСЬ ПОЛУЧИТЬ ЭКРАН"); stopSelf(); return START_NOT_STICKY; }
            projection.registerCallback(new MediaProjection.Callback() {
                @Override public void onStop() { stopSelf(); }
            }, handler);
            WindowManager wm=(WindowManager)getSystemService(WINDOW_SERVICE);
            android.util.DisplayMetrics dm=new android.util.DisplayMetrics();
            wm.getDefaultDisplay().getRealMetrics(dm);
            screenW=dm.widthPixels; screenH=dm.heightPixels;
            reader=ImageReader.newInstance(screenW,screenH,PixelFormat.RGBA_8888,2);
            reader.setOnImageAvailableListener(r -> analyzeFrame(),handler);
            virtualDisplay=projection.createVirtualDisplay("ZhukhlyTowerBot",screenW,screenH,dm.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,handler);
            sendStatus("ЭКРАН ПОДКЛЮЧЁН · ГОТОВ");
        } catch(Exception e) { sendStatus("ОШИБКА ЗАХВАТА ЭКРАНА"); stopSelf(); }
        return START_NOT_STICKY;
    }

    private void analyzeFrame() {
        Image image=null;
        try {
            image=reader.acquireLatestImage();
            if(image==null || !auto) return;
            Image.Plane plane=image.getPlanes()[0];
            ByteBuffer buf=plane.getBuffer();
            int row=plane.getRowStride(), pix=plane.getPixelStride();
            int w=image.getWidth(), h=image.getHeight();
            int[] hist=new int[w];
            int y0=(int)(h*0.34f), y1=(int)(h*0.535f);
            int step=3;
            for(int y=y0;y<y1;y+=step) {
                int base=y*row;
                for(int x=(int)(w*0.04f);x<(int)(w*0.96f);x+=step) {
                    int p=base+x*pix;
                    int rr=buf.get(p)&255, gg=buf.get(p+1)&255, bb=buf.get(p+2)&255;
                    int max=Math.max(rr,Math.max(gg,bb)), min=Math.min(rr,Math.min(gg,bb));
                    if(max>75 && max-min>55) hist[x]+=1;
                }
            }
            int bestStart=-1,bestEnd=-1,bestScore=0;
            int x=0;
            while(x<w) {
                while(x<w && hist[x]<3) x++;
                int start=x,score=0;
                while(x<w && hist[x]>=3) { score+=hist[x]; x++; }
                int end=x;
                if(end-start>w*0.04f && end-start<w*0.48f && score>bestScore) {
                    bestScore=score;bestStart=start;bestEnd=end;
                }
            }
            if(bestStart<0 || bestScore<35) { previousX=Float.NaN; return; }
            float cx=(bestStart+bestEnd)/2f;
            float target=w*0.50f;
            long now=SystemClock.elapsedRealtime();
            if(!Float.isNaN(previousX)) {
                boolean crossed=(previousX<target && cx>=target) || (previousX>target && cx<=target);
                float distance=Math.abs(cx-target);
                if((crossed || distance<w*0.035f) && now-lastTap>850) {
                    if(TapAccessibilityService.tapCenter()) {
                        lastTap=now;
                        sendStatus("УСТАНОВКА · СЛЕЖЕНИЕ ПРОДОЛЖАЕТСЯ");
                    }
                }
            }
            previousX=cx;
        } catch(Exception ignored) {
            sendStatus("ОШИБКА АНАЛИЗА КАДРА");
        } finally { if(image!=null) image.close(); }
    }

    private void sendStatus(String s) {
        Intent i=new Intent("ru.zhukhly.towerbot.STATUS");
        i.putExtra("status",s);
        sendBroadcast(i);
    }

    private void createNotification() {
        String channel="towerbot_capture";
        if(Build.VERSION.SDK_INT>=26) {
            NotificationChannel c=new NotificationChannel(channel,"Жухлый Бот — анализ экрана",NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
        Notification n=new Notification.Builder(this,channel)
            .setContentTitle("Жухлый Бот")
            .setContentText("Захват экрана для режима Автоигра")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true).build();
        startForeground(21,n);
    }

    @Override public void onDestroy() {
        auto=false;
        if(receiver!=null) unregisterReceiver(receiver);
        if(virtualDisplay!=null) virtualDisplay.release();
        if(reader!=null) reader.close();
        if(projection!=null) projection.stop();
        if(thread!=null) thread.quitSafely();
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent i){return null;}
}
