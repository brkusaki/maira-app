package br.com.bruno.mairamaya;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.WindowManager;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

/** Ponte entre o app web e o Android: tela, serviço em primeiro plano, alertas e vibração. */
@CapacitorPlugin(
    name = "BabaNative",
    permissions = { @Permission(alias = "notifications", strings = { Manifest.permission.POST_NOTIFICATIONS }) }
)
public class BabaNativePlugin extends Plugin {

    private int alertId = 7400;

    @PluginMethod
    public void keepScreenOn(PluginCall call) {
        final boolean on = Boolean.TRUE.equals(call.getBoolean("on", true));
        final Activity a = getActivity();
        a.runOnUiThread(() -> {
            if (on) a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            else a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        });
        call.resolve();
    }

    /** value entre 0 e 1; negativo volta pro brilho normal do sistema. */
    @PluginMethod
    public void setBrightness(PluginCall call) {
        Double v = call.getDouble("value", -1.0);
        final float value = (v == null || v < 0) ? WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE : (float) Math.min(1.0, v);
        final Activity a = getActivity();
        a.runOnUiThread(() -> {
            WindowManager.LayoutParams lp = a.getWindow().getAttributes();
            lp.screenBrightness = value;
            a.getWindow().setAttributes(lp);
        });
        call.resolve();
    }

    @PluginMethod
    public void startService(PluginCall call) {
        Context ctx = getContext();
        Intent i = new Intent(ctx, BabaService.class);
        i.putExtra("mode", call.getString("mode", "monitor"));
        i.putExtra("text", call.getString("text", ""));
        try {
            ContextCompat.startForegroundService(ctx, i);
            call.resolve();
        } catch (Exception e) {
            call.reject("Não consegui iniciar o serviço: " + e.getMessage());
        }
    }

    @PluginMethod
    public void stopService(PluginCall call) {
        getContext().stopService(new Intent(getContext(), BabaService.class));
        call.resolve();
    }

    @PluginMethod
    public void requestNotifications(PluginCall call) {
        if (Build.VERSION.SDK_INT < 33 || getPermissionState("notifications") == PermissionState.GRANTED) {
            resolveGranted(call, true);
            return;
        }
        requestPermissionForAlias("notifications", call, "notificationsCallback");
    }

    @PermissionCallback
    private void notificationsCallback(PluginCall call) {
        resolveGranted(call, getPermissionState("notifications") == PermissionState.GRANTED);
    }

    private void resolveGranted(PluginCall call, boolean granted) {
        JSObject r = new JSObject();
        r.put("granted", granted);
        call.resolve(r);
    }

    @PluginMethod
    public void alert(PluginCall call) {
        Context ctx = getContext();
        BabaService.ensureChannels(ctx);
        NotificationCompat.Builder b = new NotificationCompat.Builder(ctx, BabaService.CH_ALERT)
            .setSmallIcon(R.drawable.ic_stat_baba)
            .setContentTitle(call.getString("title", "Babá da Maya"))
            .setContentText(call.getString("body", ""))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(BabaService.openAppIntent(ctx));
        boolean allowed = Build.VERSION.SDK_INT < 33
            || ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        try {
            if (allowed) NotificationManagerCompat.from(ctx).notify(alertId++, b.build());
        } catch (SecurityException e) {
            // sem permissão de notificação: o app ainda apita e vibra
        }
        call.resolve();
    }

    @PluginMethod
    @SuppressWarnings("deprecation")
    public void vibrate(PluginCall call) {
        Vibrator v = (Vibrator) getContext().getSystemService(Context.VIBRATOR_SERVICE);
        if (v != null && v.hasVibrator() && Build.VERSION.SDK_INT >= 26) {
            long ms = call.getInt("ms", 0);
            if (ms > 0) v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
            else v.vibrate(VibrationEffect.createWaveform(new long[] { 0, 400, 150, 400, 150, 400 }, -1));
        }
        call.resolve();
    }

    @Override
    protected void handleOnDestroy() {
        getContext().stopService(new Intent(getContext(), BabaService.class));
    }
}
