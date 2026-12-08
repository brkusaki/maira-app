package br.com.bruno.mairamaya;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** Recebe a hora do alarme (e o celular ligando) e começa a tocar. */
public class AlarmeReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        String acao = i.getAction() == null ? "" : i.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(acao) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(acao)) {
            Agendador.agendarTodos(c);
            return;
        }
        String json = i.getStringExtra("json");
        if (json == null) return;
        Intent s = new Intent(c, AlarmeService.class);
        s.putExtra("json", json);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(s); else c.startService(s);
    }
}
