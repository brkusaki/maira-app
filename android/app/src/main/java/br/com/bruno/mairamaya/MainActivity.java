package br.com.bruno.mairamaya;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(DespertadorPlugin.class);
        super.onCreate(savedInstanceState);
    }
}
