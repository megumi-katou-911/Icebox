package com.feng.icebox;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintJob;
import android.print.PrintManager;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.JsResult;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import org.json.JSONObject;

/**
 * 冰盒存物 — offline WebView wrapper.
 *
 * The single HTML page is served from assets through a virtual https origin
 * (app.local), so localStorage behaves like a normal secure origin while the
 * app remains completely offline.
 *
 * Native integrations:
 *  - file picker for the position-photo <input type="file">
 *  - PrintManager bridge for exporting the A4 record sheets as PDF
 *  - hardware back button closes a web dialog first
 */
public class MainActivity extends Activity {

    private static final String HOST = "app.local";
    private static final String START_URL = "https://" + HOST + "/index.html?v=21";
    private static final String DEFAULT_JOB_NAME = "ICEBOX";
    private static final String PAGE_BG = "#F6F4EB";
    private static final int REQUEST_FILE_CHOOSER = 4107;
    private static final int REQUEST_CAMERA_PERMISSION = 4108;

    private FrameLayout root;
    private WebView web;
    private WebView printView;
    private ValueCallback<Uri[]> pendingFileCallback;
    private Uri cameraCaptureUri;
    private PermissionRequest pendingPermissionRequest;
    private boolean fallbackUsed = false;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int background = Color.parseColor(PAGE_BG);
        getWindow().setStatusBarColor(background);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            getWindow().getDecorView().setSystemUiVisibility(
                    getWindow().getDecorView().getSystemUiVisibility()
                            | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getWindow().setNavigationBarColor(background);
            getWindow().getDecorView().setSystemUiVisibility(
                    getWindow().getDecorView().getSystemUiVisibility()
                            | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        } else {
            getWindow().setNavigationBarColor(Color.parseColor("#1E4433"));
        }

        root = new FrameLayout(this);
        root.setBackgroundColor(background);

        web = new WebView(this);
        web.clearCache(true);
        web.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        web.setBackgroundColor(background);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);

        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(false);
        // Needed so the URI returned by the system photo picker can be read by
        // the web input. No broad storage permission is requested.
        settings.setAllowContentAccess(true);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setTextZoom(100);
        settings.setDefaultTextEncodingName("utf-8");
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        settings.setMediaPlaybackRequiresUserGesture(false);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (uri != null && HOST.equals(uri.getHost())) {
                    String path = uri.getPath();
                    return serveAsset(path == null ? "/index.html" : path);
                }
                return null;
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handleUrl(request == null ? null : request.getUrl());
            }

            @SuppressWarnings("deprecation")
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleUrl(Uri.parse(url));
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request != null && request.isForMainFrame() && !fallbackUsed) {
                    fallbackUsed = true;
                    loadInlineFallback();
                }
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                if (pendingFileCallback != null) {
                    pendingFileCallback.onReceiveValue(null);
                }
                pendingFileCallback = callback;

                if (params != null && params.isCaptureEnabled()) {
                    try {
                        File captureFile = CameraFileProvider.fileFor(MainActivity.this);
                        if (!captureFile.exists()) captureFile.createNewFile();
                        cameraCaptureUri = CameraFileProvider.uriFor(MainActivity.this);
                        Intent camera = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                        camera.putExtra(MediaStore.EXTRA_OUTPUT, cameraCaptureUri);
                        camera.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                        startActivityForResult(camera, REQUEST_FILE_CHOOSER);
                        return true;
                    } catch (Exception cameraError) {
                        cameraCaptureUri = null;
                    }
                }

                String[] acceptTypes = params != null ? params.getAcceptTypes() : null;
                boolean imageOnly = acceptTypes != null && acceptTypes.length > 0;
                if (imageOnly) {
                    for (String accept : acceptTypes) {
                        if (accept == null || accept.trim().isEmpty() || accept.startsWith(".") || !accept.startsWith("image/")) {
                            imageOnly = false;
                            break;
                        }
                    }
                }
                Intent content;
                if (imageOnly) {
                    content = new Intent(Intent.ACTION_GET_CONTENT);
                    content.setType("image/*");
                } else {
                    content = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    content.setType("*/*");
                    if (acceptTypes != null && acceptTypes.length > 0) {
                        content.putExtra(Intent.EXTRA_MIME_TYPES, acceptTypes);
                    }
                }
                content.addCategory(Intent.CATEGORY_OPENABLE);
                content.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                Intent chooser = Intent.createChooser(content, "选择文件");
                try {
                    startActivityForResult(chooser, REQUEST_FILE_CHOOSER);
                    return true;
                } catch (Exception e) {
                    pendingFileCallback = null;
                    if (callback != null) callback.onReceiveValue(null);
                    toastText("找不到可用的图片选择器");
                    return false;
                }
            }

            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                            request.grant(request.getResources());
                        } else {
                            pendingPermissionRequest = request;
                            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA_PERMISSION);
                        }
                    }
                });
            }

            @Override
            public boolean onJsAlert(WebView view, String url, String message, final JsResult result) {
                new AlertDialog.Builder(MainActivity.this)
                        .setMessage(message)
                        .setPositiveButton("好", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                result.confirm();
                            }
                        })
                        .setOnCancelListener(new DialogInterface.OnCancelListener() {
                            @Override
                            public void onCancel(DialogInterface dialog) {
                                result.cancel();
                            }
                        })
                        .show();
                return true;
            }
        });

        web.addJavascriptInterface(new Bridge(), "AndroidBridge");
        root.addView(web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
        web.loadUrl(START_URL);
    }

    private boolean handleUrl(Uri uri) {
        if (uri == null) return false;
        if (HOST.equals(uri.getHost())) return false;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception ignored) {
            // No browser installed.
        }
        return true;
    }

    /* ================= Web <-> native bridge ================= */
    public class Bridge {
        /** Receive a standalone A4 print document and open the system print UI. */
        @JavascriptInterface
        public void printHtml(final String html, final String jobName) {
            if (html == null || html.length() == 0) return;
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    startPrint(html, jobName);
                }
            });
        }

        @JavascriptInterface
        public void toast(final String message) {
            if (message == null) return;
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show();
                }
            });
        }

        /**
         * Minimal HTTPS bridge for DeepSeek Chat Completions.
         * JavaScript bridge methods run on a WebView background thread, so this
         * blocking request does not run on the UI thread. CORS does not apply.
         */
        @JavascriptInterface
        public String deepSeekChat(String apiKey, String requestBody) {
            JSONObject result = new JSONObject();
            HttpURLConnection connection = null;
            try {
                if (apiKey == null || apiKey.trim().length() == 0) {
                    result.put("ok", false);
                    result.put("status", 0);
                    result.put("body", "missing api key");
                    return result.toString();
                }
                URL url = new URL("https://api.deepseek.com/chat/completions");
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(60000);
                connection.setReadTimeout(60000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                connection.setRequestProperty("Authorization", "Bearer " + apiKey.trim());

                byte[] input = (requestBody == null ? "{}" : requestBody)
                        .getBytes(StandardCharsets.UTF_8);
                connection.setFixedLengthStreamingMode(input.length);
                try (OutputStream os = connection.getOutputStream()) {
                    os.write(input);
                    os.flush();
                }

                int status = connection.getResponseCode();
                InputStream responseStream = status >= 400
                        ? connection.getErrorStream()
                        : connection.getInputStream();
                String responseBody = readResponse(responseStream);
                result.put("ok", status >= 200 && status < 300);
                result.put("status", status);
                result.put("body", responseBody);
            } catch (Exception error) {
                try {
                    result.put("ok", false);
                    result.put("status", 0);
                    result.put("body", error.getMessage() == null ? error.toString() : error.getMessage());
                } catch (Exception ignored) {
                    return "{\"ok\":false,\"status\":0,\"body\":\"network error\"}";
                }
            } finally {
                if (connection != null) connection.disconnect();
            }
            return result.toString();
        }
    }

    private static String readResponse(InputStream stream) throws IOException {
        if (stream == null) return "";
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) builder.append(line);
        }
        return builder.toString();
    }

    /* ================= System print / save as PDF ================= */
    private void startPrint(String html, String requestedName) {
        final String jobName = requestedName == null || requestedName.trim().length() == 0
                ? DEFAULT_JOB_NAME : requestedName.trim();
        try {
            if (printView != null) {
                root.removeView(printView);
                printView.destroy();
                printView = null;
            }

            final WebView pv = new WebView(this);
            WebSettings printSettings = pv.getSettings();
            printSettings.setJavaScriptEnabled(false);
            printSettings.setAllowFileAccess(false);
            printSettings.setAllowContentAccess(false);
            printSettings.setBlockNetworkLoads(true);
            printSettings.setDomStorageEnabled(false);
            printSettings.setSupportZoom(false);
            printSettings.setBuiltInZoomControls(false);
            pv.setBackgroundColor(Color.WHITE);
            pv.setWebViewClient(new WebViewClient() {
                private boolean launched = false;

                @Override
                public void onPageFinished(WebView view, String url) {
                    if (launched) return;
                    launched = true;
                    view.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            startPrintJob(view, jobName);
                        }
                    }, 180);
                }
            });

            // The print WebView is laid out normally behind the main page.
            // It is never visible to the user, but PrintDocumentAdapter needs
            // a live, laid-out WebView.
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            printView = pv;
            root.addView(printView, 0, lp);
            pv.loadDataWithBaseURL(null, html, "text/html", "utf-8", null);
        } catch (Exception e) {
            toastText("无法准备打印：" + e.getMessage());
        }
    }

    private void startPrintJob(WebView view, String jobName) {
        try {
            PrintManager manager = (PrintManager) getSystemService(Context.PRINT_SERVICE);
            if (manager == null) {
                toastText("此设备没有系统打印服务，无法导出 PDF");
                return;
            }
            PrintDocumentAdapter adapter = view.createPrintDocumentAdapter(jobName);
            PrintAttributes attributes = new PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .build();
            PrintJob job = manager.print(jobName, adapter, attributes);
            if (job == null) {
                toastText("系统打印服务未响应");
            } else {
                toastText("请在系统打印界面选择「保存为 PDF」");
            }
        } catch (Exception e) {
            toastText("打印失败：" + e.getMessage());
        }
    }

    private void toastText(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    /* ================= Local asset serving ================= */
    private WebResourceResponse serveAsset(String path) {
        String name = path.startsWith("/") ? path.substring(1) : path;
        if (name.length() == 0) name = "index.html";
        try {
            InputStream in = getAssets().open("www/" + name);
            return new WebResourceResponse(mimeOf(name), "utf-8", in);
        } catch (IOException e) {
            return new WebResourceResponse("text/plain", "utf-8",
                    new ByteArrayInputStream(("404 Not Found: " + name).getBytes()));
        }
    }

    private static String mimeOf(String name) {
        if (name.endsWith(".html") || name.endsWith(".htm")) return "text/html";
        if (name.endsWith(".js")) return "application/javascript";
        if (name.endsWith(".css")) return "text/css";
        if (name.endsWith(".json")) return "application/json";
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) return "image/jpeg";
        if (name.endsWith(".svg")) return "image/svg+xml";
        return "application/octet-stream";
    }

    private void loadInlineFallback() {
        try {
            InputStream in = getAssets().open("www/index.html");
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] bytes = new byte[8192];
            int read;
            while ((read = in.read(bytes)) > 0) {
                buffer.write(bytes, 0, read);
            }
            in.close();
            String html = new String(buffer.toByteArray(), "UTF-8");
            web.loadDataWithBaseURL("https://" + HOST + "/", html, "text/html", "utf-8", null);
        } catch (IOException e) {
            web.loadUrl("about:blank");
        }
    }

    /* ================= File chooser ================= */
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode == REQUEST_CAMERA_PERMISSION && pendingPermissionRequest != null) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                pendingPermissionRequest.grant(pendingPermissionRequest.getResources());
            } else {
                pendingPermissionRequest.deny();
            }
            pendingPermissionRequest = null;
        }
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQUEST_FILE_CHOOSER) {
            Uri[] result = null;
            if (cameraCaptureUri != null) {
                if (resultCode == RESULT_OK) {
                    result = new Uri[]{cameraCaptureUri};
                }
                cameraCaptureUri = null;
            } else if (resultCode == RESULT_OK && data != null) {
                ClipData clip = data.getClipData();
                if (clip != null && clip.getItemCount() > 0) {
                    result = new Uri[clip.getItemCount()];
                    for (int i = 0; i < clip.getItemCount(); i++) {
                        result[i] = clip.getItemAt(i).getUri();
                    }
                } else if (data.getData() != null) {
                    result = new Uri[]{data.getData()};
                }
            }
            if (pendingFileCallback != null) {
                pendingFileCallback.onReceiveValue(result);
                pendingFileCallback = null;
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    /* ================= Lifecycle ================= */
    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (web == null) {
            super.onBackPressed();
            return;
        }
        web.evaluateJavascript(
                "(function(){try{return (window.__iceboxHandleBack && window.__iceboxHandleBack()) ? 'handled' : 'no';}catch(e){return 'no';}})()",
                new ValueCallback<String>() {
                    @Override
                    public void onReceiveValue(String value) {
                        if (value != null && value.contains("handled")) return;
                        if (web != null && web.canGoBack()) {
                            web.goBack();
                        } else {
                            finish();
                        }
                    }
                });
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (web != null) web.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) web.onResume();
    }

    @Override
    protected void onDestroy() {
        if (pendingFileCallback != null) {
            pendingFileCallback.onReceiveValue(null);
            pendingFileCallback = null;
        }
        if (printView != null) {
            root.removeView(printView);
            printView.destroy();
            printView = null;
        }
        if (web != null) {
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
