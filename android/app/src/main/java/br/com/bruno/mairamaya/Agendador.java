package br.com.bruno.mairamaya;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;

/** Agenda os alarmes no AlarmManager (o mesmo sistema do app de relógio). */
public class Agendador {
    static final String PREFS = "despertador";
    static final int BASE = 70000;

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    static void salvar(Context c, String json) { prefs(c).edit().putString("lista", json).apply(); }

    static JSONArray lista(Context c) {
        try { return new JSONArray(prefs(c).getString("lista", "[]")); } catch (Exception e) { return new JSONArray(); }
    }

    static PendingIntent pi(Context c, int id, String json, int flags) {
        Intent i = new Intent(c, AlarmeReceiver.class);
        i.setAction("br.com.bruno.mairamaya.ALARME." + id);
        if (json != null) i.putExtra("json", json);
        return PendingIntent.getBroadcast(c, BASE + id, i, flags | PendingIntent.FLAG_IMMUTABLE);
    }

    static void cancelarTodos(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        JSONArray l = lista(c);
        for (int k = 0; k < l.length(); k++) {
            try {
                PendingIntent p = pi(c, l.getJSONObject(k).getInt("id"), null, PendingIntent.FLAG_NO_CREATE);
                if (p != null) { am.cancel(p); p.cancel(); }
            } catch (Exception ignored) {}
        }
    }

    static void agendarTodos(Context c) {
        JSONArray l = lista(c);
        long agora = System.currentTimeMillis();
        for (int k = 0; k < l.length(); k++) {
            try { JSONObject a = l.getJSONObject(k); if (a.getLong("at") > agora) agendarUm(c, a); } catch (Exception ignored) {}
        }
    }

    static void agendarUm(Context c, JSONObject a) throws Exception {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        long at = a.getLong("at");
        PendingIntent p = pi(c, a.getInt("id"), a.toString(), PendingIntent.FLAG_UPDATE_CURRENT);
        Intent abrir = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        PendingIntent mostrar = PendingIntent.getActivity(c, 1, abrir, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        try {
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(at, mostrar), p);
        } catch (SecurityException e) {
            if (android.os.Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
            else am.set(AlarmManager.RTC_WAKEUP, at, p);
        }
    }
}
