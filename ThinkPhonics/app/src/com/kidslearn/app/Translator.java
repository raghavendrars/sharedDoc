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
 * Text translation. In order it tries:
 * 1. a small built-in phrase book (English, Kannada, Hindi; works offline),
 * 2. the official Google Cloud Translation API, if a parent saved a key,
 * 3. the free endpoints of the Google Translate website (unofficial; Google sometimes blocks them for a while,
 *    and then they are left alone for a few minutes),
 * 4. the free MyMemory service (no sign-up, about 5,000 characters a day per phone), for finished lines only.
 * Recent results are remembered. The key is kept in its own settings file, so it is never written into backup files.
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
            VIA_MEMORY = "MyMemory (free service)", VIA_BOOK = "the built-in phrase book (works offline)";

    /** After Google blocks the free service, it is not asked again until this time. */
    private static volatile long googleBlockedUntil;
    private static final long BLOCK_PAUSE_MS = 10 * 60 * 1000L;

    private static final java.util.Map<String, String[]> CACHE = java.util.Collections.synchronizedMap(
            new java.util.LinkedHashMap<String, String[]>(64, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(java.util.Map.Entry<String, String[]> e) {
                    return size() > 200;
                }
            });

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
        translate(c, text, from, to, wanted, cb, true);
    }

    /**
     * finished is false for live updates while the child is still talking: those skip MyMemory, so its small
     * daily allowance is kept for finished lines.
     */
    static void translate(Context c, final String text, final String from, final String to, final Wanted wanted, final Done cb,
                          final boolean finished) {
        final String key = key(c), pkg = c.getPackageName(), sha = certSha1(c);
        POOL.execute(() -> {
            if (wanted != null && !wanted.still()) return;
            String out = null, via = null, note = null, cloudNote = null;
            final String ck = from + "|" + to + "|" + text.trim();
            String[] hit = CACHE.get(ck);
            if (from.equals(to)) {
                out = text;
                via = "same language";
            } else if (hit != null) {
                out = hit[0];
                via = hit[1];
            } else {
                out = PhraseBook.find(text, from, to);
                if (out != null) via = VIA_BOOK;
                if (out == null && !key.isEmpty()) {
                    try {
                        out = cloud(text, from, to, key, pkg, sha);
                        via = VIA_CLOUD;
                    } catch (Exception e) {
                        cloudNote = "Cloud key did not work (" + why(e) + ").";
                    }
                }
                String googleWhy = null;
                if (out == null) {
                    if (System.currentTimeMillis() < googleBlockedUntil) {
                        googleWhy = "Google's free service is busy";
                    } else {
                        try {
                            out = free(text, from, to);
                            via = VIA_FREE;
                        } catch (Exception e) {
                            googleWhy = why(e);
                            if (!(e instanceof Blocked)) {
                                try {
                                    out = freeChrome(text, from, to);
                                    via = VIA_FREE;
                                } catch (Exception e2) {
                                    googleWhy = why(e2);
                                }
                            }
                        }
                    }
                }
                if (out == null && finished) {
                    try {
                        out = myMemory(text, from, to);
                        via = VIA_MEMORY + (googleWhy != null ? " — Google's free service is busy right now" : "");
                    } catch (Exception e) {
                        note = "Could not translate right now (" + (googleWhy != null ? googleWhy + "; " : "") + "backup: " + why(e) + ")."
                                + (key.isEmpty() ? " Try again in a few minutes, or a grown-up can add a Google Cloud key in the Parents area." : "");
                    }
                } else if (out == null) {
                    note = "Waiting for you to finish… (" + (googleWhy == null ? "translating" : googleWhy) + ")";
                }
                if (out != null && cloudNote != null && !VIA_CLOUD.equals(via)) via = via + ". " + cloudNote;
                if (out != null && (finished || !via.startsWith(VIA_MEMORY))) CACHE.put(ck, new String[]{out, via});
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

    /** Google answered "too many requests" (or sent us to its robot check). */
    static final class Blocked extends IOException {
        Blocked() {
            super("Google's free service is busy");
        }
    }

    private static HttpURLConnection openGoogle(String url) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(8000);
        h.setReadTimeout(10000);
        h.setInstanceFollowRedirects(false);
        h.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android " + Build.VERSION.RELEASE + ") AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Mobile Safari/537.36");
        int code = h.getResponseCode();
        if (code == 302 || code == 429 || code == 403 || code == 503) {
            googleBlockedUntil = System.currentTimeMillis() + BLOCK_PAUSE_MS;
            throw new Blocked();
        }
        if (code != 200) throw new IOException("HTTP " + code);
        return h;
    }

    private static String free(String text, String from, String to) throws Exception {
        HttpURLConnection h = openGoogle("https://translate.googleapis.com/translate_a/single?client=gtx&dt=t&sl=" + from + "&tl=" + to
                + "&q=" + URLEncoder.encode(text, "UTF-8"));
        JSONArray parts = new JSONArray(read(h.getInputStream())).getJSONArray(0);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < parts.length(); i++) {
            JSONArray p = parts.optJSONArray(i);
            if (p != null && !p.isNull(0)) b.append(p.getString(0));
        }
        return b.toString();
    }

    /** Second free Google address (the one the Chrome extension uses). Answers ["text"] or [["text","en"]]. */
    private static String freeChrome(String text, String from, String to) throws Exception {
        HttpURLConnection h = openGoogle("https://translate.googleapis.com/translate_a/t?client=dict-chrome-ex&sl=" + from + "&tl=" + to
                + "&q=" + URLEncoder.encode(text, "UTF-8"));
        Object v = new JSONArray(read(h.getInputStream()));
        while (v instanceof JSONArray && ((JSONArray) v).length() > 0) v = ((JSONArray) v).get(0);
        if (!(v instanceof String) || ((String) v).trim().isEmpty()) throw new IOException("empty answer");
        return (String) v;
    }

    // ---- MyMemory: https://mymemory.translated.net/doc/spec.php (free, no key; each request at most 500 bytes) ----

    private static String myMemory(String text, String from, String to) throws Exception {
        StringBuilder all = new StringBuilder();
        for (String part : chunks(text, 450)) {
            URL u = new URL("https://api.mymemory.translated.net/get?langpair=" + from + "%7C" + to + "&q=" + URLEncoder.encode(part, "UTF-8"));
            HttpURLConnection h = (HttpURLConnection) u.openConnection();
            h.setConnectTimeout(8000);
            h.setReadTimeout(12000);
            int code = h.getResponseCode();
            if (code == 429) throw new IOException("the backup service's daily limit is used up");
            if (code != 200) throw new IOException("backup service HTTP " + code);
            JSONObject j = new JSONObject(read(h.getInputStream()));
            int status = j.optInt("responseStatus", 200);
            String t = j.optJSONObject("responseData") == null ? "" : j.optJSONObject("responseData").optString("translatedText", "");
            String up = t.toUpperCase(Locale.ROOT);
            if (status == 429 || up.contains("MYMEMORY WARNING")) throw new IOException("the backup service's daily limit is used up");
            if (status != 200 || t.trim().isEmpty() || up.contains("INVALID") || up.contains("QUERY LENGTH LIMIT")) throw new IOException("the backup service could not translate this");
            if (all.length() > 0) all.append(' ');
            all.append(unescape(t.trim()));
        }
        return all.toString();
    }

    /** Splits text at sentence ends (then at spaces) so each piece stays under the size limit in UTF-8 bytes. */
    static java.util.List<String> chunks(String text, int maxBytes) {
        java.util.List<String> out = new java.util.ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String sentence : text.trim().split("(?<=[.!?।])\\s+")) {
            for (String word : bytesOf(sentence) <= maxBytes ? new String[]{sentence} : sentence.split("\\s+")) {
                while (bytesOf(word) > maxBytes) {
                    int n = word.length();
                    while (n > 1 && bytesOf(word.substring(0, n)) > maxBytes) n--;
                    if (cur.length() > 0) { out.add(cur.toString()); cur.setLength(0); }
                    out.add(word.substring(0, n));
                    word = word.substring(n);
                }
                if (word.isEmpty()) continue;
                if (cur.length() > 0 && bytesOf(cur + " " + word) > maxBytes) { out.add(cur.toString()); cur.setLength(0); }
                if (cur.length() > 0) cur.append(' ');
                cur.append(word);
            }
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }

    private static int bytesOf(String s) {
        return s.getBytes(StandardCharsets.UTF_8).length;
    }

    static String unescape(String s) {
        return s.replace("&#39;", "'").replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&");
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
