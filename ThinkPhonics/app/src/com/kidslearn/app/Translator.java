package com.kidslearn.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Text translation with Google, trying in turn: the official Cloud Translation API (when a parent saved a Google Cloud
 * API key); ML Kit on the phone itself (when both languages are downloaded, see OnDevice; works offline); and the free
 * endpoint of the Google Translate website, which is unofficial and may be stopped by Google at any time. When all fail,
 * the Speak & translate screen offers to download the languages or to hand the text to the Google Translate app.
 * The key is kept in its own settings file, so it is never written into backup files.
 */
final class Translator {
    interface Done {
        /** text is null when translation failed; via names the service used; note explains a fallback or failure. */
        void on(String text, String via, String note);
    }

    interface Wanted {
        boolean still();
    }

    static final String VIA_CLOUD = "Google Cloud Translation", VIA_FREE = "Google Translate (free service)",
            VIA_PHONE = "ML Kit on this phone (offline)";

    private static final ExecutorService POOL = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static String cert;

    private Translator() {
    }

    static SharedPreferences secrets(Context c) {
        return c.getSharedPreferences("secrets", Context.MODE_PRIVATE);
    }

    static String key(Context c) {
        return secrets(c).getString("gcloud_key", "").trim();
    }

    static void setKey(Context c, String key) {
        if (key == null || key.trim().isEmpty()) secrets(c).edit().remove("gcloud_key").apply();
        else secrets(c).edit().putString("gcloud_key", key.trim()).apply();
    }

    /** Translates on a background thread and answers on the main thread. Skipped (no answer) if no longer wanted. */
    static void translate(Context c, final String text, final String from, final String to, final Wanted wanted, final Done cb) {
        final String key = key(c), pkg = c.getPackageName(), sha = certSha1(c);
        POOL.execute(() -> {
            if (wanted != null && !wanted.still()) return;
            String out = null, via = null, note = null;
            if (from.equals(to)) {
                out = text;
                via = "same language";
            } else {
                if (!key.isEmpty()) {
                    try {
                        out = cloud(text, from, to, key, pkg, sha);
                        via = VIA_CLOUD;
                    } catch (Exception e) {
                        note = "Cloud key did not work (" + why(e) + ").";
                    }
                }
                // on the phone itself, when both languages are downloaded (works without internet)
                if (out == null && OnDevice.ready(from, to)) {
                    try {
                        out = OnDevice.translate(text, from, to);
                        via = VIA_PHONE;
                    } catch (Exception | LinkageError e) {
                        note = (note == null ? "" : note + " ") + "Offline translation failed (" + why(e instanceof Exception ? (Exception) e : new Exception(e)) + ").";
                    }
                }
                if (out == null) {
                    try {
                        out = free(text, from, to);
                        via = VIA_FREE;
                    } catch (Exception e) {
                        note = (note == null ? "" : note + " ") + "Could not translate: " + why(e);
                        via = null;
                    }
                }
            }
            final String o = out, v = via, n = note;
            MAIN.post(() -> {
                if (wanted == null || wanted.still()) cb.on(o, v, n);
            });
        });
    }

    // ---- official API: https://cloud.google.com/translate/docs/reference/rest/v2/translate ----

    private static String cloud(String text, String from, String to, String key, String pkg, String sha) throws Exception {
        URL u = new URL("https://translation.googleapis.com/language/translate/v2?key=" + URLEncoder.encode(key, "UTF-8"));
        HttpURLConnection h = (HttpURLConnection) u.openConnection();
        h.setConnectTimeout(8000);
        h.setReadTimeout(10000);
        h.setRequestMethod("POST");
        h.setDoOutput(true);
        h.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        // lets a parent restrict the key to this app in the Google Cloud console
        h.setRequestProperty("X-Android-Package", pkg);
        if (sha != null) h.setRequestProperty("X-Android-Cert", sha.replace(":", ""));
        JSONObject body = new JSONObject().put("q", text).put("source", from).put("target", to).put("format", "text");
        try (OutputStream os = h.getOutputStream()) {
            os.write(body.toString().getBytes(StandardCharsets.UTF_8));
        }
        int code = h.getResponseCode();
        if (code != 200) {
            String msg = "HTTP " + code;
            try {
                msg += ": " + new JSONObject(read(h.getErrorStream())).getJSONObject("error").optString("message");
            } catch (Exception ignored) {
                // keep the bare status
            }
            throw new IOException(msg);
        }
        return new JSONObject(read(h.getInputStream())).getJSONObject("data").getJSONArray("translations")
                .getJSONObject(0).getString("translatedText");
    }

    // ---- free endpoint used by the Google Translate website (no key; unofficial) ----

    private static String free(String text, String from, String to) throws Exception {
        URL u = new URL("https://translate.googleapis.com/translate_a/single?client=gtx&dt=t&sl=" + from + "&tl=" + to
                + "&q=" + URLEncoder.encode(text, "UTF-8"));
        HttpURLConnection h = (HttpURLConnection) u.openConnection();
        h.setConnectTimeout(8000);
        h.setReadTimeout(10000);
        h.setInstanceFollowRedirects(false);
        int code = h.getResponseCode();
        if (code == 302 || code == 429) throw new IOException("Google is not letting this app use the free service right now");
        if (code != 200) throw new IOException("HTTP " + code);
        JSONArray parts = new JSONArray(read(h.getInputStream())).getJSONArray(0);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < parts.length(); i++) {
            JSONArray p = parts.optJSONArray(i);
            if (p != null && !p.isNull(0)) b.append(p.getString(0));
        }
        return b.toString();
    }

    /** A short reason a parent can act on. */
    private static String why(Exception e) {
        if (e instanceof java.net.UnknownHostException || e instanceof java.net.ConnectException) return "no internet connection";
        if (e instanceof java.net.SocketTimeoutException) return "the internet is too slow right now";
        String m = e.getMessage();
        return m == null || m.isEmpty() ? e.getClass().getSimpleName() : m;
    }

    private static String read(InputStream in) throws IOException {
        if (in == null) return "";
        try (InputStream is = in) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) > 0) o.write(buf, 0, n);
            return new String(o.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    /** SHA-1 of the app's signing certificate (AA:BB:…), for restricting the Cloud key to this app. */
    @SuppressWarnings("deprecation")
    static String certSha1(Context c) {
        if (cert != null) return cert;
        try {
            PackageManager pm = c.getPackageManager();
            Signature[] sigs;
            if (Build.VERSION.SDK_INT >= 28) {
                PackageInfo pi = pm.getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
                sigs = pi.signingInfo.getApkContentsSigners();
            } else {
                sigs = pm.getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNATURES).signatures;
            }
            byte[] d = MessageDigest.getInstance("SHA-1").digest(sigs[0].toByteArray());
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < d.length; i++) b.append(i == 0 ? "" : ":").append(String.format(Locale.ROOT, "%02X", d[i]));
            cert = b.toString();
        } catch (Exception e) {
            cert = null;
        }
        return cert;
    }
}
