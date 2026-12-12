package ru.zhukhly.towerbot;

import android.app.*;
import android.content.*;
import android.graphics.PixelFormat;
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
    private volatile boolean auto = false;
    private long lastTap = 0, lastFrameTime = 0, lastStatusTime = 0;
    private float previousX = Float.NaN;
    private int[] previousSamples;
    private int sampleW, sampleH, screenW, screenH;
    private static final int SAMPLE = 3;
    private BroadcastReceiver receiver;

    @Override public void onCreate() {
        super.onCreate();
        thread = new HandlerThread("tower-motion-tracker");
        thread.start();
        handler = new Handler(thread.getLooper());
        receiver = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                auto = i.getBooleanExtra(EXTRA_ENABLED, false);
                previousX = Float.NaN;
                previousSamples = null;
                lastFrameTime = 0;
                sendStatus(auto ? "АНАЛИЗ ДВИЖЕНИЯ ЗАПУЩЕН" : "АВТОИГРА ОСТАНОВЛЕНА");
            }
        };
        registerReceiver(receiver, new IntentFilter(ACTION_AUTO));
    }

    @Override public int onStartCommand(Intent intent, int flags, int id) {
        if (projection != null) return START_NOT_STICKY;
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
            WindowManager wm = (WindowManager)getSystemService(WINDOW_SERVICE);
            android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
            wm.getDefaultDisplay().getRealMetrics(dm);
            screenW = dm.widthPixels; screenH = dm.heightPixels;
            reader = ImageReader.newInstance(screenW, screenH, PixelFormat.RGBA_8888, 3);
            reader.setOnImageAvailableListener(r -> analyzeFrame(), handler);
            virtualDisplay = projection.createVirtualDisplay("ZhukhlyTowerBot", screenW, screenH, dm.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader.getSurface(), null, handler);
            sendStatus("ЭКРАН ПОДКЛЮЧЁН · НАЖМИ АВТОИГРУ");
        } catch (Exception e) {
            sendStatus("ОШИБКА ЗАХВАТА ЭКРАНА");
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    /*
     * The game recording shows a single vivid pizza box moving across the playfield
     * while the tower remains still. Track motion between consecutive frames and
     * reject the static tower/background instead of searching a fixed horizontal band.
     */
    private void analyzeFrame() {
        Image image = null;
        try {
            image = reader.acquireLatestImage();
            if (image == null || !auto) return;

            Image.Plane plane = image.getPlanes()[0];
            ByteBuffer buf = plane.getBuffer();
            int rowStride = plane.getRowStride(), pixelStride = plane.getPixelStride();
            int w = image.getWidth(), h = image.getHeight();

            int x0 = Math.max(0, (int)(w * 0.025f));
            int x1 = Math.min(w, (int)(w * 0.975f));
            int y0 = Math.max(0, (int)(h * 0.32f));
            int y1 = Math.min(h, (int)(h * 0.88f));
            int sw = (x1 - x0 + SAMPLE - 1) / SAMPLE;
            int sh = (y1 - y0 + SAMPLE - 1) / SAMPLE;
            int[] current = new int[sw * sh];

            int idx = 0;
            for (int gy = 0; gy < sh; gy++) {
                int y = y0 + gy * SAMPLE;
                for (int gx = 0; gx < sw; gx++) {
                    int x = x0 + gx * SAMPLE;
                    int p = y * rowStride + x * pixelStride;
                    int rr = buf.get(p) & 255;
                    int gg = buf.get(p + 1) & 255;
                    int bb = buf.get(p + 2) & 255;
                    current[idx++] = (rr << 16) | (gg << 8) | bb;
                }
            }

            long now = SystemClock.elapsedRealtime();
            if (previousSamples == null || previousSamples.length != current.length) {
                previousSamples = current;
                sampleW = sw; sampleH = sh; lastFrameTime = now;
                return;
            }

            int[] columnMotion = new int[sw];
            for (int gy = 0; gy < sh; gy++) {
                for (int gx = 0; gx < sw; gx++) {
                    int k = gy * sw + gx;
                    int c = current[k], old = previousSamples[k];
                    int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
                    int oldR = (old >> 16) & 255, oldG = (old >> 8) & 255, oldB = old & 255;
                    int hi = Math.max(r, Math.max(g, b));
                    int lo = Math.min(r, Math.min(g, b));
                    int diff = Math.abs(r - oldR) + Math.abs(g - oldG) + Math.abs(b - oldB);
                    // Saturated pizza-box artwork changes position; monochrome snow does not qualify.
                    if (hi > 78 && hi - lo > 48 && diff > 72) columnMotion[gx]++;
                }
            }
            previousSamples = current;

            // Smooth adjacent columns to bridge small gaps caused by box artwork and snow.
            int[] smooth = new int[sw];
            for (int x = 1; x < sw - 1; x++)
                smooth[x] = columnMotion[x - 1] + columnMotion[x] + columnMotion[x + 1];

            int bestStart = -1, bestEnd = -1, bestScore = 0;
            int x = 1;
            while (x < sw - 1) {
                while (x < sw - 1 && smooth[x] < 3) x++;
                int start = x, score = 0;
                while (x < sw - 1 && smooth[x] >= 3) { score += smooth[x]; x++; }
                int end = x;
                int width = end - start;
                // The moving box in the supplied recording is a compact isolated object.
                if (width >= 7 && width <= Math.max(52, sw / 3) && score > bestScore) {
                    bestScore = score; bestStart = start; bestEnd = end;
                }
            }

            if (bestStart < 0 || bestScore < 18) {
                previousX = Float.NaN;
                if (now - lastStatusTime > 1800) {
                    sendStatus("ИЩУ ДВИЖУЩУЮСЯ КОРОБКУ · ДВИЖЕНИЕ НЕ ОБНАРУЖЕНО");
                    lastStatusTime = now;
                }
                lastFrameTime = now;
                return;
            }

            float weighted = 0f, total = 0f;
            for (int gx = bestStart; gx < bestEnd; gx++) {
                weighted += gx * (float)smooth[gx];
                total += smooth[gx];
            }
            float centerX = x0 + (total > 0 ? weighted / total : (bestStart + bestEnd) / 2f) * SAMPLE;
            float targetX = screenW * 0.5f;
            float dt = Math.max(0.008f, (now - Math.max(lastFrameTime, now - 100)) / 1000f);
            float velocity = Float.isNaN(previousX) ? 0f : (centerX - previousX) / dt;
            float distance = centerX - targetX;
            boolean crossed = !Float.isNaN(previousX) &&
                ((previousX < targetX && centerX >= targetX) || (previousX > targetX && centerX <= targetX));
            float timeToCenter = Math.abs(velocity) > 20f ? -distance / velocity : 999f;
            boolean predicted = timeToCenter >= 0f && timeToCenter <= 0.065f;
            boolean nearCenter = Math.abs(distance) <= Math.max(7f, screenW * 0.012f);

            if (now - lastTap > 620 && (crossed || predicted || nearCenter)) {
                if (TapAccessibilityService.tapCenter()) {
                    lastTap = now;
                    previousX = Float.NaN;
                    sendStatus("КОРОБКА УСТАНАВЛИВАЕТСЯ · СЛЕЖУ ЗА СЛЕДУЮЩЕЙ");
                    lastStatusTime = now;
                } else {
                    sendStatus("НЕТ ДОСТУПА К КАСАНИЯМ · ВКЛЮЧИ СЛУЖБУ");
                }
            } else {
                if (now - lastStatusTime > 1600) {
                    sendStatus("КОРОБКА ОБНАРУЖЕНА · ОТСЛЕЖИВАЮ ДВИЖЕНИЕ");
                    lastStatusTime = now;
                }
                previousX = centerX;
            }
            lastFrameTime = now;
        } catch (Exception e) {
            sendStatus("СБОЙ АНАЛИЗА КАДРА");
        } finally {
            if (image != null) image.close();
        }
    }

    private void sendStatus(String s) {
        Intent i = new Intent("ru.zhukhly.towerbot.STATUS");
        i.setPackage(getPackageName());
        i.putExtra("status", s);
        sendBroadcast(i);
    }

    private void createNotification() {
        String channel = "towerbot_capture";
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(channel, "Жухлый Бот — анализ экрана", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
        Notification n = new Notification.Builder(this, channel)
            .setContentTitle("Жухлый Бот")
            .setContentText("Анализ движения коробки для режима Автоигра")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true).build();
        startForeground(21, n);
    }

    @Override public void onDestroy() {
        auto = false;
        if (receiver != null) unregisterReceiver(receiver);
        if (virtualDisplay != null) virtualDisplay.release();
        if (reader != null) reader.close();
        if (projection != null) projection.stop();
        if (thread != null) thread.quitSafely();
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent i) { return null; }
}
