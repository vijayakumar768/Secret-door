package com.myshop.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.webkit.*;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends Activity {
    WebView w;
    ValueCallback<Uri[]> cb;

    class Bridge {
        @JavascriptInterface
        public void post(final String url, final String json, final String id) {
            new Thread(() -> {
                boolean ok = false;
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                    c.setRequestMethod("POST");
                    c.setRequestProperty("Content-Type", "application/json");
                    c.setRequestProperty("Accept", "application/json");
                    c.setConnectTimeout(15000);
                    c.setReadTimeout(25000);
                    c.setDoOutput(true);
                    OutputStream o = c.getOutputStream();
                    o.write(json.getBytes("UTF-8"));
                    o.close();
                    int code = c.getResponseCode();
                    ok = code >= 200 && code < 300;
                } catch (Exception e) { ok = false; }
                final boolean r = ok;
                runOnUiThread(() -> w.evaluateJavascript("netDone('" + id + "'," + r + ")", null));
            }).start();
        }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(0xFFF5F5F7);
        getWindow().setNavigationBarColor(0xFFF5F5F7);
        int fl = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (Build.VERSION.SDK_INT >= 26) fl |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        getWindow().getDecorView().setSystemUiVisibility(fl);
        w = new WebView(this);
        w.setBackgroundColor(0xFFF5F5F7);
        setContentView(w);
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        w.addJavascriptInterface(new Bridge(), "Android");
        w.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                if (r.getUrl().toString().startsWith("file:")) return false;
                startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl()));
                return true;
            }
        });
        w.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> c, FileChooserParams p) {
                if (cb != null) cb.onReceiveValue(null);
                cb = c;
                try { startActivityForResult(p.createIntent(), 1); }
                catch (Exception e) { cb = null; return false; }
                return true;
            }
        });
        w.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onActivityResult(int rq, int rs, Intent d) {
        if (rq == 1 && cb != null) {
            cb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(rs, d));
            cb = null;
        }
    }

    @Override
    public void onBackPressed() {
        w.evaluateJavascript("(window.goBack&&goBack())?'1':'0'", v -> {
            if (!"\"1\"".equals(v)) finish();
        });
    }
}

