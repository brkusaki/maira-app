package br.com.bruno.mairamaya;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.net.wifi.WifiManager;
import android.os.IBinder;
import android.os.PowerManager;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;

/**
 * Serviço em primeiro plano: mantém a câmera, o microfone, o Wi-Fi e o processador
 * funcionando mesmo com a tela apagada ou o app em segundo plano.
 */
public class BabaService extends Service {

    static final String CH_RUN = "baba_running";
    static final String CH_ALERT = "baba_alerts";
    static final int ID_RUN = 7301; // longe dos ids dos alarmes do app
    static volatile boolean running = false;

    private PowerManager.WakeLock wakeLock;
    private WifiManager.WifiLock wifiLock;

    static void ensureChannels(Context ctx) {
        if (android.os.Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (nm == null) return;
        if (nm.getNotificationChannel(CH_RUN) == null) {
            NotificationChannel c = new NotificationChannel(CH_RUN, "Babá ativa", NotificationManager.IMPORTANCE_LOW);
            c.setDescription("Aviso fixo enquanto a câmera ou o monitor estão ligados");
            c.setShowBadge(false);
            nm.createNotificationChannel(c);
        }
        if (nm.getNotificationChannel(CH_ALERT) == null) {
            NotificationChannel a = new NotificationChannel(CH_ALERT, "Alertas", NotificationManager.IMPORTANCE_HIGH);
            a.setDescription("Choro, movimento no berço e queda de conexão");
            a.enableVibration(true);
            a.setVibrationPattern(new long[] { 0, 400, 150, 400, 150, 400 });
            nm.createNotificationChannel(a);
        }
    }

    static PendingIntent openAppIntent(Context ctx) {
        Intent i = new Intent(ctx, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(ctx, 0, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String mode = intent != null && intent.getStringExtra("mode") != null ? intent.getStringExtra("mode") : "monitor";
        String text = intent != null && intent.getStringExtra("text") != null ? intent.getStringExtra("text") : "";
        boolean camera = "camera".equals(mode);
        ensureChannels(this);

        Notification n = new NotificationCompat.Builder(this, CH_RUN)
            .setSmallIcon(R.drawable.ic_stat_baba)
            .setContentTitle(camera ? "Câmera da babá ligada" : "Babá eletrônica ligada")
            .setContentText(text.isEmpty() ? (camera ? "Transmitindo o quarto" : "Ouvindo e alertando") : text)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openAppIntent(this))
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build();

        int type = camera
            ? (ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA | ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            : ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK;
        try {
            ServiceCompat.startForeground(this, ID_RUN, n, type);
        } catch (Exception e) {
            try {
                ServiceCompat.startForeground(this, ID_RUN, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            } catch (Exception e2) {
                stopSelf();
                return START_NOT_STICKY;
            }
        }
        acquireLocks();
        running = true;
        BabaWebView.keepAlive = camera;
        return START_NOT_STICKY;
    }

    @SuppressWarnings("deprecation")
    private void acquireLocks() {
        if (wakeLock == null) {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (pm != null) {
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "babamaya:run");
                wakeLock.setReferenceCounted(false);
                wakeLock.acquire();
            }
        }
        if (wifiLock == null) {
            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm != null) {
                wifiLock = wm.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "babamaya:wifi");
                wifiLock.setReferenceCounted(false);
                wifiLock.acquire();
            }
        }
    }

    @Override
    public void onDestroy() {
        running = false;
        BabaWebView.keepAlive = false;
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        if (wifiLock != null && wifiLock.isHeld()) wifiLock.release();
        wakeLock = null;
        wifiLock = null;
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
