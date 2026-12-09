package br.com.bruno.mairamaya;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import com.getcapacitor.CapacitorWebView;

/**
 * WebView do app. Com a câmera da babá ligada, ela finge que continua visível quando a
 * tela bloqueia: assim o Chromium não suspende a câmera nem o microfone.
 */
public class BabaWebView extends CapacitorWebView {

    static volatile boolean keepAlive = false;

    public BabaWebView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(keepAlive ? View.VISIBLE : visibility);
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, keepAlive ? View.VISIBLE : visibility);
    }
}
