package com.walid.worthwatch;

import android.app.Activity;
import android.app.UiModeManager;
import android.content.res.Configuration;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.KeyEvent;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.webkit.WebViewAssetLoader;

/**
 * Worthwatch: a thin native shell. The UI and the recommender live in assets/index.html.
 * The page is served from https://appassets.androidplatform.net so it can call the
 * YouTube Data API like a normal website. Tapping a video opens it in SmartTube.
 */
public class MainActivity extends Activity {

    // SmartTube stable, beta, and the older package name.
    private static final String[] SMARTTUBE_PACKAGES = {
            "com.teamsmart.videomanager.tv",
            "com.liskovsoft.smarttubetv.beta",
            "com.liskovsoft.smarttubetv"
    };

    private WebView web;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#140e0c"));
        web.setFocusable(true);
        web.setFocusableInTouchMode(true);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMediaPlaybackRequiresUserGesture(true);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return loader.shouldInterceptRequest(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                if ("appassets.androidplatform.net".equals(u.getHost())) return false;
                // Any outside link: hand it to Android instead of navigating away.
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, u));
                } catch (ActivityNotFoundException ignored) { }
                return true;
            }
        });

        web.addJavascriptInterface(new Bridge(), "Android");
        setContentView(web);
        web.loadUrl("https://appassets.androidplatform.net/assets/index.html");
        web.requestFocus();
    }

    /** Back button: let the page close its settings panel first; otherwise leave the app. */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_BACK && web != null) {
            if (event.getAction() == KeyEvent.ACTION_UP) {
                web.evaluateJavascript("(window.onBack&&window.onBack())?'1':'0'", value -> {
                    if (value == null || !value.contains("1")) finish();
                });
            }
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    private String installedSmartTube() {
        PackageManager pm = getPackageManager();
        for (String p : SMARTTUBE_PACKAGES) {
            try {
                pm.getPackageInfo(p, 0);
                return p;
            } catch (PackageManager.NameNotFoundException ignored) { }
        }
        return "";
    }

    private boolean tryStart(Uri uri, String pkg) {
        Intent i = new Intent(Intent.ACTION_VIEW, uri);
        if (pkg != null) i.setPackage(pkg);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(i);
            return true;
        } catch (ActivityNotFoundException e) {
            return false;
        }
    }

    private void openVideo(String id) {
        if (id == null || !id.matches("[A-Za-z0-9_-]{6,20}")) return;
        Uri watch = Uri.parse("https://www.youtube.com/watch?v=" + id);
        Uri vnd = Uri.parse("vnd.youtube:" + id);
        for (String p : SMARTTUBE_PACKAGES) {
            if (tryStart(watch, p) || tryStart(vnd, p)) return;
        }
        Toast.makeText(this, "SmartTube not found, opening another player", Toast.LENGTH_LONG).show();
        if (!tryStart(watch, null)) tryStart(vnd, null);
    }

    /** Methods the page can call as window.Android.xxx() */
    private class Bridge {
        @JavascriptInterface
        public String apiKey() {
            return BuildConfig.YT_API_KEY;
        }

        @JavascriptInterface
        public String smartTube() {
            return installedSmartTube();
        }

        @JavascriptInterface
        public boolean isTv() {
            UiModeManager um = (UiModeManager) getSystemService(UI_MODE_SERVICE);
            return um != null && um.getCurrentModeType() == Configuration.UI_MODE_TYPE_TELEVISION;
        }

        @JavascriptInterface
        public String version() {
            return BuildConfig.VERSION_NAME;
        }

        @JavascriptInterface
        public void open(final String videoId) {
            runOnUiThread(() -> openVideo(videoId));
        }
    }

    @Override
    protected void onDestroy() {
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
