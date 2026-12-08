package br.com.bruno.mairamaya;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import androidx.core.app.NotificationCompat;
import org.json.JSONArray;
import org.json.JSONObject;

/** Toca o alarme como um despertador: volume de alarme (funciona no silencioso), som subindo aos poucos e vibração. */
public class AlarmeService extends Service {
    static final String CANAL = "despertador";
    static final int NOTIF_ID = 4242;
    static final long DURACAO = 4 * 60 * 1000;

    private MediaPlayer mp;
    private Vibrator vib;
    private PowerManager.WakeLock wl;
    private final Handler h = new Handler(Looper.getMainLooper());
    private float vol = 0.2f;
    private JSONObject atual;
    private boolean deixarAviso = false;

    public static void parar(Context c) {
        c.stopService(new Intent(c, AlarmeService.class));
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && "PARAR".equals(intent.getAction())) { stopSelf(); return START_NOT_STICKY; }
        String json = intent == null ? null : intent.getStringExtra("json");
        if (json == null) { stopSelf(); return START_NOT_STICKY; }
        pararSom();
        try { atual = new JSONObject(json); } catch (Exception e) { stopSelf(); return START_NOT_STICKY; }
        criarCanal();
        Notification n = montar(atual);
        if (Build.VERSION.SDK_INT >= 29) startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        else startForeground(NOTIF_ID, n);
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "maira:alarme");
        wl.acquire(DURACAO + 10000);
        tocar(atual.optString("som", ""), atual.optBoolean("repetir", true));
        vibrar();
        h.postDelayed(() -> { deixarAviso = true; stopSelf(); }, DURACAO);
        return START_NOT_STICKY;
    }

    private void criarCanal() {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm.getNotificationChannel(CANAL) != null) return;
        NotificationChannel ch = new NotificationChannel(CANAL, "Despertador (mamada, fralda, remédios)", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Mostra o alarme enquanto ele toca");
        ch.setSound(null, null);
        ch.enableVibration(false);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(ch);
    }

    private PendingIntent abrir(String acao, int req) {
        Intent i = getPackageManager().getLaunchIntentForPackage(getPackageName());
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        i.putExtra("despAcao", acao);
        i.putExtra("despId", atual.optInt("id"));
        i.putExtra("despExtra", atual.optString("extra", "{}"));
        return PendingIntent.getActivity(this, 80000 + req, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private Notification montar(JSONObject a) {
        int icone = getResources().getIdentifier("ic_stat_icon", "drawable", getPackageName());
        if (icone == 0) icone = getApplicationInfo().icon;
        NotificationCompat.Builder b = new NotificationCompat.Builder(this, CANAL)
            .setSmallIcon(icone)
            .setContentTitle(a.optString("titulo", "Alarme"))
            .setContentText(a.optString("texto", ""))
            .setStyle(new NotificationCompat.BigTextStyle().bigText(a.optString("texto", "")))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColor(0xFFE0708A)
            .setOngoing(true)
            .setAutoCancel(true)
            .setContentIntent(abrir("tap", 0))
            .setFullScreenIntent(abrir("tap", 1), true);
        JSONArray botoes = a.optJSONArray("botoes");
        if (botoes != null) {
            for (int k = 0; k < botoes.length() && k < 3; k++) {
                JSONObject bt = botoes.optJSONObject(k);
                if (bt != null) b.addAction(0, bt.optString("titulo"), abrir(bt.optString("id"), 10 + k));
            }
        }
        if (botoes == null || botoes.length() < 3) {
            Intent parar = new Intent(this, AlarmeService.class).setAction("PARAR");
            b.addAction(0, "Parar", PendingIntent.getService(this, 99, parar, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        }
        return b.build();
    }

    private void tocar(String som, boolean repetir) {
        Uri u = som == null || som.isEmpty() ? Uri.parse("android.resource://" + getPackageName() + "/raw/alarme") : Uri.parse(som);
        if (!iniciarPlayer(u, repetir)) iniciarPlayer(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), repetir);
        subirVolume();
    }

    private boolean iniciarPlayer(Uri u, boolean repetir) {
        try {
            mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            mp.setDataSource(this, u);
            mp.setLooping(repetir);
            mp.prepare();
            mp.setVolume(vol, vol);
            mp.start();
            if (!repetir) mp.setOnCompletionListener(x -> { deixarAviso = true; stopSelf(); });
            return true;
        } catch (Exception e) {
            if (mp != null) { try { mp.release(); } catch (Exception ignored) {} mp = null; }
            return false;
        }
    }

    private void subirVolume() {
        h.postDelayed(new Runnable() {
            @Override public void run() {
                if (mp == null) return;
                vol = Math.min(1f, vol + 0.05f);
                try { mp.setVolume(vol, vol); } catch (Exception ignored) {}
                if (vol < 1f) h.postDelayed(this, 1000);
            }
        }, 1000);
    }

    private void vibrar() {
        vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (vib == null || !vib.hasVibrator()) return;
        long[] padrao = {0, 700, 500, 700, 1500};
        AudioAttributes aa = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build();
        if (Build.VERSION.SDK_INT >= 26) vib.vibrate(VibrationEffect.createWaveform(padrao, 0), aa);
        else vib.vibrate(padrao, 0, aa);
    }

    private void pararSom() {
        h.removeCallbacksAndMessages(null);
        if (mp != null) { try { mp.stop(); } catch (Exception ignored) {} try { mp.release(); } catch (Exception ignored) {} mp = null; }
        if (vib != null) { try { vib.cancel(); } catch (Exception ignored) {} }
        vol = 0.2f;
    }

    @Override
    public void onDestroy() {
        pararSom();
        if (wl != null && wl.isHeld()) { try { wl.release(); } catch (Exception ignored) {} }
        if (Build.VERSION.SDK_INT >= 24) stopForeground(deixarAviso ? STOP_FOREGROUND_DETACH : STOP_FOREGROUND_REMOVE);
        else stopForeground(!deixarAviso);
        super.onDestroy();
    }
}
