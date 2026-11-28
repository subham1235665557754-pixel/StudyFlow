package com.studyxpanda.store;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Intent;
import android.animation.ObjectAnimator;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.ConnectivityManager;
import android.net.http.SslError;
import android.graphics.PorterDuff;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.URLUtil;
import android.webkit.JavascriptInterface;
import android.webkit.SslErrorHandler;
import android.webkit.ValueCallback;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

// Opens web apps inside the store (not in Chrome)
public class WebAppActivity extends Activity {

    // false = the website / app name is NOT shown in the top bar (your store name + logo is shown instead)
    static final boolean SHOW_SITE_TITLE = false;

    // true = web pages feel like a native app: no scrollbars / zoom / text selection / tap flash
    static final boolean NATIVE_FEEL = true;
    static final String NATIVE_JS = "(function(){if(window.__pandaNative)return;window.__pandaNative=true;"
            + "var s=document.createElement('style');"
            + "s.innerHTML='*{-webkit-tap-highlight-color:transparent!important}"
            + "html,body{touch-action:manipulation}::-webkit-scrollbar{display:none}"
            + "body{-webkit-user-select:none;user-select:none;-webkit-touch-callout:none}"
            + "input,textarea,[contenteditable=true]{-webkit-user-select:text;user-select:text}';"
            + "(document.head||document.documentElement).appendChild(s);})();";

    // true = the website's own top header is hidden automatically, so the page starts
    // right under your app title bar (script: app/src/main/assets/hide_header.js)
    static final boolean AUTO_HIDE_SITE_HEADER = true;

    // Optional: CSS selectors of elements INSIDE the website to hide, comma separated.
    // Example: "header, .site-logo, #topbar"   (leave empty to hide nothing)
    static final String HIDE_SELECTORS = "";

    WebView web;
    ProgressBar bar;
    FrameLayout full;
    LinearLayout main;
    TextView titleTv;
    View customView;
    WebChromeClient.CustomViewCallback customCb;
    ValueCallback<Uri[]> fileCb;
    String pUrl, pUa, pCd, pMime;
    ConnectivityManager.NetworkCallback netCb;
    String currentUrl;
    String hideJs;
    FrameLayout loadingOv;
    boolean loadingHidden = false;
    ObjectAnimator pulse;
    boolean autoHide = AUTO_HIDE_SITE_HEADER, showTitle = SHOW_SITE_TITLE;
    String hideCss = HIDE_SELECTORS;
    boolean showingError = false;
    String[] srvNames, srvUrls;
    int srvIdx = 0;
    TextView srvChip;
    String iconUrl;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        UI.theme(this);
        Store.loadCache(this);
        Img.init(this);

        String url = getIntent().getStringExtra("url");
        String title = getIntent().getStringExtra("title");
        url = fixUrl(url);
        if (title == null || title.length() == 0) title = Store.cfg.storeName;
        // per-app options from the Admin app
        autoHide = getIntent().getBooleanExtra("hideHeader", AUTO_HIDE_SITE_HEADER);
        showTitle = getIntent().getBooleanExtra("showTitle", SHOW_SITE_TITLE);
        String hc = getIntent().getStringExtra("hideCss");
        if (hc != null) hideCss = hc.trim();
        srvNames = getIntent().getStringArrayExtra("serverNames");
        srvUrls = getIntent().getStringArrayExtra("serverUrls");
        srvIdx = getIntent().getIntExtra("serverIndex", 0);
        iconUrl = getIntent().getStringExtra("icon");
        if (srvUrls != null) {
            for (int k = 0; k < srvUrls.length; k++) srvUrls[k] = fixUrl(srvUrls[k]);
        }
        if (srvUrls != null && (srvIdx < 0 || srvIdx >= srvUrls.length)) srvIdx = 0;

        FrameLayout rootFrame = new FrameLayout(this);
        rootFrame.setBackgroundColor(UI.BG);

        main = new LinearLayout(this);
        main.setOrientation(LinearLayout.VERTICAL);

        // top bar
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setBackgroundColor(UI.BG);
        top.setPadding(UI.dp(this, 6), 0, UI.dp(this, 6), 0);

        Glyph back = new Glyph(this, Glyph.BACK);
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                finish();
            }
        });
        top.addView(back, new LinearLayout.LayoutParams(UI.dp(this, 44), UI.dp(this, 46)));

        // your store logo + name (the website title stays hidden)
        ImageView brand = new ImageView(this);
        brand.setScaleType(ImageView.ScaleType.CENTER_CROP);
        brand.setImageResource(R.mipmap.ic_launcher);
        UI.clip(brand, UI.dp(this, 8));
        Img.loadOrFallback(Store.cfg.logo, brand, R.mipmap.ic_launcher);
        top.addView(brand, UI.lp(this, UI.dp(this, 28), UI.dp(this, 28), 4, 0, 10, 0));

        titleTv = UI.text(this, showTitle ? title : Store.cfg.storeName, 18, UI.WHITE, true);
        titleTv.setSingleLine(true);
        titleTv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        top.addView(titleTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (srvUrls != null && srvUrls.length > 1) {
            srvChip = UI.text(this, srvNames[srvIdx], 12, UI.onColor(UI.ACCENT), true);
            srvChip.setBackground(UI.box(this, UI.ACCENT, 0, 14));
            srvChip.setPadding(UI.dp(this, 12), UI.dp(this, 6), UI.dp(this, 12), UI.dp(this, 6));
            srvChip.setSingleLine(true);
            srvChip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    showServerPicker();
                }
            });
            UI.press(srvChip);
            top.addView(srvChip, UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 4, 0));
        }

        Glyph reload = new Glyph(this, Glyph.REFRESH);
        reload.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                reloadPage();
            }
        });
        top.addView(reload, new LinearLayout.LayoutParams(UI.dp(this, 44), UI.dp(this, 46)));

        Glyph close = new Glyph(this, Glyph.CLOSE);
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                finish();
            }
        });
        top.addView(close, new LinearLayout.LayoutParams(UI.dp(this, 40), UI.dp(this, 46)));

        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.getProgressDrawable().setColorFilter(UI.ACCENT, PorterDuff.Mode.SRC_IN);

        web = new WebView(this);
        web.setVerticalScrollBarEnabled(false);
        web.setHorizontalScrollBarEnabled(false);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.setBackgroundColor(UI.BG);

        main.addView(top, UI.lp(ViewGroup.LayoutParams.MATCH_PARENT, UI.dp(this, 46)));
        FrameLayout webWrap = new FrameLayout(this);
        webWrap.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        loadingOv = buildLoading();
        webWrap.addView(loadingOv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        webWrap.addView(bar, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UI.dp(this, 3), Gravity.TOP));
        main.addView(webWrap, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        full = new FrameLayout(this);
        full.setBackgroundColor(Color.BLACK);
        full.setVisibility(View.GONE);

        rootFrame.addView(main, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        rootFrame.addView(full, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(rootFrame);

        setupWeb();
        currentUrl = url;
        web.loadUrl(url);
        web.postDelayed(new Runnable() {
            public void run() {
                hideLoading();
            }
        }, 12000);
        web.postDelayed(new Runnable() {
            public void run() {
                // still (almost) nothing after 25 s -> tell the user instead of a blank page
                if (!showingError && web.getProgress() < 30) pageFailed();
            }
        }, 25000);
    }

    // Admin may save "example.com/page" without https:// -> WebView cannot open that, so fix it here
    static String fixUrl(String u) {
        if (u == null) return "about:blank";
        u = u.trim().replace(" ", "%20");
        if (u.length() == 0) return "about:blank";
        String low = u.toLowerCase(java.util.Locale.US);
        if (low.startsWith("//")) return "https:" + u;
        if (low.startsWith("http://") || low.startsWith("https://") || low.startsWith("file:")
                || low.startsWith("about:") || low.startsWith("data:") || low.startsWith("javascript:")) return u;
        return "https://" + u;
    }

    static String hostOf(String u) {
        try {
            String h = Uri.parse(u).getHost();
            return h == null ? "" : h.toLowerCase(java.util.Locale.US);
        } catch (Exception e) {
            return "";
        }
    }

    // true if this address belongs to the app the admin configured (own servers only)
    boolean isOwnHost(String u) {
        String h = hostOf(u);
        if (h.length() == 0) return false;
        if (h.equals(hostOf(currentUrl))) return true;
        if (srvUrls != null) {
            for (String s : srvUrls) if (h.equals(hostOf(s))) return true;
        }
        return false;
    }

    void setupWeb() {
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(false);
        s.setSupportZoom(false);
        s.setDisplayZoomControls(false);
        s.setTextZoom(100); // phone font-size setting no longer breaks page layouts
        s.setSupportMultipleWindows(false);
        web.setNestedScrollingEnabled(true);
        // keep the touch stream with the page so scrolling never gets "stolen" by a parent view
        web.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, android.view.MotionEvent ev) {
                if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(true);
                return false;
            }
        });
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        // remove "; wv" so sites treat this as a normal Chrome browser
        String ua = s.getUserAgentString();
        if (ua != null) s.setUserAgentString(ua.replace("; wv", ""));

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);

        web.addJavascriptInterface(new Bridge(), "App");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, String url) {
                return handleUrl(url, true);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                return handleUrl(req.getUrl().toString(), req.isForMainFrame());
            }

            // mode "blockall": YouTube players / scripts embedded inside pages are blocked too
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest req) {
                if (Store.cfg.ytMode.equals("blockall") && Guard.isYoutubeHost(req.getUrl().toString())) {
                    return new WebResourceResponse("text/plain", "utf-8", new java.io.ByteArrayInputStream(new byte[0]));
                }
                return super.shouldInterceptRequest(v, req);
            }

            @Override
            public void onPageStarted(WebView v, String url, Bitmap icon) {
                bar.setVisibility(View.VISIBLE);
                if (url != null && (url.startsWith("http://") || url.startsWith("https://"))) {
                    currentUrl = url;
                    showingError = false;
                }
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                bar.setVisibility(View.GONE);
                hideSiteElements(v, url);
                hideLoading();
            }

            @Override
            public void onPageCommitVisible(WebView v, String url) {
                hideSiteElements(v, url);
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest req, WebResourceError err) {
                if (req.isForMainFrame()) pageFailed();
            }

            @Override
            public void onReceivedError(WebView v, int code, String desc, String failingUrl) {
                if (Build.VERSION.SDK_INT < 23) pageFailed();
            }

            @Override
            public void onReceivedSslError(WebView v, SslErrorHandler h, SslError e) {
                // Old phones (outdated root certificates / wrong date) reject valid sites.
                // Only the app's OWN configured servers are allowed through; everything else stays blocked.
                if (isOwnHost(e.getUrl())) {
                    h.proceed();
                    return;
                }
                h.cancel();
                if (e.getUrl() != null && hostOf(e.getUrl()).equals(hostOf(v.getUrl()))) pageFailed();
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView v, int p) {
                bar.setProgress(p);
                if (p >= 100) bar.setVisibility(View.GONE);
                if (p >= 80) hideLoading();
            }

            @Override
            public void onReceivedTitle(WebView v, String t) {
                // the website title is only used when SHOW_SITE_TITLE is true
                if (showTitle && titleTv.getText().length() == 0 && t != null && !t.startsWith("http")) titleTv.setText(t);
            }

            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                try {
                    startActivityForResult(params.createIntent(), 101);
                } catch (Exception e) {
                    fileCb = null;
                    return false;
                }
                return true;
            }

            @Override
            public void onShowCustomView(View view, CustomViewCallback cb) {
                if (customView != null) {
                    cb.onCustomViewHidden();
                    return;
                }
                customView = view;
                customCb = cb;
                full.addView(view);
                full.setVisibility(View.VISIBLE);
                main.setVisibility(View.GONE);
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
            }

            @Override
            public void onHideCustomView() {
                hideCustom();
            }
        });

        web.setDownloadListener(new DownloadListener() {
            public void onDownloadStart(String url, String ua, String cd, String mime, long len) {
                startDownload(url, ua, cd, mime);
            }
        });
    }

    // Hides elements inside the website (AUTO_HIDE_SITE_HEADER / HIDE_SELECTORS at the top)
    void hideSiteElements(WebView v, String url) {
        if (url == null || !url.startsWith("http")) return;
        if (NATIVE_FEEL) v.evaluateJavascript(NATIVE_JS, null);
        if (hideCss.length() > 0) {
            String css = hideCss.replace("\\", "\\\\").replace("'", "\\'");
            String js = "(function(){var s=document.createElement('style');"
                    + "s.innerHTML='" + css + "{display:none!important}';"
                    + "document.head.appendChild(s);})();";
            v.evaluateJavascript(js, null);
        }
        if (autoHide) {
            if (hideJs == null) hideJs = readAsset("hide_header.js");
            if (hideJs.length() > 0) v.evaluateJavascript(hideJs, null);
        }
    }

    String readAsset(String name) {
        try {
            InputStream is = getAssets().open(name);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) > 0) bo.write(buf, 0, n);
            is.close();
            return bo.toString("UTF-8");
        } catch (Exception e) {
            return "";
        }
    }

    // Branded loading screen shown until the page starts to appear
    FrameLayout buildLoading() {
        FrameLayout f = new FrameLayout(this);
        f.addView(new GlassBg(this), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        ImageView logo = new ImageView(this);
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        logo.setImageResource(R.mipmap.ic_launcher);
        UI.clip(logo, UI.dp(this, 18));
        Img.loadOrFallback(iconUrl != null && iconUrl.length() > 0 ? iconUrl : Store.cfg.logo, logo, R.mipmap.ic_launcher);
        c.addView(logo, UI.lp(UI.dp(this, 72), UI.dp(this, 72)));
        TextView t = UI.text(this, "Loading...", 14, UI.SUB, false);
        c.addView(t, UI.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 14, 0, 0));
        f.addView(c, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        pulse = ObjectAnimator.ofFloat(c, "alpha", 0.5f, 1f);
        pulse.setDuration(700);
        pulse.setRepeatCount(ObjectAnimator.INFINITE);
        pulse.setRepeatMode(ObjectAnimator.REVERSE);
        pulse.start();
        return f;
    }

    void showLoading() {
        loadingHidden = false;
        loadingOv.animate().cancel();
        loadingOv.setAlpha(1f);
        loadingOv.setVisibility(View.VISIBLE);
        if (pulse != null) pulse.start();
    }

    void switchServer(int idx) {
        if (srvUrls == null || idx < 0 || idx >= srvUrls.length) return;
        srvIdx = idx;
        if (srvChip != null) srvChip.setText(srvNames[idx]);
        showingError = false;
        showLoading();
        currentUrl = fixUrl(srvUrls[idx]);
        web.loadUrl(currentUrl);
        web.postDelayed(new Runnable() {
            public void run() {
                hideLoading();
            }
        }, 12000);
    }

    void showServerPicker() {
        if (srvNames == null) return;
        new AlertDialog.Builder(this, UI.dialogTheme())
                .setTitle("Choose server")
                .setItems(srvNames, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        if (which != srvIdx) switchServer(which);
                    }
                })
                .show();
    }

    void hideLoading() {
        if (loadingHidden || loadingOv == null) return;
        loadingHidden = true;
        if (pulse != null) pulse.cancel();
        loadingOv.animate().alpha(0f).setDuration(220).withEndAction(new Runnable() {
            public void run() {
                loadingOv.setVisibility(View.GONE);
            }
        }).start();
    }

    class Bridge {
        @JavascriptInterface
        public void next() {
            runOnUiThread(new Runnable() {
                public void run() {
                    if (srvUrls != null && srvUrls.length > 1) switchServer((srvIdx + 1) % srvUrls.length);
                }
            });
        }

        @JavascriptInterface
        public void retry() {
            runOnUiThread(new Runnable() {
                public void run() {
                    reloadPage();
                }
            });
        }
    }

    // The real page address is never shown: a neutral error page is used instead
    void pageFailed() {
        if (showingError) return;
        showingError = true;
        hideLoading();
        if (!NetWatch.online(this)) NoInternetActivity.show(this);
        web.post(new Runnable() {
            public void run() {
                web.loadDataWithBaseURL(null, errorHtml(), "text/html", "utf-8", null);
            }
        });
    }

    void reloadPage() {
        String u = web.getUrl();
        if (showingError || u == null || !u.startsWith("http")) {
            showingError = false;
            if (currentUrl != null) web.loadUrl(currentUrl);
        } else {
            web.reload();
        }
    }

    String errorHtml() {
        String bg = UI.light ? "#F4F6FC" : "#0B0D17";
        String fg = UI.light ? "#12162B" : "#FFFFFF";
        String sub = UI.light ? "#5F6885" : "#8E97B4";
        return "<html><head><meta name='viewport' content='width=device-width,initial-scale=1'></head>"
                // user-select:none + unselectable='on' stop long-press "copy" on this page in every WebView version.
                + "<body style='margin:0;background:" + bg + ";color:" + fg + ";font-family:sans-serif;text-align:center;padding:28vh 24px 0;-webkit-user-select:none;user-select:none' unselectable='on' oncontextmenu='return false' onselectstart='return false'>"
                + "<h2>Unable to load this page</h2>"
                + "<p style='color:" + sub + "'>Please check your connection and try again.</p>"
                + "<button onclick='App.retry()' style='margin-top:20px;padding:14px 36px;border:0;border-radius:30px;background:#8C93FF;color:#000;font-weight:bold;font-size:16px'>Retry</button>"
                + (srvUrls != null && srvUrls.length > 1
                ? "<button onclick='App.next()' style='margin:20px 0 0 10px;padding:14px 26px;border:1px solid #8C93FF;border-radius:30px;background:transparent;color:#8C93FF;font-weight:bold;font-size:16px'>Try another server</button>"
                : "")
                + "</body></html>";
    }

    // Social media links are blocked -> your own social links open instead
    boolean handleUrl(String url, boolean mainFrame) {
        if (!mainFrame) return false; // iframes / embeds (e.g. video players) keep working
        String red = Guard.redirect(url);
        if (red != null) {
            if (red.equals(Guard.BLOCK)) {
                Toaster.show(this, "YouTube links are blocked here", Toaster.INFO);
            } else {
                Guard.openOfficial(this, red);
            }
            return true;
        }
        if (url.startsWith("http://") || url.startsWith("https://") || url.startsWith("file:")
                || url.startsWith("about:") || url.startsWith("javascript:")
                || url.startsWith("blob:") || url.startsWith("data:")) {
            return false;
        }
        try {
            Intent i;
            if (url.startsWith("intent:")) i = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
            else i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(i);
        } catch (Exception e) {
            // no app found
        }
        return true;
    }

    void hideCustom() {
        if (customView == null) return;
        full.removeView(customView);
        full.setVisibility(View.GONE);
        main.setVisibility(View.VISIBLE);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        UI.theme(this);
        if (customCb != null) customCb.onCustomViewHidden();
        customView = null;
        customCb = null;
    }

    void startDownload(String url, String ua, String cd, String mime) {
        if (!url.startsWith("http")) {
            Toaster.show(this, "This download is not supported", Toaster.ERR);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && Build.VERSION.SDK_INT < 29
                && checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") != PackageManager.PERMISSION_GRANTED) {
            pUrl = url;
            pUa = ua;
            pCd = cd;
            pMime = mime;
            requestPermissions(new String[]{"android.permission.WRITE_EXTERNAL_STORAGE"}, 7);
            return;
        }
        try {
            String fn = URLUtil.guessFileName(url, cd, mime);
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
            if (mime != null) r.setMimeType(mime);
            if (ua != null) r.addRequestHeader("User-Agent", ua);
            String ck = CookieManager.getInstance().getCookie(url);
            if (ck != null) r.addRequestHeader("Cookie", ck);
            r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fn);
            DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            dm.enqueue(r);
            Toaster.show(this, "Download started: " + fn, Toaster.OK);
        } catch (Exception e) {
            Toaster.show(this, "Download failed", Toaster.ERR);
        }
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
        super.onRequestPermissionsResult(req, perms, res);
        if (req == 7 && res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED && pUrl != null) {
            startDownload(pUrl, pUa, pCd, pMime);
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req == 101) {
            if (fileCb != null) {
                fileCb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
                fileCb = null;
            }
        } else {
            super.onActivityResult(req, res, data);
        }
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    @Override
    public void onBackPressed() {
        if (customView != null) {
            hideCustom();
        } else if (web.canGoBack()) {
            web.goBack();
        } else {
            finish();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        web.onPause();
        NetWatch.unwatch(this, netCb);
        netCb = null;
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
        if (!NetWatch.online(this)) {
            NoInternetActivity.show(this);
            return;
        }
        if (showingError) reloadPage();
        netCb = NetWatch.watch(this, new Runnable() {
            public void run() {
                NoInternetActivity.show(WebAppActivity.this);
            }
        }, null);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (pulse != null) pulse.cancel();
        web.destroy();
    }
}
