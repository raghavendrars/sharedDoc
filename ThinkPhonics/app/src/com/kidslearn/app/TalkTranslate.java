package com.kidslearn.app;

import android.Manifest;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.text.InputType;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Locale;

/**
 * Speak & translate: live speech-to-text with the phone's Google speech service (it uses the Google account and
 * Google app on the phone, no key), and live translation into a chosen language (Translator: the parent's Google Cloud
 * key if one is saved, otherwise the free Google Translate service). Needs internet.
 */
final class TalkTranslate {
    static final int COLOR = 0xFF00897B;

    /** English name, name in its own script, speech-recognition tag, translation code. */
    static final String[][] LANGS = {
            {"English", "English", "en-IN", "en"},
            {"Kannada", "ಕನ್ನಡ", "kn-IN", "kn"},
            {"Hindi", "हिंदी", "hi-IN", "hi"},
            {"Tamil", "தமிழ்", "ta-IN", "ta"},
            {"Telugu", "తెలుగు", "te-IN", "te"},
            {"Malayalam", "മലയാളം", "ml-IN", "ml"},
            {"Marathi", "मराठी", "mr-IN", "mr"},
            {"Bengali", "বাংলা", "bn-IN", "bn"},
            {"Gujarati", "ગુજરાતી", "gu-IN", "gu"},
            {"Punjabi", "ਪੰਜਾਬੀ", "pa-IN", "pa"},
            {"Odia", "ଓଡ଼ିଆ", "or-IN", "or"},
            {"Urdu", "اردو", "ur-IN", "ur"},
            {"French", "Français", "fr-FR", "fr"},
            {"German", "Deutsch", "de-DE", "de"},
            {"Spanish", "Español", "es-ES", "es"},
            {"Arabic", "العربية", "ar-SA", "ar"},
            {"Russian", "Русский", "ru-RU", "ru"},
            {"Chinese", "中文", "zh-CN", "zh-CN"},
            {"Japanese", "日本語", "ja-JP", "ja"}};

    static Runnable open(MainActivity a) {
        return () -> new TalkTranslate(a).show();
    }

    private final MainActivity a;
    private final Handler h = new Handler(Looper.getMainLooper());
    private int from, to;
    private SpeechRecognizer rec;
    private TextToSpeech tts;
    private boolean ttsReady, listening, alive = true;
    private String[] pendingSay;
    private long seq;
    private int clientErrors;
    private Runnable pendingPartial;
    private TextView fromBtn, toBtn, saidLabel, said, meantLabel, meant, via, openApp, offline, mic, micLabel;
    private boolean downloading;
    private LinearLayout history;

    private TalkTranslate(MainActivity a) {
        this.a = a;
    }

    private static int index(String code) {
        for (int i = 0; i < LANGS.length; i++) if (LANGS[i][3].equals(code)) return i;
        return 0;
    }

    private static String label(int i) {
        return LANGS[i][0].equals(LANGS[i][1]) ? LANGS[i][0] : LANGS[i][1] + " · " + LANGS[i][0];
    }

    // ---- screen ----

    private void show() {
        from = index(a.prefs.getString("tr_from", "en"));
        to = index(a.prefs.getString("tr_to", "kn"));
        LinearLayout page = WordPlay.page(a, "🌐 Speak & translate", COLOR);
        ScrollView sv = new ScrollView(a);
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(a, 14);
        body.setPadding(p, Ui.dp(a, 4), p, p);
        sv.addView(body);
        page.addView(sv, Ui.lp(Ui.MATCH, 0, 1));

        // from ⇄ to
        LinearLayout langs = new LinearLayout(a);
        langs.setGravity(Gravity.CENTER_VERTICAL);
        fromBtn = Ui.button(a, "", Color.WHITE, Ui.INK, () -> pick(true));
        toBtn = Ui.button(a, "", 0xFFFFF59D, Ui.INK, () -> pick(false));
        for (TextView b : new TextView[]{fromBtn, toBtn}) {
            b.setTextSize(17);
            b.setPadding(Ui.dp(a, 8), Ui.dp(a, 10), Ui.dp(a, 8), Ui.dp(a, 14));
        }
        TextView swap = Ui.circleButton(a, "⇄", 24, this::swap);
        langs.addView(fromBtn, Ui.lp(a, 0, Ui.WRAP, 1, 3));
        langs.addView(swap, new LinearLayout.LayoutParams(Ui.dp(a, 54), Ui.dp(a, 54)));
        langs.addView(toBtn, Ui.lp(a, 0, Ui.WRAP, 1, 3));
        body.addView(langs);

        // what was said
        LinearLayout c1 = card(Color.WHITE);
        saidLabel = small("", 0xFF607D8B);
        said = big("Tap the microphone and start talking.", 0xFF90A4AE, false);
        c1.addView(saidLabel);
        c1.addView(said);
        body.addView(c1, gap());

        // the translation
        LinearLayout c2 = card(0xFFFFF8E1);
        meantLabel = small("", 0xFF8D6E63);
        meant = big("…", Ui.INK, true);
        meant.setTextIsSelectable(true);
        LinearLayout acts = new LinearLayout(a);
        acts.setGravity(Gravity.END);
        acts.addView(small("🔊 Say it", COLOR), new LinearLayout.LayoutParams(Ui.WRAP, Ui.WRAP));
        acts.addView(small("     📋 Copy", COLOR), new LinearLayout.LayoutParams(Ui.WRAP, Ui.WRAP));
        Ui.click(acts.getChildAt(0), () -> say(meant.getText().toString(), to));
        Ui.click(acts.getChildAt(1), () -> copy(meant.getText().toString()));
        via = small("", 0xFF9E9E9E);
        openApp = small("↗ Open in Google Translate", COLOR);
        openApp.setPadding(0, Ui.dp(a, 8), 0, 0);
        openApp.setVisibility(android.view.View.GONE);
        Ui.click(openApp, () -> openInGoogleTranslate(said.getText().toString()));
        offline = small("", COLOR);
        offline.setPadding(0, Ui.dp(a, 8), 0, 0);
        offline.setVisibility(android.view.View.GONE);
        Ui.click(offline, this::offerDownload);
        c2.addView(meantLabel);
        c2.addView(meant);
        c2.addView(acts);
        c2.addView(via);
        c2.addView(openApp);
        c2.addView(offline);
        body.addView(c2, gap());

        // microphone
        mic = Ui.text(a, "🎤", 44, Color.WHITE, false);
        Ui.click(mic, this::toggleMic);
        LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(Ui.dp(a, 104), Ui.dp(a, 104));
        ml.gravity = Gravity.CENTER_HORIZONTAL;
        ml.topMargin = Ui.dp(a, 16);
        body.addView(mic, ml);
        micLabel = Ui.text(a, "", 16, Color.WHITE, true);
        micLabel.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 8));
        body.addView(micLabel);

        // or type
        LinearLayout typeRow = new LinearLayout(a);
        typeRow.setGravity(Gravity.CENTER_VERTICAL);
        final EditText typed = new EditText(a);
        typed.setHint("…or type here");
        typed.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        typed.setImeOptions(EditorInfo.IME_ACTION_DONE);
        typed.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 24)));
        typed.setPadding(Ui.dp(a, 16), Ui.dp(a, 10), Ui.dp(a, 16), Ui.dp(a, 10));
        typed.setTextSize(18);
        final Runnable send = () -> {
            String t = typed.getText().toString().trim();
            if (t.isEmpty()) return;
            typed.setText("");
            said.setTextColor(Ui.INK);
            said.setText(t);
            finalLine(t);
        };
        typed.setOnEditorActionListener((v, id, ev) -> {
            send.run();
            return true;
        });
        TextView go = Ui.circleButton(a, "➤", 22, send);
        typeRow.addView(typed, Ui.lp(a, 0, Ui.WRAP, 1, 3));
        typeRow.addView(go, new LinearLayout.LayoutParams(Ui.dp(a, 52), Ui.dp(a, 52)));
        body.addView(typeRow);

        // earlier lines
        LinearLayout hh = new LinearLayout(a);
        hh.setGravity(Gravity.CENTER_VERTICAL);
        TextView ht = Ui.text(a, "Earlier", 18, Color.WHITE, true);
        ht.setGravity(Gravity.START);
        hh.addView(ht, Ui.lp(0, Ui.WRAP, 1));
        TextView all = small("📋 Copy all   ", Color.WHITE);
        TextView clear = small("🗑 Clear", Color.WHITE);
        Ui.click(all, this::copyAll);
        Ui.click(clear, () -> history.removeAllViews());
        hh.addView(all);
        hh.addView(clear);
        LinearLayout.LayoutParams hl = gap();
        hl.topMargin = Ui.dp(a, 18);
        body.addView(hh, hl);
        history = new LinearLayout(a);
        history.setOrientation(LinearLayout.VERTICAL);
        body.addView(history);

        TextView note = small("Speech needs internet: it is turned into text by Google's speech service on this phone (it uses the phone's Google account). "
                + (Translator.key(a).isEmpty() ? "Translation uses Google: your downloaded offline languages first, then the free Google Translate service." : "Translation uses your Google Cloud key.")
                + " Tap a line above to hear it; press and hold to copy it.", 0xCCFFFFFF);
        note.setPadding(0, Ui.dp(a, 16), 0, 0);
        body.addView(note);

        refreshLabels();
        updateMic();
        a.onLeave(this::release);
        a.show(page, false, COLOR, MainActivity.LEARN);
        page.post(() -> a.resumeHook = () -> {
            alive = true;
            updateMic();
        });
    }

    private LinearLayout card(int bg) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(Ui.round(bg, Ui.dp(a, 18)));
        int p = Ui.dp(a, 14);
        c.setPadding(p, p, p, p);
        return c;
    }

    private LinearLayout.LayoutParams gap() {
        LinearLayout.LayoutParams l = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
        l.topMargin = Ui.dp(a, 10);
        return l;
    }

    private TextView small(String s, int color) {
        TextView t = Ui.text(a, s, 14, color, true);
        t.setGravity(Gravity.START);
        return t;
    }

    private TextView big(String s, int color, boolean bold) {
        TextView t = Ui.text(a, s, bold ? 25 : 22, color, bold);
        t.setGravity(Gravity.START);
        t.setMinLines(2);
        t.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 4));
        return t;
    }

    private void refreshLabels() {
        fromBtn.setText("From\n" + label(from));
        toBtn.setText("To\n" + label(to));
        saidLabel.setText("🎤 You say · " + LANGS[from][0]);
        meantLabel.setText("🌐 Translation · " + LANGS[to][0]);
        refreshOffline();
    }

    private void updateMic() {
        mic.setBackground(Ui.round(listening ? 0xFFE53935 : 0xFF004D40, Ui.dp(a, 52)));
        mic.setScaleX(1f);
        mic.setScaleY(1f);
        micLabel.setText(listening ? "Listening… tap to stop" : "Tap to talk in " + LANGS[from][0]);
    }

    private void pick(final boolean source) {
        String[] items = new String[LANGS.length];
        for (int i = 0; i < LANGS.length; i++) items[i] = label(i);
        new AlertDialog.Builder(a).setTitle(source ? "I will speak in…" : "Translate into…")
                .setItems(items, (d, w) -> {
                    if (source) from = w;
                    else to = w;
                    a.prefs.edit().putString("tr_from", LANGS[from][3]).putString("tr_to", LANGS[to][3]).apply();
                    refreshLabels();
                    if (source && listening) { // listen again in the new language
                        stopListening();
                        startListening();
                    } else if (!source) retranslate();
                    else updateMic();
                }).show();
    }

    private void swap() {
        int t = from;
        from = to;
        to = t;
        a.prefs.edit().putString("tr_from", LANGS[from][3]).putString("tr_to", LANGS[to][3]).apply();
        CharSequence m = meant.getText();
        if (m.length() > 0 && !m.toString().equals("…")) {
            said.setTextColor(Ui.INK);
            said.setText(m);
        }
        refreshLabels();
        if (listening) {
            stopListening();
            startListening();
        } else updateMic();
        retranslate();
    }

    private void retranslate() {
        String s = said.getText().toString();
        if (said.getCurrentTextColor() == Ui.INK && !s.trim().isEmpty()) translateLive(s, false);
    }

    // ---- listening ----

    private void toggleMic() {
        if (listening) stopListening();
        else a.withPermission(Manifest.permission.RECORD_AUDIO, this::startListening);
    }

    private void startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(a)) {
            via.setText("Speech-to-text is not available on this phone. Install or update the Google app, then try again.");
            return;
        }
        stopTalking();
        a.speaker.stop();
        listening = true;
        clientErrors = 0;
        updateMic();
        listenOnce();
    }

    private void stopListening() {
        listening = false;
        h.removeCallbacks(listenAgain);
        if (rec != null) {
            try {
                rec.cancel();
            } catch (RuntimeException ignored) {
                // already stopped
            }
        }
        updateMic();
    }

    private final Runnable listenAgain = this::listenOnce;

    private void listenOnce() {
        if (!listening || !alive) return;
        if (rec == null) {
            rec = SpeechRecognizer.createSpeechRecognizer(a);
            rec.setRecognitionListener(listener);
        }
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, LANGS[from][2]);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, LANGS[from][2]);
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, a.getPackageName());
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L);
        try {
            rec.startListening(i);
        } catch (RuntimeException e) {
            stopListening();
            via.setText("Could not start the microphone.");
        }
    }

    private void again(long ms) {
        h.removeCallbacks(listenAgain);
        if (listening) h.postDelayed(listenAgain, ms);
    }

    private static String first(Bundle b) {
        ArrayList<String> l = b == null ? null : b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        return l == null || l.isEmpty() ? null : l.get(0);
    }

    private final RecognitionListener listener = new RecognitionListener() {
        @Override
        public void onReadyForSpeech(Bundle params) {
            micLabel.setText("Listening in " + LANGS[from][0] + "… tap to stop");
        }

        @Override
        public void onBeginningOfSpeech() {
        }

        @Override
        public void onRmsChanged(float db) {
            float s = 1f + Math.max(0f, Math.min(10f, db)) / 30f;
            mic.setScaleX(s);
            mic.setScaleY(s);
        }

        @Override
        public void onBufferReceived(byte[] buffer) {
        }

        @Override
        public void onEndOfSpeech() {
            mic.setScaleX(1f);
            mic.setScaleY(1f);
        }

        @Override
        public void onError(int e) {
            if (!listening || !alive) return;
            switch (e) {
                case SpeechRecognizer.ERROR_NO_MATCH:
                case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                    again(150); // silence: keep listening
                    break;
                case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:
                    if (rec != null) rec.cancel();
                    again(600);
                    break;
                case SpeechRecognizer.ERROR_CLIENT:
                    if (++clientErrors < 4) again(500);
                    else stopWith("The microphone stopped. Tap it to start again.");
                    break;
                case SpeechRecognizer.ERROR_NETWORK:
                case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                case SpeechRecognizer.ERROR_SERVER:
                    stopWith("No internet for speech-to-text. Check the connection and tap the microphone again.");
                    break;
                case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                    stopWith("The microphone permission is needed.");
                    break;
                case 12: // ERROR_LANGUAGE_NOT_SUPPORTED (Android 12+)
                case 13: // ERROR_LANGUAGE_UNAVAILABLE
                    stopWith("Speech in " + LANGS[from][0] + " is not available on this phone yet. In the Google app, open Settings › Voice › Languages and add "
                            + LANGS[from][0] + ".");
                    break;
                default:
                    stopWith("Speech-to-text stopped (code " + e + "). Tap the microphone to try again.");
            }
        }

        @Override
        public void onResults(Bundle b) {
            if (!alive) return;
            clientErrors = 0;
            String t = first(b);
            if (t != null && !t.trim().isEmpty()) {
                said.setTextColor(Ui.INK);
                said.setText(t);
                finalLine(t);
            }
            again(250); // keep going until the microphone is tapped again
        }

        @Override
        public void onPartialResults(Bundle b) {
            String t = first(b);
            if (t == null || t.trim().isEmpty() || !alive) return;
            said.setTextColor(Ui.INK);
            said.setText(t);
            h.removeCallbacks(pendingPartial);
            pendingPartial = () -> translateLive(t, false);
            h.postDelayed(pendingPartial, 450);
        }

        @Override
        public void onEvent(int eventType, Bundle params) {
        }
    };

    private void stopWith(String msg) {
        stopListening();
        via.setText(msg);
    }

    // ---- offline languages (ML Kit on the phone) ----

    /** Our language indexes (from, to) whose offline models are not on the phone; empty when both are there. */
    private java.util.List<Integer> missing(java.util.Set<String> have) {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        for (int i : new int[]{from, to}) {
            String c = OnDevice.code(LANGS[i][3]);
            if (c != null && !have.contains(c) && !out.contains(i)) out.add(i);
        }
        return out;
    }

    /** Shows whether this pair works offline, or offers to download it. */
    private void refreshOffline() {
        if (offline == null) return;
        final int f = from, t = to;
        if (f == t || !OnDevice.supported(LANGS[f][3]) || !OnDevice.supported(LANGS[t][3])) {
            offline.setVisibility(android.view.View.GONE);
            return;
        }
        if (downloading) return;
        OnDevice.downloaded(have -> {
            if (!alive || f != from || t != to || downloading) return;
            if (have == null) {
                offline.setVisibility(android.view.View.GONE);
                return;
            }
            java.util.List<Integer> need = missing(have);
            offline.setVisibility(android.view.View.VISIBLE);
            if (need.isEmpty()) {
                offline.setTextColor(0xFF43A047);
                offline.setText("✓ " + LANGS[f][0] + " ↔ " + LANGS[t][0] + " also works offline on this phone");
            } else {
                offline.setTextColor(COLOR);
                offline.setText("⬇ Get " + names(need) + " for offline translation (about " + (need.size() == 1 ? "30 MB)" : "30 MB each)"));
            }
        });
    }

    private static String names(java.util.List<Integer> langs) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < langs.size(); i++) b.append(i == 0 ? "" : " and ").append(LANGS[langs.get(i)][0]);
        return b.toString();
    }

    /** A parent confirms (with the PIN) before the app downloads language models. */
    private void offerDownload() {
        if (downloading) return;
        OnDevice.downloaded(have -> {
            if (!alive || have == null) return;
            final java.util.List<Integer> need = missing(have);
            if (need.isEmpty()) return;
            ParentScreen.askPin(a, "Download " + names(need), () -> new AlertDialog.Builder(a)
                    .setTitle("Translate without internet?")
                    .setMessage("ThinkPhonics will download Google's offline translation for " + names(need) + " (about " + (need.size() == 1 ? "30 MB" : "30 MB each") + "). "
                            + "After that, " + LANGS[from][0] + " ↔ " + LANGS[to][0] + " is translated on this phone, even with no internet.\n\n"
                            + "You can remove downloaded languages in the Parents area.")
                    .setPositiveButton("Download now", (d, w) -> download(need, 0, false))
                    .setNeutralButton("On Wi-Fi only", (d, w) -> download(need, 0, true))
                    .setNegativeButton("Cancel", null)
                    .show());
        });
    }

    private void download(final java.util.List<Integer> langs, final int i, final boolean wifiOnly) {
        if (!alive) {
            downloading = false;
            return;
        }
        if (i >= langs.size()) {
            downloading = false;
            refreshOffline();
            via.setText("Downloaded. These languages now translate on the phone.");
            retranslate();
            return;
        }
        downloading = true;
        offline.setVisibility(android.view.View.VISIBLE);
        offline.setTextColor(0xFF8D6E63);
        offline.setText("⏳ " + (wifiOnly ? "Waiting for Wi-Fi to download " : "Downloading ") + LANGS[langs.get(i)][0]
                + "… (" + (i + 1) + " of " + langs.size() + ", keep this screen open)");
        OnDevice.download(LANGS[langs.get(i)][3], wifiOnly, err -> {
            if (err != null) {
                downloading = false;
                if (alive) {
                    via.setText("Could not download " + LANGS[langs.get(i)][0] + ": " + err);
                    refreshOffline();
                }
                return;
            }
            download(langs, i + 1, wifiOnly);
        });
    }

    // ---- translating ----

    private void finalLine(String text) {
        h.removeCallbacks(pendingPartial);
        translateLive(text, true);
    }

    /** Translates; only the newest request may change the big translation box. Finished lines also go into the history. */
    private void translateLive(final String text, final boolean done) {
        final long my = ++seq;
        final int f = from, t = to;
        Translator.translate(a, text, LANGS[f][3], LANGS[t][3], () -> alive && (done || my == seq), (out, by, note) -> {
            if (my == seq) {
                if (out != null) meant.setText(out);
                via.setText(note != null ? note : by == null ? "" : "Translated by " + by);
                openApp.setVisibility(out == null ? android.view.View.VISIBLE : android.view.View.GONE);
            }
            if (done && out != null) addHistory(text, out, t);
        });
    }

    private void addHistory(String src, final String out, final int lang) {
        LinearLayout row = card(0x33FFFFFF);
        TextView s = small(src, 0xDDFFFFFF);
        s.setTypeface(android.graphics.Typeface.DEFAULT);
        TextView o = Ui.text(a, out, 19, Color.WHITE, true);
        o.setGravity(Gravity.START);
        row.addView(s);
        row.addView(o);
        Ui.click(row, () -> say(out, lang));
        row.setOnLongClickListener(v -> {
            copy(src + "\n" + out);
            return true;
        });
        LinearLayout.LayoutParams l = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
        l.topMargin = Ui.dp(a, 8);
        history.addView(row, 0, l);
        while (history.getChildCount() > 60) history.removeViewAt(history.getChildCount() - 1);
    }

    /** When the app cannot translate by itself: hand the words to Google's Translate app, or its website. */
    private void openInGoogleTranslate(String text) {
        if (text == null || text.trim().isEmpty() || said.getCurrentTextColor() != Ui.INK) return;
        if (listening) stopListening();
        Intent app = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                .setPackage("com.google.android.apps.translate");
        try {
            a.startActivity(app);
            return;
        } catch (RuntimeException notInstalled) {
            // fall through to the website
        }
        try {
            a.startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://translate.google.com/?sl=" + LANGS[from][3]
                    + "&tl=" + LANGS[to][3] + "&op=translate&text=" + android.net.Uri.encode(text))));
        } catch (RuntimeException e) {
            Toast.makeText(a, "No app can open Google Translate", Toast.LENGTH_SHORT).show();
        }
    }

    private void copy(String s) {
        if (s == null || s.trim().isEmpty() || s.equals("…")) return;
        ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("ThinkPhonics translation", s));
        Toast.makeText(a, "Copied", Toast.LENGTH_SHORT).show();
    }

    private void copyAll() {
        StringBuilder b = new StringBuilder();
        for (int i = history.getChildCount() - 1; i >= 0; i--) { // oldest first
            LinearLayout r = (LinearLayout) history.getChildAt(i);
            b.append(((TextView) r.getChildAt(0)).getText()).append('\n').append(((TextView) r.getChildAt(1)).getText()).append("\n\n");
        }
        copy(b.toString().trim());
    }

    // ---- speaking the translation ----

    private void say(String text, int lang) {
        if (text == null || text.trim().isEmpty() || text.equals("…")) return;
        if (listening) stopListening(); // the microphone must not hear the phone
        a.speaker.stop();
        if (tts == null) {
            pendingSay = new String[]{text, String.valueOf(lang)};
            tts = new TextToSpeech(a, st -> {
                ttsReady = st == TextToSpeech.SUCCESS;
                String[] p = pendingSay;
                pendingSay = null;
                if (!ttsReady) Toast.makeText(a, "Text-to-speech is not available on this phone", Toast.LENGTH_LONG).show();
                else if (p != null) say(p[0], Integer.parseInt(p[1]));
            }, a.speaker.hasGoogleEngine() ? Speaker.GOOGLE_TTS : null); // Google's engine speaks the most languages
            return;
        }
        if (!ttsReady) {
            pendingSay = new String[]{text, String.valueOf(lang)};
            return;
        }
        int r = tts.setLanguage(Locale.forLanguageTag(LANGS[lang][2]));
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            Toast.makeText(a, "This phone has no " + LANGS[lang][0] + " voice yet. Opening the voice download screen…", Toast.LENGTH_LONG).show();
            a.installVoice();
            return;
        }
        tts.setSpeechRate(0.9f);
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tr");
    }

    private void stopTalking() {
        if (tts != null && ttsReady) tts.stop();
    }

    private void release() {
        alive = false;
        listening = false;
        h.removeCallbacksAndMessages(null);
        if (rec != null) {
            try {
                rec.destroy();
            } catch (RuntimeException ignored) {
                // already gone
            }
            rec = null;
        }
        if (tts != null) {
            tts.shutdown();
            tts = null;
            ttsReady = false;
        }
        if (mic != null) updateMic();
    }
}
