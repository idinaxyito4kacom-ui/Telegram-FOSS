package org.telegram.messenger;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

public class ProxyService extends Service {
    private static final String CHANNEL_ID = "local_proxy_channel";
    private Process proxyProcess;
    private volatile boolean isRunning = false;

    public static final String PROXY_SECRET = "7a9f3e2b1c8d4a6e5f0b9c8d7e6a5b4c";
    public static final int PROXY_PORT = 1443;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        startForeground(1001, buildNotification());
        startProxyLoop();
    }

    private void startProxyLoop() {
        isRunning = true;
        new Thread(() -> {
            String binPath = getApplicationInfo().nativeLibraryDir + "/libproxy.so";
            while (isRunning) {
                try {
                    ProcessBuilder pb = new ProcessBuilder(
                            binPath,
                            "--host", "127.0.0.1",
                            "--port", String.valueOf(PROXY_PORT),
                            "--secret", PROXY_SECRET
                    );
                    pb.redirectErrorStream(true);
                    proxyProcess = pb.start();
                    proxyProcess.waitFor();
                } catch (Exception e) {
                    FileLog.e(e);
                }
                if (isRunning) {
                    try { Thread.sleep(1500); } catch (InterruptedException ignored) {}
                }
            }
        }).start();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Встроенный прокси", NotificationManager.IMPORTANCE_LOW);
            channel.setShowBadge(false);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    private Notification buildNotification() {
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        return builder
                .setContentTitle("Прокси активен")
                .setContentText("Локальный мост на порту " + PROXY_PORT)
                .setSmallIcon(R.drawable.notification)
                .setOngoing(true)
                .build();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        isRunning = false;
        if (proxyProcess != null) proxyProcess.destroy();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
