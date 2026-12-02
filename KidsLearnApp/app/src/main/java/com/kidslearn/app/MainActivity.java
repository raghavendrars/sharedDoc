package com.kidslearn.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;

/**
 * Hosts the learning app (HTML in assets/www) in a WebView and gives it
 * text-to-speech, speech recognition and camera access.
 */
public class MainActivity extends Activity implements TextToSpeech.OnInitListener {

    private static final String HOST = "appassets.androidplatform.net";
    private static final String START = "https://" + HOST + "/www/index.html";
    private static final int REQ_MIC = 1;
    private static final int REQ_CAM = 2;
    private static final int REQ_EXPORT = 3;
    private static final int REQ_IMPORT = 4;

    private WebView web;
    private TextToSpeech tts;
    private boolean ttsReady;
    private SpeechRecognizer recognizer;
    private String pendingLang;
    private PermissionRequest pendingCam;
    private byte[] pendingExport;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        tts = new TextToSpeech(this, this);

        web = new WebView(this);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setSupportZoom(false);
        s.setTextZoom(100);

        web.addJavascriptInterface(new Bridge(), "Android");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                if (!HOST.equals(u.getHost())) {
                    return null;
                }
                String path = u.getPath();
                if (path == null) {
                    path = "";
                }
                while (path.startsWith("/")) {
                    path = path.substring(1);
                }
                try {
                    InputStream in = getAssets().open(path);
                    return new WebResourceResponse(mimeOf(path), "UTF-8", in);
                } catch (IOException e) {
                    return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found",
                            new HashMap<String, String>(), new ByteArrayInputStream(new byte[0]));
                }
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                // Children must not be able to leave the app by tapping links.
                return request.isForMainFrame() && !HOST.equals(request.getUrl().getHost());
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                Uri origin = request.getOrigin();
                if (origin == null || !HOST.equals(origin.getHost())) {
                    request.deny();
                    return;
                }
                answerWebPermission(request, true);
            }
        });

        if (savedInstanceState == null) {
            web.loadUrl(START);
        } else {
            web.restoreState(savedInstanceState);
        }
    }

    /** Camera (mirror) and microphone (voice recording) requests coming from the app's own pages. */
    private void answerWebPermission(PermissionRequest request, boolean askUser) {
        ArrayList<String> grant = new ArrayList<String>();
        ArrayList<String> need = new ArrayList<String>();
        for (String r : request.getResources()) {
            String perm = null;
            if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(r)) {
                perm = Manifest.permission.CAMERA;
            } else if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(r)) {
                perm = Manifest.permission.RECORD_AUDIO;
            }
            if (perm == null) {
                continue;
            }
            if (checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED) {
                grant.add(r);
            } else {
                need.add(perm);
            }
        }
        if (!need.isEmpty() && askUser) {
            pendingCam = request;
            requestPermissions(need.toArray(new String[0]), REQ_CAM);
            return;
        }
        if (grant.isEmpty()) {
            request.deny();
        } else {
            request.grant(grant.toArray(new String[0]));
        }
    }

    private static String mimeOf(String path) {
        if (path.endsWith(".html")) return "text/html";
        if (path.endsWith(".js")) return "application/javascript";
        if (path.endsWith(".css")) return "text/css";
        if (path.endsWith(".json")) return "application/json";
        if (path.endsWith(".svg")) return "image/svg+xml";
        if (path.endsWith(".png")) return "image/png";
        if (path.endsWith(".jpg")) return "image/jpeg";
        if (path.endsWith(".mp3")) return "audio/mpeg";
        if (path.endsWith(".mp4")) return "video/mp4";
        return "application/octet-stream";
    }

    private void js(final String code) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (web != null) {
                    web.evaluateJavascript(code, null);
                }
            }
        });
    }

    /* ---------- text to speech ---------- */

    @Override
    public void onInit(int status) {
        ttsReady = status == TextToSpeech.SUCCESS;
        if (!ttsReady) {
            return;
        }
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override
            public void onStart(String utteranceId) {
            }

            @Override
            public void onDone(String utteranceId) {
                js("window.onTtsDone&&window.onTtsDone(" + utteranceId + ")");
            }

            @Override
            public void onError(String utteranceId) {
                js("window.onTtsDone&&window.onTtsDone(" + utteranceId + ")");
            }
        });
    }

    /* ---------- speech recognition ---------- */

    private void startListening(String lang) {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            js("window.onSpeechError&&window.onSpeechError('unavailable')");
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            pendingLang = lang;
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
            return;
        }
        if (tts != null) {
            tts.stop();
        }
        if (recognizer != null) {
            recognizer.destroy();
        }
        recognizer = SpeechRecognizer.createSpeechRecognizer(this);
        recognizer.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle params) {
            }

            @Override
            public void onBeginningOfSpeech() {
            }

            @Override
            public void onRmsChanged(float rmsdB) {
            }

            @Override
            public void onBufferReceived(byte[] buffer) {
            }

            @Override
            public void onEndOfSpeech() {
            }

            @Override
            public void onError(int error) {
                js("window.onSpeechError&&window.onSpeechError('error" + error + "')");
            }

            @Override
            public void onResults(Bundle results) {
                ArrayList<String> list = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                JSONArray arr = new JSONArray();
                if (list != null) {
                    for (String t : list) {
                        arr.put(t);
                    }
                }
                js("window.onSpeechResult&&window.onSpeechResult(" + arr.toString() + ")");
            }

            @Override
            public void onPartialResults(Bundle partialResults) {
            }

            @Override
            public void onEvent(int eventType, Bundle params) {
            }
        });
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
        i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, getPackageName());
        recognizer.startListening(i);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        boolean ok = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        if (requestCode == REQ_MIC) {
            String lang = pendingLang;
            pendingLang = null;
            if (ok && lang != null) {
                startListening(lang);
            } else {
                js("window.onSpeechError&&window.onSpeechError('denied')");
            }
        } else if (requestCode == REQ_CAM) {
            PermissionRequest req = pendingCam;
            pendingCam = null;
            if (req != null) {
                answerWebPermission(req, false);
            }
        }
    }

    /* ---------- backup: export to / import from a file ---------- */

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        Uri uri = (resultCode == RESULT_OK && data != null) ? data.getData() : null;
        if (requestCode == REQ_EXPORT) {
            byte[] bytes = pendingExport;
            pendingExport = null;
            boolean ok = false;
            if (uri != null && bytes != null) {
                try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                    if (out != null) {
                        out.write(bytes);
                        ok = true;
                    }
                } catch (Exception e) {
                    ok = false;
                }
            }
            if (uri != null) {
                js("window.onExportDone&&window.onExportDone(" + ok + ")");
            }
        } else if (requestCode == REQ_IMPORT && uri != null) {
            String text = null;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                if (in != null) {
                    java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
                    byte[] chunk = new byte[8192];
                    int n;
                    while ((n = in.read(chunk)) > 0 && buf.size() < 5000000) {
                        buf.write(chunk, 0, n);
                    }
                    text = new String(buf.toByteArray(), StandardCharsets.UTF_8);
                }
            } catch (Exception e) {
                text = null;
            }
            js("window.onImport&&window.onImport(" + (text == null ? "null" : JSONObject.quote(text)) + ")");
        }
    }

    /* ---------- bridge called from JavaScript ---------- */

    private class Bridge {
        @JavascriptInterface
        public void speak(final String text, final String lang, final double rate, final int id) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    if (!ttsReady) {
                        js("window.onTtsDone&&window.onTtsDone(" + id + ")");
                        return;
                    }
                    try {
                        tts.setLanguage(Locale.forLanguageTag(lang));
                    } catch (Exception e) {
                        tts.setLanguage(Locale.ENGLISH);
                    }
                    tts.setSpeechRate((float) rate);
                    tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, String.valueOf(id));
                }
            });
        }

        @JavascriptInterface
        public void stopSpeak() {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    if (ttsReady) {
                        tts.stop();
                    }
                }
            });
        }

        @JavascriptInterface
        public boolean canListen() {
            return SpeechRecognizer.isRecognitionAvailable(MainActivity.this);
        }

        @JavascriptInterface
        public void listen(final String lang) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    startListening(lang);
                }
            });
        }

        @JavascriptInterface
        public void exportData(final String json, final String fileName) {
            createFile(json.getBytes(StandardCharsets.UTF_8), fileName, "application/json");
        }

        /** Saves a file the app made (backup or drawing). data is base64. */
        @JavascriptInterface
        public void saveFile(final String base64, final String fileName, final String mime) {
            byte[] bytes;
            try {
                bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT);
            } catch (IllegalArgumentException e) {
                js("window.onExportDone&&window.onExportDone(false)");
                return;
            }
            createFile(bytes, fileName, mime);
        }

        private void createFile(final byte[] bytes, final String fileName, final String mime) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    pendingExport = bytes;
                    Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.setType(mime);
                    i.putExtra(Intent.EXTRA_TITLE, fileName);
                    try {
                        startActivityForResult(i, REQ_EXPORT);
                    } catch (Exception e) {
                        pendingExport = null;
                        js("window.onExportDone&&window.onExportDone(false)");
                    }
                }
            });
        }

        @JavascriptInterface
        public void importData() {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.setType("*/*");
                    try {
                        startActivityForResult(i, REQ_IMPORT);
                    } catch (Exception e) {
                        js("window.onImport&&window.onImport(null)");
                    }
                }
            });
        }

        @JavascriptInterface
        public void exit() {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    moveTaskToBack(true);
                }
            });
        }
    }

    /* ---------- lifecycle ---------- */

    @Override
    public void onBackPressed() {
        js("window.onBack?window.onBack():Android.exit()");
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (ttsReady) {
            tts.stop();
        }
        if (recognizer != null) {
            recognizer.cancel();
        }
        web.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        web.saveState(outState);
    }

    @Override
    protected void onDestroy() {
        if (recognizer != null) {
            recognizer.destroy();
        }
        if (tts != null) {
            tts.shutdown();
        }
        if (web != null) {
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
