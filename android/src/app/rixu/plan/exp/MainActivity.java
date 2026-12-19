package app.rixu.plan.exp;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.ComponentName;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.PowerManager;
import android.provider.Settings;
import android.net.Uri;
import android.os.Build;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.FrameLayout;
import android.util.Base64;
import android.webkit.CookieManager;
import android.webkit.JsPromptResult;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.JsResult;
import android.app.AlertDialog;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Iterator;

import java.io.OutputStream;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    public static MainActivity instance;
    private static final int REQ_FILE = 4101;
    private static final int REQ_CREATE = 4102;
    private static final int REQ_NOTIF = 4103;

    private WebView webView;
    private FrameLayout root;
    private ValueCallback<Uri[]> fileCallback;
    private byte[] pendingExportBytes;
    private int notifySeq = 3000;

    private SharedPreferences prefs() {
        return getSharedPreferences("rixu_native", MODE_PRIVATE);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        instance = this;
        Notifier.ensureChannel(this);
        // 3.6.2：闹钟要响先得有通知权限，进应用就申请（系统只弹一次授权框）
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
        }
        // 打开应用时恢复全部闹钟登记（系统清理/更新后自愈）
        AlarmScheduler.rescheduleAll(this);
        setupEdgeToEdge();
        handleIntent(getIntent());

        webView = new WebView(this);
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        if (android.os.Build.VERSION.SDK_INT >= 23) s.setOffscreenPreRaster(true);
        CookieManager.getInstance().setAcceptCookie(true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri url = request.getUrl();
                String scheme = url == null ? "" : url.getScheme();
                if ("file".equals(scheme) || "about".equals(scheme)
                        || "data".equals(scheme) || "blob".equals(scheme)) {
                    return false;
                }
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, url));
                } catch (Exception ignored) {
                }
                return true;
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                try {
                    Intent intent = params.createIntent();
                    startActivityForResult(intent, REQ_FILE);
                } catch (Exception e) {
                    fileCallback = null;
                    callback.onReceiveValue(null);
                }
                return true;
            }

            @Override
            public boolean onJsConfirm(WebView view, String url, String message, JsResult result) {
                new AlertDialog.Builder(MainActivity.this)
                        .setMessage(message)
                        .setPositiveButton("确定", (d, w) -> result.confirm())
                        .setNegativeButton("取消", (d, w) -> result.cancel())
                        .setOnCancelListener(d -> result.cancel())
                        .show();
                return true;
            }

            @Override
            public boolean onJsAlert(WebView view, String url, String message, JsResult result) {
                new AlertDialog.Builder(MainActivity.this)
                        .setMessage(message)
                        .setPositiveButton("好", (d, w) -> result.confirm())
                        .setOnCancelListener(d -> result.confirm())
                        .show();
                return true;
            }

            @Override
            public boolean onJsPrompt(WebView view, String url, String message,
                                      String defaultValue, JsPromptResult result) {
                if (message != null && message.startsWith("rixu.")) {
                    String ret = handleBridge(message, defaultValue == null ? "" : defaultValue);
                    result.confirm(ret);
                    return true;
                }
                return super.onJsPrompt(view, url, message, defaultValue, result);
            }
        });

        webView.setBackgroundColor(Color.parseColor("#eef6f1"));
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#eef6f1"));
        root.addView(webView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        // 安全区：系统栏/刘海/键盘高度转为根布局内边距，页面不再被黑边或状态栏压住
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int left, top, right, bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                android.graphics.Insets ime = insets.getInsets(WindowInsets.Type.ime());
                left = bars.left; top = bars.top; right = bars.right;
                bottom = Math.max(bars.bottom, ime.bottom);
            } else {
                left = insets.getSystemWindowInsetLeft();
                top = insets.getSystemWindowInsetTop();
                right = insets.getSystemWindowInsetRight();
                bottom = insets.getSystemWindowInsetBottom();
            }
            v.setPadding(left, top, right, bottom);
            return WindowInsets.CONSUMED;
        });
        setContentView(root);
        applyBarAppearance(true);
        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
        if (webView != null) {
            webView.evaluateJavascript("try{nativePull()}catch(e){}", null);
        }
    }

    private void handleIntent(Intent intent) {
        if (intent == null) return;
        if (intent.getBooleanExtra("alarmstop", false)) AlarmService.stopRinging(this);
        String pending = null;
        if (Intent.ACTION_SEND.equals(intent.getAction())) {
            String text = intent.getStringExtra(Intent.EXTRA_TEXT);
            if (text != null && !text.isEmpty()) pending = "share:" + text;
        } else if (intent.hasExtra("open")) {
            String open = intent.getStringExtra("open");
            if (open != null && !open.isEmpty()) pending = open;
        } else if (intent.getBooleanExtra("quick", false)) {
            pending = "quick";
        }
        if (pending != null) {
            prefs().edit().putString("pending", pending).apply();
        }
    }

    private String handleBridge(String cmd, String payload) {
        try {
            switch (cmd) {
                case "rixu.status":
                    return status();
                case "rixu.permission":
                    if (Build.VERSION.SDK_INT >= 33
                            && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                            != PackageManager.PERMISSION_GRANTED) {
                        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
                    }
                    return "";
                case "rixu.notify":
                    Notifier.show(this, notifySeq++, "日序", payload, null);
                    return "";
                case "rixu.alarm":
                    return alarm(payload);
                case "rixu.widget":
                    prefs().edit().putString("widgetCount", payload).apply();
                    return "";
                case "rixu.countwidget":
                    prefs().edit().putString("countWidget", payload).apply();
                    CountWidget.refreshAll(this);
                    return "ok";
                case "rixu.pull": {
                    String pending = prefs().getString("pending", "");
                    if (pending != null && !pending.isEmpty()) {
                        prefs().edit().remove("pending").apply();
                        return pending;
                    }
                    return "";
                }
                case "rixu.aifetch":
                    aiFetch(payload);
                    return "";
                case "rixu.focus":
                    Notifier.focusFromJson(this, payload);
                    return "";
                case "rixu.icon":
                    return switchIcon(payload);
                case "rixu.shortcuticon":
                    return pinShortcutIcon(payload);
                case "rixu.alarmstatus":
                    return alarmStatus();
                case "rixu.alarmtest":
                    return alarmTest(payload);
                case "rixu.fluidstatus":
                    return fluidStatus();
                case "rixu.fluidsettings":
                    openFluidSettings();
                    return "";
                case "rixu.fluidtest":
                    Notifier.showFocus(this, "running", "流体云测试",
                            System.currentTimeMillis() + 5 * 60000, 300, 300);
                    return "ok";
                case "rixu.calstatus":
                    return CalendarSync.status(this);
                case "rixu.calperm":
                    requestPermissions(new String[]{Manifest.permission.READ_CALENDAR,
                            Manifest.permission.WRITE_CALENDAR}, 4104);
                    return "";
                case "rixu.calsync":
                    return String.valueOf(CalendarSync.sync(this, payload));
                case "rixu.calread":
                    return CalendarSync.read(this);
                case "rixu.calexport":
                    return CalendarSync.readExport(this);
                case "rixu.autostart":
                    openAutostartSettings();
                    return "";
                case "rixu.alarmstop":
                    AlarmService.stopRinging(this);
                    return "ok";
                case "rixu.exactalarm":
                    openExactAlarmSettings();
                    return "";
                case "rixu.battery":
                    openBatterySettings();
                    return "";
                case "rixu.alarmsound":
                    prefs().edit().putBoolean("alarmSound", "1".equals(payload)).apply();
                    if (!"1".equals(payload)) AlarmService.stopRinging(this);
                    return "ok";
                case "rixu.alarmvibrate":
                    prefs().edit().putBoolean("alarmVibrate", "1".equals(payload)).apply();
                    return "ok";
                case "rixu.alarmfull":
                    prefs().edit().putBoolean("alarmFull", "1".equals(payload)).apply();
                    if ("1".equals(payload)) openFullScreenSettings();
                    return "";
                case "rixu.themebar":
                    themeBar(payload);
                    return "";
                case "rixu.back":
                    moveTaskToBack(true);
                    return "";
                case "rixu.vaultget":
                    return vaultGet();
                case "rixu.vaultset":
                    return vaultSet(payload);
                case "rixu.vaultclear":
                    vaultClear();
                    return "ok";
                default:
                    if (cmd.startsWith("rixu.")) {
                        exportFile(cmd.substring("rixu.".length()), payload);
                    }
                    return "";
            }
        } catch (Exception e) {
            return "";
        }
    }

    // ---- AI 密钥系统密钥库（Android Keystore）----
    // AES-256-GCM 密钥生成于 Keystore 且不可导出；密文+IV+绑定域名存私有 prefs。
    // allowBackup=false，密文不进系统备份；换机/卸载后密钥不可恢复（设计如此）。
    private static final String VAULT_ALIAS = "rixu_ai_vault";

    private SecretKey vaultKey() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(VAULT_ALIAS)) {
            return ((KeyStore.SecretKeyEntry) ks.getEntry(VAULT_ALIAS, null)).getSecretKey();
        }
        KeyGenerator gen = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(VAULT_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build());
        return gen.generateKey();
    }

    private String vaultSet(String payload) {
        try {
            JSONObject req = new JSONObject(payload);
            String secret = req.optString("secret", "");
            String host = req.optString("host", "");
            if (secret.isEmpty()) { vaultClear(); return "ok"; }
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, vaultKey());
            byte[] iv = cipher.getIV();
            byte[] ct = cipher.doFinal(secret.getBytes(StandardCharsets.UTF_8));
            prefs().edit()
                    .putString("vaultIv", Base64.encodeToString(iv, Base64.NO_WRAP))
                    .putString("vaultCt", Base64.encodeToString(ct, Base64.NO_WRAP))
                    .putString("vaultHost", host)
                    .apply();
            return "ok";
        } catch (Exception e) {
            return "";
        }
    }

    private String vaultGet() {
        try {
            String iv64 = prefs().getString("vaultIv", "");
            String ct64 = prefs().getString("vaultCt", "");
            String host = prefs().getString("vaultHost", "");
            if (iv64 == null || iv64.isEmpty() || ct64 == null || ct64.isEmpty()) {
                return new JSONObject().put("ok", true).put("backend", "keystore")
                        .put("secret", "").put("host", "").toString();
            }
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, vaultKey(),
                    new GCMParameterSpec(128, Base64.decode(iv64, Base64.NO_WRAP)));
            String secret = new String(cipher.doFinal(
                    Base64.decode(ct64, Base64.NO_WRAP)), StandardCharsets.UTF_8);
            return new JSONObject().put("ok", true).put("backend", "keystore")
                    .put("secret", secret).put("host", host == null ? "" : host).toString();
        } catch (Exception e) {
            // 密钥失效（如锁屏凭据变更）：清掉不可解的密文，让用户重新填写，不回退明文
            vaultClear();
            try {
                return new JSONObject().put("ok", true).put("backend", "keystore")
                        .put("secret", "").put("host", "").toString();
            } catch (Exception ignored) { return ""; }
        }
    }

    private void vaultClear() {
        prefs().edit().remove("vaultIv").remove("vaultCt").remove("vaultHost").apply();
    }

    // 沉浸式：透明状态栏/导航栏，内容延伸到系统栏后方，颜色跟随页面主题
    private void setupEdgeToEdge() {
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 29) {
            w.setStatusBarContrastEnforced(false);
            w.setNavigationBarContrastEnforced(false);
        }
        if (Build.VERSION.SDK_INT >= 30) {
            w.setDecorFitsSystemWindows(false);
        } else {
            w.getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
    }

    private void applyBarAppearance(boolean light) {
        Window w = getWindow();
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = w.getInsetsController();
            if (c != null) {
                int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                c.setSystemBarsAppearance(light ? mask : 0, mask);
            }
        } else {
            int flags = w.getDecorView().getSystemUiVisibility();
            if (light) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= 27) flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            } else {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= 27) flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            w.getDecorView().setSystemUiVisibility(flags);
        }
    }

    // 页面主题变化时同步：根背景（状态栏/导航栏区域）与系统栏图标明暗
    private void themeBar(String payload) {
        String[] parts = payload.split("\\|", 2);
        try {
            int color = Color.parseColor(parts[0].trim());
            if (root != null) root.setBackgroundColor(color);
            if (webView != null) webView.setBackgroundColor(color);
            getWindow().getDecorView().setBackgroundColor(color);
        } catch (Exception ignored) {
        }
        applyBarAppearance(parts.length < 2 || !"dark".equals(parts[1].trim()));
    }

    private String status() {
        Notifier.ensureChannel(this);
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return "blocked";
        }
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null || !nm.areNotificationsEnabled()) return "blocked";
        NotificationChannel ch = nm.getNotificationChannel(Notifier.CH_TASKS);
        if (ch != null && ch.getImportance() == NotificationManager.IMPORTANCE_NONE) {
            return "channel";
        }
        return "ok";
    }

    private String alarm(String payload) {
        // slot|epochMillis|open:t:<id> or open:h:<id> or open:c:<id>|title
        String[] parts = payload.split("\\|", 4);
        if (parts.length < 2) return "";
        int slot = Integer.parseInt(parts[0].trim());
        long epoch = Long.parseLong(parts[1].trim());
        String open = parts.length > 2 ? parts[2] : "";
        String title = parts.length > 3 ? parts[3] : "";
        if (epoch == 0) AlarmScheduler.cancel(this, slot);
        else AlarmScheduler.schedule(this, slot, epoch, open, title);
        return "ok";
    }

    // 自检：payload=秒数。0=立即试响；60=1 分钟后测试闹钟（slot 999）
    private String alarmTest(String payload) {
        long sec = 60;
        try { sec = Long.parseLong(payload.trim()); } catch (Exception ignored) {}
        if (sec <= 0) {
            AlarmService.ring(this, 999, "", "日序闹钟自检：听到铃声说明响铃链路正常");
        } else {
            AlarmScheduler.schedule(this, 999, System.currentTimeMillis() + sec * 1000,
                    "", "日序闹钟自检：1 分钟测试到点");
        }
        return "ok";
    }

    // AI 原生通道：页面 fetch 跨域失败时由宿主代发（仅用户自填的 BYOK 地址，https/本机）
    private void aiFetch(String payload) {
        new Thread(() -> {
            String id = "";
            String out;
            try {
                JSONObject req = new JSONObject(payload);
                id = req.optString("id");
                String url = req.optString("url");
                String method = req.optString("method", "GET");
                String body = req.optString("body", "");
                URL u = new URL(url);
                boolean local = "127.0.0.1".equals(u.getHost()) || "localhost".equals(u.getHost());
                if (!"https".equals(u.getProtocol()) && !(local && "http".equals(u.getProtocol()))) {
                    throw new IllegalArgumentException("只允许 https 或本机地址");
                }
                HttpURLConnection conn = (HttpURLConnection) u.openConnection();
                conn.setRequestMethod(method);
                conn.setConnectTimeout(20000);
                conn.setReadTimeout(60000);
                conn.setInstanceFollowRedirects(true);
                JSONObject headers = req.optJSONObject("headers");
                if (headers != null) {
                    Iterator<String> keys = headers.keys();
                    while (keys.hasNext()) {
                        String k = keys.next();
                        if ("Authorization".equalsIgnoreCase(k) || "Content-Type".equalsIgnoreCase(k)) {
                            conn.setRequestProperty(k, headers.optString(k));
                        }
                    }
                }
                if (!body.isEmpty()) {
                    conn.setDoOutput(true);
                    try (OutputStream os = conn.getOutputStream()) {
                        os.write(body.getBytes(StandardCharsets.UTF_8));
                    }
                }
                int status = conn.getResponseCode();
                InputStream in = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
                StringBuilder sb = new StringBuilder();
                if (in != null) {
                    try (BufferedReader br = new BufferedReader(
                            new InputStreamReader(in, StandardCharsets.UTF_8))) {
                        char[] buf = new char[8192];
                        int n;
                        while ((n = br.read(buf)) > 0 && sb.length() < 2000000) sb.append(buf, 0, n);
                    }
                }
                out = new JSONObject().put("id", id).put("status", status)
                        .put("body", sb.toString()).toString();
            } catch (Exception e) {
                try {
                    out = new JSONObject().put("id", id)
                            .put("error", String.valueOf(e.getMessage())).toString();
                } catch (Exception ignored) {
                    out = "{\"id\":\"" + id + "\",\"error\":\"unknown\"}";
                }
            }
            final String js = "try{window.__aiFetchCb&&window.__aiFetchCb("
                    + JSONObject.quote(id) + "," + JSONObject.quote(out) + ")}catch(e){}";
            runOnUiThread(() -> {
                if (webView != null) webView.evaluateJavascript(js, null);
            });
        }).start();
    }

    private void exportFile(String fmt, String payload) {
        String name;
        String mime;
        byte[] bytes;
        switch (fmt) {
            case "export":
            case "json":
                name = "日序备份.json"; mime = "application/json";
                bytes = payload.getBytes(StandardCharsets.UTF_8); break;
            case "md":
                name = "日序日记.md"; mime = "text/markdown";
                bytes = payload.getBytes(StandardCharsets.UTF_8); break;
            case "text":
            case "txt":
                name = "日序.txt"; mime = "text/plain";
                bytes = payload.getBytes(StandardCharsets.UTF_8); break;
            case "ics":
            case "calendar":
                name = "日序提醒.ics"; mime = "text/calendar";
                bytes = payload.getBytes(StandardCharsets.UTF_8); break;
            case "png":
                name = "日序.png"; mime = "image/png";
                bytes = Base64.decode(payload, Base64.DEFAULT); break;
            case "jpg":
            case "jpeg":
                name = "日序.jpg"; mime = "image/jpeg";
                bytes = Base64.decode(payload, Base64.DEFAULT); break;
            case "webp":
                name = "日序.webp"; mime = "image/webp";
                bytes = Base64.decode(payload, Base64.DEFAULT); break;
            case "bmp":
                name = "日序.bmp"; mime = "image/bmp";
                bytes = Base64.decode(payload, Base64.DEFAULT); break;
            default:
                name = "日序." + fmt; mime = "application/octet-stream";
                bytes = payload.getBytes(StandardCharsets.UTF_8); break;
        }
        pendingExportBytes = bytes;
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(mime);
        intent.putExtra(Intent.EXTRA_TITLE, name);
        try {
            startActivityForResult(intent, REQ_CREATE);
        } catch (Exception e) {
            pendingExportBytes = null;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_FILE) {
            Uri[] uris = null;
            if (resultCode == RESULT_OK && data != null) {
                uris = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
            }
            if (fileCallback != null) {
                fileCallback.onReceiveValue(uris);
                fileCallback = null;
            }
        } else if (requestCode == REQ_CREATE) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null
                    && pendingExportBytes != null) {
                try (OutputStream out = getContentResolver().openOutputStream(data.getData())) {
                    if (out != null) out.write(pendingExportBytes);
                } catch (Exception ignored) {
                }
            }
            pendingExportBytes = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null) {
            webView.evaluateJavascript("try{androidBack()}catch(e){}", null);
        }
    }

    @Override
    protected void onPause() {
        if (webView != null) webView.onPause();
        CookieManager.getInstance().flush();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) webView.onResume();
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    // ---- 系统闹钟：精确闹钟 + 状态 + 设置引导 ----
    // 流体云 / Live Updates 诊断：系统版本、提升权限、渠道重要性
    private String fluidStatus() {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            JSONObject o = new JSONObject();
            o.put("sdk", Build.VERSION.SDK_INT);
            o.put("notif", nm != null && nm.areNotificationsEnabled());
            boolean can = false;
            if (Build.VERSION.SDK_INT >= 36 && nm != null) {
                try { can = nm.canPostPromotedNotifications(); } catch (Exception ignored) {}
            }
            o.put("canPromoted", can);
            NotificationChannel ch = nm == null ? null : nm.getNotificationChannel(Notifier.CH_FOCUS2);
            o.put("channel", ch == null ? -1 : ch.getImportance());
            o.put("manufacturer", Build.MANUFACTURER == null ? "" : Build.MANUFACTURER);
            return o.toString();
        } catch (Exception e) { return "{}"; }
    }
    private void openFluidSettings() {
        // Android 16 实时活动/提升通知设置页；ColorOS 不支持时退到应用通知设置
        try {
            Intent i = new Intent("android.settings.APP_NOTIFICATION_PROMOTION_SETTINGS");
            i.putExtra("android.provider.extra.APP_PACKAGE", getPackageName());
            startActivity(i);
            return;
        } catch (Exception ignored) {}
        try {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
            startActivity(i);
        } catch (Exception ignored) {}
    }
    private String alarmStatus() {
        try {
            AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            android.media.AudioManager audio =
                    (android.media.AudioManager) getSystemService(Context.AUDIO_SERVICE);
            JSONObject o = new JSONObject();
            o.put("exact", Build.VERSION.SDK_INT < 31 || (am != null && am.canScheduleExactAlarms()));
            o.put("notif", nm != null && nm.areNotificationsEnabled());
            o.put("battery", pm != null && pm.isIgnoringBatteryOptimizations(getPackageName()));
            o.put("fullscreen", Build.VERSION.SDK_INT < 34 || (nm != null && nm.canUseFullScreenIntent()));
            long[] reg = AlarmScheduler.registeredInfo(this);
            o.put("registered", reg[0]);
            o.put("next", reg[1]);
            NotificationChannel ch = nm == null ? null : nm.getNotificationChannel(Notifier.CH_ALARM2);
            o.put("channel", ch == null ? -1 : ch.getImportance());
            if (audio != null) {
                o.put("alarmVol", audio.getStreamVolume(android.media.AudioManager.STREAM_ALARM));
                o.put("alarmVolMax", audio.getStreamMaxVolume(android.media.AudioManager.STREAM_ALARM));
            }
            o.put("sound", prefs().getBoolean("alarmSound", true));
            o.put("vibrate", prefs().getBoolean("alarmVibrate", true));
            o.put("dnd", nm == null ? 0 : nm.getCurrentInterruptionFilter());
            return o.toString();
        } catch (Exception e) { return "{}"; }
    }
    private void openExactAlarmSettings() {
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:" + getPackageName())));
            }
        } catch (Exception e) {
            try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName()))); } catch (Exception ignored) {}
        }
    }
    // ColorOS 等国产系统自启动管理（被杀后闹钟/开机恢复的前提），找不到入口退应用详情
    private void openAutostartSettings() {
        String[][] tries = {
            {"com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"},
            {"com.oplus.safecenter", "com.oplus.safecenter.permission.startup.StartupAppListActivity"},
            {"com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"},
            {"com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"},
            {"com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"},
        };
        for (String[] t : tries) {
            try {
                Intent i = new Intent();
                i.setComponent(new ComponentName(t[0], t[1]));
                startActivity(i);
                return;
            } catch (Exception ignored) {}
        }
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName())));
        } catch (Exception ignored) {}
    }
    private void openBatterySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
            try { startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); }
            catch (Exception ignored) {}
        }
    }
    private void openFullScreenSettings() {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 34 && nm != null && !nm.canUseFullScreenIntent()) {
                startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                        Uri.parse("package:" + getPackageName())));
            }
        } catch (Exception ignored) {}
    }
    // ---- 桌面图标预设切换（activity-alias）----
    private String switchIcon(String name) {
        String[][] map = {{"dawn", "IconDawn"}, {"star", "IconStar"}, {"paper", "IconPaper"},
                {"eng", "IconEng"}, {"mint", "IconMint"}};
        String target = null;
        for (String[] e : map) if (e[0].equals(name)) target = e[1];
        if (target == null) return "";
        PackageManager pm = getPackageManager();
        for (String[] e : map) {
            pm.setComponentEnabledSetting(new ComponentName(this, getPackageName() + "." + e[1]),
                    e[1].equals(target) ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                            : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP);
        }
        prefs().edit().putString("iconPreset", name).apply();
        return "ok";
    }
    // ---- 上传图建桌面快捷方式（自定义图标）----
    private String pinShortcutIcon(String dataUrl) {
        try {
            if (Build.VERSION.SDK_INT < 26) return "";
            ShortcutManager sm = getSystemService(ShortcutManager.class);
            if (sm == null || !sm.isRequestPinShortcutSupported()) return "";
            String b64 = dataUrl.contains(",") ? dataUrl.substring(dataUrl.indexOf(',') + 1) : dataUrl;
            byte[] bytes = Base64.decode(b64, Base64.DEFAULT);
            android.graphics.Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            if (bmp == null) return "";
            Intent launch = new Intent(this, MainActivity.class);
            launch.setAction(Intent.ACTION_MAIN);
            ShortcutInfo info = new ShortcutInfo.Builder(this, "rixu-custom-icon")
                    .setShortLabel("日序").setLongLabel("日序")
                    .setIcon(Icon.createWithBitmap(bmp)).setIntent(launch).build();
            return sm.requestPinShortcut(info, null) ? "ok" : "";
        } catch (Exception e) { return ""; }
    }
    public void applyPendingNow() {
        runOnUiThread(() -> {
            if (webView != null) {
                for (int i = 0; i < 6; i++) webView.evaluateJavascript("try{nativePull()}catch(e){}", null);
            }
        });
    }
}
