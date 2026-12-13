package com.israelarbov.dailytasks;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {

    private WebView webView;
    private boolean quickAddPending = false;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        quickAddPending = getIntent() != null && getIntent().getBooleanExtra("QUICK_ADD", false);

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);

        webView.addJavascriptInterface(new AndroidBridge(), "AndroidBridge");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (quickAddPending) {
                    quickAddPending = false;
                    webView.evaluateJavascript("if(window.triggerQuickAddToday) window.triggerQuickAddToday();", null);
                }
            }
        });

        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && intent.getBooleanExtra("QUICK_ADD", false)) {
            if (webView != null) {
                webView.evaluateJavascript("if(window.triggerQuickAddToday) window.triggerQuickAddToday();", null);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.evaluateJavascript("if(window.reloadFromNative) window.reloadFromNative();", null);
        }
    }

    public class AndroidBridge {
        @JavascriptInterface
        public String getInitialState() {
            return StorageHelper.loadAndRolloverStateJson(MainActivity.this);
        }

        @JavascriptInterface
        public void syncTasks(String jsonState) {
            StorageHelper.saveStateJson(MainActivity.this, jsonState);
            DailyTasksWidgetProvider.updateAllWidgets(MainActivity.this);
        }
    }
}
