package com.webtv.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

/**
 * WebTV 启动器：全屏 WebView 直接打开局域网里的 WebTV 页面。
 * 装到电视盒子后，桌面图标一键进入，遥控器可直接操作网页。
 */
public class MainActivity extends Activity {

    // 默认地址。电脑 IP 变了可在盒子上按遥控器「菜单」键修改，无需重编译。
    private static final String DEFAULT_URL = "http://192.168.31.134:8080/";
    private static final String PREF_NAME = "webtv_launcher";
    private static final String PREF_URL = "server_url";

    private WebView webView;
    private FrameLayout root;
    private View fullscreenView;
    private WebChromeClient.CustomViewCallback fullscreenCallback;
    private String serverUrl;
    private boolean dialogShown = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        requestWindowFeature(Window.FEATURE_NO_TITLE);
        int flags = WindowManager.LayoutParams.FLAG_FULLSCREEN
                | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
        getWindow().setFlags(flags, flags);

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        setContentView(root);

        webView = new WebView(this);
        root.addView(webView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);            // hls.js / 前端逻辑
        s.setDomStorageEnabled(true);            // 观看历史 localStorage
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE); // 每次读最新前端，避免改了样式还显示旧的
        s.setJavaScriptCanOpenWindowsAutomatically(true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedError(WebView view, int errorCode,
                                        String description, String failingUrl) {
                // 只在主页本身加载失败时弹地址设置，播放地址解析失败不要打扰
                if (!dialogShown && serverUrl != null
                        && failingUrl != null && failingUrl.startsWith(serverUrl)) {
                    dialogShown = true;
                    showUrlDialog();
                }
            }
        });

        // 视频点全屏时交给原生全屏视图，否则盒子上全屏按钮无效
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onShowCustomView(View view, CustomViewCallback cb) {
                if (fullscreenView != null) {
                    cb.onCustomViewHidden();
                    return;
                }
                fullscreenView = view;
                fullscreenCallback = cb;
                root.addView(view, new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT));
                webView.setVisibility(View.GONE);
                Toast.makeText(MainActivity.this, "全屏播放中 · 按返回键退出全屏", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onHideCustomView() {
                if (fullscreenView == null) return;
                root.removeView(fullscreenView);
                fullscreenView = null;
                webView.setVisibility(View.VISIBLE);
                if (fullscreenCallback != null) {
                    fullscreenCallback.onCustomViewHidden();
                    fullscreenCallback = null;
                }
            }
        });

        SharedPreferences p = getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        serverUrl = p.getString(PREF_URL, DEFAULT_URL);
        webView.loadUrl(serverUrl);
        webView.requestFocus();
    }

    /** 弹窗修改服务器地址：电脑换 IP 或重装系统后不必重新编译 APK */
    private void showUrlDialog() {
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setText(serverUrl);
        input.setSelection(input.getText().length());

        new AlertDialog.Builder(this)
                .setTitle("WebTV 服务器地址")
                .setMessage("输入运行 WebTV 的电脑局域网地址，例如 http://192.168.31.134:8080")
                .setView(input)
                .setCancelable(false)
                .setPositiveButton("连接", (d, w) -> {
                    dialogShown = false;
                    String u = input.getText().toString().trim();
                    if (!u.startsWith("http://") && !u.startsWith("https://")) {
                        u = "http://" + u;
                    }
                    if (!u.endsWith("/")) u += "/";
                    serverUrl = u;
                    getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                            .edit().putString(PREF_URL, u).apply();
                    webView.loadUrl(u);
                })
                .setNegativeButton("重试", (d, w) -> {
                    dialogShown = false;
                    webView.reload();
                })
                .show();
    }

    @Override
    public void onBackPressed() {
        // 全屏时返回键先退出全屏，不触碰网页弹层
        if (fullscreenView != null) {
            WebChromeClient c = webView.getWebChromeClient();
            if (c != null) c.onHideCustomView();
            return;
        }
        // 其余情况先问网页：能否关掉详情/选集弹层、退出网页全屏、退出遥控器模式。
        // 网页消费了就不走原生返回，否则按原来的 WebView 回退/退出处理。
        webView.evaluateJavascript(
            "(function(){try{return window.__webtvBack ? window.__webtvBack() : false;}catch(e){return false;}})()",
            value -> {
                if ("true".equals(value)) return;
                if (webView.canGoBack()) webView.goBack();
                else finish();
            });
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        // 遥控器菜单键：随时改服务器地址
        if (event.getAction() == KeyEvent.ACTION_DOWN
                && (event.getKeyCode() == KeyEvent.KEYCODE_MENU
                    || event.getKeyCode() == KeyEvent.KEYCODE_SETTINGS)) {
            showUrlDialog();
            return true;
        }
        return super.dispatchKeyEvent(event);
    }
}
