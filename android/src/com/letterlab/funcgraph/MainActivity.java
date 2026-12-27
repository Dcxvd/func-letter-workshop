package com.letterlab.funcgraph;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.Window;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 函数图像字母工坊 · Android 外壳（v1.0）
 *
 * 把 assets/index.html 这份单文件网页装进全屏 WebView，完全离线运行：
 *  - 不申请任何权限（不联网、不读写存储）
 *  - 深色状态栏 / 导航栏，与网页的 #0b1020 背景衔接
 *  - 通过一个极小的 JS 桥，把「从剪贴板粘贴」按钮接到系统剪贴板
 *  - 若初始化出现任何异常，直接把错误信息显示在屏幕上（便于截图反馈）
 */
public class MainActivity extends Activity {

    private static final String START_URL = "file:///android_asset/index.html";
    private static final int BG = Color.parseColor("#0B1020");

    private WebView webView;

    @SuppressWarnings("deprecation")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setupWindow();
            buildUi();
        } catch (Throwable t) {
            showFatal(t);
        }
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BG);

        webView = new WebView(this);
        webView.setBackgroundColor(BG);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        webView.setVerticalScrollBarEnabled(false);
        webView.setHorizontalScrollBarEnabled(false);
        root.addView(webView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setLoadsImagesAutomatically(true);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setTextZoom(100);
        s.setMediaPlaybackRequiresUserGesture(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                s.setSafeBrowsingEnabled(false); // 纯本地页面，跳过安全浏览检查
            } catch (Throwable ignored) {
            }
        }

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                injectClipboardShim(view);
            }
        });
        webView.setWebChromeClient(new WebChromeClient());
        webView.addJavascriptInterface(new NativeBridge(), "FuncLetterNative");
        webView.loadUrl(START_URL);
    }

    /** 深色状态栏 / 导航栏，浅色图标 */
    @SuppressWarnings("deprecation")
    private void setupWindow() {
        Window w = getWindow();
        w.setStatusBarColor(BG);
        w.setNavigationBarColor(BG);
        View decor = w.getDecorView();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            int flags = decor.getSystemUiVisibility();
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            decor.setSystemUiVisibility(flags);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            w.setStatusBarContrastEnforced(false);
            w.setNavigationBarContrastEnforced(false);
        }
    }

    /** 出错时把堆栈直接显示在屏幕上，方便截图反馈 */
    @SuppressWarnings("deprecation")
    private void showFatal(Throwable t) {
        try {
            StringWriter sw = new StringWriter();
            t.printStackTrace(new PrintWriter(sw));
            TextView tv = new TextView(this);
            tv.setText("启动出错，请把这段文字截图发给作者：\n\n" + sw.toString());
            tv.setTextColor(Color.parseColor("#FDA4AF"));
            tv.setTextSize(12f);
            tv.setPadding(36, 120, 36, 36);
            tv.setTextIsSelectable(true);
            tv.setBackgroundColor(BG);
            ScrollView sv = new ScrollView(this);
            sv.setBackgroundColor(BG);
            sv.addView(tv);
            setContentView(sv);
        } catch (Throwable ignored) {
        }
    }

    /**
     * 页面加载完成后注入一小段脚本：把 navigator.clipboard 换成一个走原生剪贴板的小垫片，
     * 这样页面里的「从剪贴板粘贴」按钮在 App 里也能一键生效。
     */
    private void injectClipboardShim(WebView view) {
        String js = ""
                + "(function(){"
                + "if(window.__flClipShim)return;window.__flClipShim=1;"
                + "try{"
                + "var b=window.FuncLetterNative;"
                + "var c={"
                + "readText:function(){return new Promise(function(res,rej){"
                + "try{var t=(b&&b.readClipboard)?b.readClipboard():'';"
                + "if(t===null||t===undefined){rej(new Error('empty'));return;}"
                + "res(String(t));}catch(e){rej(e);}});},"
                + "writeText:function(t){return new Promise(function(res){"
                + "try{if(b&&b.writeClipboard)b.writeClipboard(String(t));}catch(e){}res();});}"
                + "};"
                + "Object.defineProperty(navigator,'clipboard',{configurable:true,get:function(){return c;}});"
                + "}catch(e){}"
                + "})();";
        view.evaluateJavascript(js, null);
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (webView != null) webView.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) webView.onResume();
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.removeJavascriptInterface("FuncLetterNative");
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    /** 暴露给网页的原生剪贴板桥（在 WebView 的 JavaBridge 线程中被调用） */
    public class NativeBridge {

        @JavascriptInterface
        public String readClipboard() {
            final Context ctx = getApplicationContext();
            final AtomicReference<String> ref = new AtomicReference<String>("");
            final CountDownLatch latch = new CountDownLatch(1);
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override
                public void run() {
                    try {
                        ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null && cm.hasPrimaryClip()) {
                            ClipData clip = cm.getPrimaryClip();
                            if (clip != null && clip.getItemCount() > 0) {
                                CharSequence cs = clip.getItemAt(0).coerceToText(ctx);
                                if (cs != null) ref.set(cs.toString());
                            }
                        }
                    } catch (Throwable ignored) {
                        // 读不到剪贴板就返回空串，页面会提示「剪贴板为空」并允许长按手动粘贴
                    }
                    latch.countDown();
                }
            });
            try {
                latch.await(1500, TimeUnit.MILLISECONDS);
            } catch (InterruptedException ignored) {
            }
            return ref.get();
        }

        @JavascriptInterface
        public void writeClipboard(final String text) {
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override
                public void run() {
                    try {
                        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) {
                            cm.setPrimaryClip(ClipData.newPlainText("函数图像字母工坊", text == null ? "" : text));
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });
        }
    }
}