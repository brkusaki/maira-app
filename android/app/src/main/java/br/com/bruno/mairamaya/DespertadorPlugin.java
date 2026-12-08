package br.com.bruno.mairamaya;

import android.content.Intent;
import android.database.Cursor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import org.json.JSONObject;

@CapacitorPlugin(name = "Despertador")
public class DespertadorPlugin extends Plugin {
    private MediaPlayer previa;

    @Override
    public void load() {
        if (getActivity() != null) verIntent(getActivity().getIntent());
    }

    @Override
    protected void handleOnNewIntent(Intent intent) {
        super.handleOnNewIntent(intent);
        verIntent(intent);
    }

    @Override
    protected void handleOnResume() {
        super.handleOnResume();
        AlarmeService.parar(getContext());
    }

    private void verIntent(Intent i) {
        if (i == null || !i.hasExtra("despAcao")) return;
        JSObject d = new JSObject();
        d.put("acao", i.getStringExtra("despAcao"));
        d.put("id", i.getIntExtra("despId", 0));
        d.put("extra", i.getStringExtra("despExtra"));
        i.removeExtra("despAcao");
        AlarmeService.parar(getContext());
        notifyListeners("acao", d, true);
    }

    @PluginMethod
    public void agendar(PluginCall call) {
        try {
            JSArray lista = call.getArray("alarmes", new JSArray());
            Agendador.cancelarTodos(getContext());
            Agendador.salvar(getContext(), lista.toString());
            Agendador.agendarTodos(getContext());
            JSObject r = new JSObject();
            r.put("agendados", lista.length());
            call.resolve(r);
        } catch (Exception e) {
            call.reject(e.getMessage());
        }
    }

    @PluginMethod
    public void testar(PluginCall call) {
        try {
            JSObject a = call.getObject("alarme", new JSObject());
            Agendador.agendarUm(getContext(), new JSONObject(a.toString()));
            call.resolve();
        } catch (Exception e) {
            call.reject(e.getMessage());
        }
    }

    @PluginMethod
    public void parar(PluginCall call) {
        AlarmeService.parar(getContext());
        call.resolve();
    }

    @PluginMethod
    public void sons(PluginCall call) {
        JSArray arr = new JSArray();
        String pkg = getContext().getPackageName();
        String[][] doApp = { { "alarme", "Sininho (do app)" }, { "alarme_caixinha", "Caixinha de música (do app)" }, { "alarme_marimba", "Marimba (do app)" }, { "alarme_harpa", "Harpa suave (do app)" } };
        for (String[] s : doApp) {
            JSObject o = new JSObject();
            o.put("titulo", s[1]);
            o.put("uri", "android.resource://" + pkg + "/raw/" + s[0]);
            arr.put(o);
        }
        try {
            RingtoneManager rm = new RingtoneManager(getActivity());
            rm.setType(RingtoneManager.TYPE_ALARM);
            Cursor c = rm.getCursor();
            while (c.moveToNext()) {
                JSObject o = new JSObject();
                o.put("titulo", c.getString(RingtoneManager.TITLE_COLUMN_INDEX));
                o.put("uri", rm.getRingtoneUri(c.getPosition()).toString());
                arr.put(o);
            }
        } catch (Exception ignored) {}
        JSObject r = new JSObject();
        r.put("sons", arr);
        call.resolve(r);
    }

    @PluginMethod
    public void previa(PluginCall call) {
        pararPrevia();
        try {
            previa = new MediaPlayer();
            previa.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            previa.setDataSource(getContext(), Uri.parse(call.getString("uri", "")));
            previa.prepare();
            previa.start();
            call.resolve();
        } catch (Exception e) {
            pararPrevia();
            call.reject(e.getMessage());
        }
    }

    @PluginMethod
    public void pararPrevia(PluginCall call) {
        pararPrevia();
        call.resolve();
    }

    private void pararPrevia() {
        if (previa != null) {
            try { previa.stop(); } catch (Exception ignored) {}
            try { previa.release(); } catch (Exception ignored) {}
            previa = null;
        }
    }

    @Override
    protected void handleOnDestroy() {
        pararPrevia();
        super.handleOnDestroy();
    }
}
