package com.qbang.query;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity implements View.OnClickListener, DownloadListener {

    static final String HOME_URL = "https://fen-qb.ayjrw.cn/index.php";
    static final String HOST_MAIN = "fen-qb.ayjrw.cn";
    static final String HOST_LEGACY = "box.ayjrw.cn";
    private static final String STATE_LAST_URL = "lastUrl";

    WebView webView;
    ProgressBar progressBar;
    TextView txtTitle;
    View errorView;
    TextView txtErrorDetail;
    String lastUrl = HOME_URL;
    private long lastBackPress = 0L;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        webView = findViewById(R.id.webView);
        progressBar = findViewById(R.id.progress);
        txtTitle = findViewById(R.id.txtTitle);
        errorView = findViewById(R.id.errorView);
        txtErrorDetail = findViewById(R.id.txtErrorDetail);
        ImageButton btnBack = findViewById(R.id.btnBack);
        Button btnRetry = findViewById(R.id.btnRetry);

        btnBack.setOnClickListener(this);
        btnRetry.setOnClickListener(this);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setLoadsImagesAutomatically(true);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setMediaPlaybackRequiresUserGesture(true);
        s.setSupportMultipleWindows(false);

        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(webView, false);

        webView.setBackgroundColor(Color.rgb(240, 246, 255));
        webView.setVerticalScrollBarEnabled(false);
        webView.setWebViewClient(new QbangWebViewClient(this));
        webView.setWebChromeClient(new QbangWebChromeClient(this));
        webView.setDownloadListener(this);

        if (savedInstanceState != null) {
            String saved = savedInstanceState.getString(STATE_LAST_URL);
            if (saved != null && saved.length() > 0) {
                lastUrl = saved;
            }
        }
        webView.loadUrl(lastUrl);
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btnBack) {
            if (webView != null && webView.canGoBack()) {
                webView.goBack();
            } else {
                finish();
            }
        } else if (id == R.id.btnRetry) {
            errorView.setVisibility(View.GONE);
            webView.setVisibility(View.VISIBLE);
            webView.loadUrl(lastUrl != null ? lastUrl : HOME_URL);
        }
    }

    @Override
    public void onDownloadStart(String url, String userAgent, String contentDisposition,
                                String mimetype, long contentLength) {
        if (url != null) {
            openExternal(Uri.parse(url), false);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_LAST_URL, lastUrl);
    }

    @Override
    protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
    }

    @Override
    protected void onDestroy() {
        CookieManager.getInstance().flush();
        if (webView != null) {
            webView.stopLoading();
            webView.setWebChromeClient(null);
            webView.setWebViewClient(null);
            webView.setDownloadListener(null);
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastBackPress < 2000L) {
            super.onBackPressed();
        } else {
            lastBackPress = now;
            Toast.makeText(this, R.string.exit_hint, Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Returns true when the URL was handled outside the WebView (or blocked).
     * Keeps the Q绑查询 pages inside the WebView, opens other sites in the system browser.
     */
    boolean handleUrl(String url) {
        if (url == null || url.length() == 0) {
            return true;
        }
        Uri uri;
        try {
            uri = Uri.parse(url);
        } catch (Exception e) {
            return true;
        }
        String scheme = uri.getScheme();
        if (scheme == null) {
            return true;
        }
        scheme = scheme.toLowerCase(Locale.ROOT);

        if ("http".equals(scheme) || "https".equals(scheme)) {
            String host = uri.getHost();
            if (host != null) {
                host = host.toLowerCase(Locale.ROOT);
                if (HOST_MAIN.equals(host) || HOST_LEGACY.equals(host)) {
                    return false; // load inside the WebView
                }
            }
            openExternal(uri, false);
            return true;
        }

        if ("javascript".equals(scheme) || "file".equals(scheme) || "content".equals(scheme)
                || "about".equals(scheme) || "data".equals(scheme) || "blob".equals(scheme)) {
            return true;
        }

        // mqqapi:// (QQ profile card), mqq://, weixin://, tel:, mailto:, ...
        boolean qqScheme = scheme.startsWith("mqq") || scheme.startsWith("wtloginmqq");
        openExternal(uri, qqScheme);
        return true;
    }

    private void openExternal(Uri uri, boolean qqScheme) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            intent.addCategory(Intent.CATEGORY_BROWSABLE);
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, qqScheme ? R.string.qq_not_found : R.string.no_app_to_open,
                    Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, qqScheme ? R.string.qq_not_found : R.string.no_app_to_open,
                    Toast.LENGTH_SHORT).show();
        }
    }

    WebResourceResponse interceptRequest(String url) {
        if (url == null) {
            return null;
        }
        // Serve the QR library bundled in assets so QR generation never depends on the CDN.
        if (url.endsWith("/qrcode.min.js") && url.contains("qrcodejs")) {
            try {
                InputStream in = getAssets().open("qrcode.min.js");
                WebResourceResponse response = new WebResourceResponse("application/javascript", "UTF-8", in);
                Map<String, String> headers = new HashMap<String, String>();
                headers.put("Cache-Control", "no-cache");
                response.setResponseHeaders(headers);
                return response;
            } catch (IOException ignored) {
                // fall through to the network request
            }
        }
        return null;
    }

    void showError(String detail) {
        progressBar.setVisibility(View.GONE);
        webView.setVisibility(View.INVISIBLE);
        String message = getString(R.string.error_detail);
        if (detail != null && detail.trim().length() > 0) {
            message = message + "\n(" + detail.trim() + ")";
        }
        txtErrorDetail.setText(message);
        errorView.setVisibility(View.VISIBLE);
    }
}

class QbangWebViewClient extends WebViewClient {

    private final MainActivity activity;

    QbangWebViewClient(MainActivity activity) {
        this.activity = activity;
    }

    @Override
    public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
        Uri uri = request == null ? null : request.getUrl();
        return activity.handleUrl(uri == null ? null : uri.toString());
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean shouldOverrideUrlLoading(WebView view, String url) {
        return activity.handleUrl(url);
    }

    @Override
    public void onPageStarted(WebView view, String url, Bitmap favicon) {
        if (url != null) {
            activity.lastUrl = url;
        }
        activity.errorView.setVisibility(View.GONE);
        activity.webView.setVisibility(View.VISIBLE);
        activity.progressBar.setVisibility(View.VISIBLE);
    }

    @Override
    public void onPageFinished(WebView view, String url) {
        activity.progressBar.setVisibility(View.GONE);
    }

    @Override
    public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
        if (request != null && request.isForMainFrame()) {
            activity.showError(error == null ? null : String.valueOf(error.getDescription()));
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
        // API 21-22 only; API 23+ goes through the WebResourceRequest overload above.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M
                && failingUrl != null && failingUrl.equals(activity.lastUrl)) {
            activity.showError(description);
        }
    }

    @Override
    public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
        Uri uri = request == null ? null : request.getUrl();
        return activity.interceptRequest(uri == null ? null : uri.toString());
    }

    @Override
    @SuppressWarnings("deprecation")
    public WebResourceResponse shouldInterceptRequest(WebView view, String url) {
        return activity.interceptRequest(url);
    }
}

class QbangWebChromeClient extends WebChromeClient {

    private final MainActivity activity;

    QbangWebChromeClient(MainActivity activity) {
        this.activity = activity;
    }

    @Override
    public void onProgressChanged(WebView view, int newProgress) {
        activity.progressBar.setProgress(newProgress);
        if (newProgress >= 100) {
            activity.progressBar.setVisibility(View.GONE);
        } else if (activity.errorView.getVisibility() != View.VISIBLE) {
            activity.progressBar.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onReceivedTitle(WebView view, String title) {
        if (title != null && title.trim().length() > 0) {
            activity.txtTitle.setText(title.trim());
        }
    }
}
