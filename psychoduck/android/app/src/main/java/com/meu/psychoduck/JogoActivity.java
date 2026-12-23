package com.meu.psychoduck;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebSettings;
import android.webkit.WebView;

/** Casca Android: mostra o jogo em tela cheia a partir dos arquivos do próprio APK. */
public class JogoActivity extends Activity {
    private WebView jogo;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        jogo = new WebView(this);
        WebSettings s = jogo.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        jogo.setBackgroundColor(0xFF000000);
        setContentView(jogo);
        jogo.loadUrl("file:///android_asset/index.html");
    }

    @Override
    public void onWindowFocusChanged(boolean foco) {
        super.onWindowFocusChanged(foco);
        // Modo imersivo: esconde as barras do sistema.
        if (foco) getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    /** Voltar pausa a luta; no menu principal, sai do jogo. */
    @Override
    public void onBackPressed() {
        jogo.evaluateJavascript("window.voltar()", r -> { if (!"true".equals(r)) finish(); });
    }

    @Override
    protected void onPause() { super.onPause(); jogo.onPause(); }

    @Override
    protected void onResume() { super.onResume(); jogo.onResume(); }
}
