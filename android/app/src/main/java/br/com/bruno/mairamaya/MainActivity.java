package br.com.bruno.mairamaya;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(DespertadorPlugin.class);
        registerPlugin(BabaNativePlugin.class);
        super.onCreate(savedInstanceState);
        if (getBridge() != null) {
            // Babá: o som da câmera toca sem precisar tocar na tela
            getBridge().getWebView().getSettings().setMediaPlaybackRequiresUserGesture(false);
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        // Babá ligada: o JavaScript continua rodando com a tela apagada / app em segundo plano
        if (BabaService.running && getBridge() != null) getBridge().getWebView().resumeTimers();
    }
}
