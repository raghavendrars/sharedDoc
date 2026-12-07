package com.kidslearn.app;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.speech.RecognizerIntent;
import android.util.SparseArray;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Random;
import java.util.TimeZone;

/** Single activity. Each screen is a plain View swapped into the root frame. Also keeps the time log and the daily limit. */
public class MainActivity extends Activity {
    interface Heard {
        void on(ArrayList<String> results);
    }

    interface Result {
        void on(int resultCode, Intent data);
    }

    /** Time categories shown to parents. NONE is not counted (parents area, time-up screen). */
    static final String VIDEO = "video", AUDIO = "audio", QUIZ = "quiz", LEARN = "learn", GAME = "game", NONE = "none";

    FrameLayout root;
    Speaker speaker;
    SharedPreferences prefs;
    Stats stats;
    final Random rnd = new Random();
    /** Stops the camera, microphone or player of the current screen; run when the screen changes or the app is paused. */
    private Runnable cleanup, nextCleanup;
    /** Run when the app comes back to the front, for the screen that is showing (cleared when the screen changes). */
    Runnable resumeHook;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SparseArray<Result> results = new SparseArray<>();
    private final SparseArray<Runnable> perms = new SparseArray<>();
    private boolean atHome, resumed, timeUp;
    private int gen, nextReq = 100;
    private String cat = LEARN;
    private long mark, awaySince;
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            flush();
            checkLimit();
            handler.postDelayed(this, 15000);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("kids", MODE_PRIVATE);
        stats = new Stats(this);
        stats.prune(today());
        speaker = new Speaker(this, prefs.getBoolean("sound", true), prefs.getString("accent", "GB"));
        speaker.setRate(prefs.getFloat("rate", 0.85f));
        speaker.setPitch(prefs.getFloat("pitch", 1.1f));
        for (String l : new String[]{"en", "kn", "hi"}) speaker.setVoice(l, prefs.getString("voice_" + l, null));
        speaker.missing = lang -> offerVoice(lang, false);
        root = new FrameLayout(this);
        setContentView(root);
        Fonts.install(this);
        Glass.init(this);
        home();
    }

    static int today() {
        long now = System.currentTimeMillis();
        return (int) ((now + TimeZone.getDefault().getOffset(now)) / 86400000L);
    }

    void show(View v, boolean isHome, int barColor) {
        show(v, isHome, barColor, LEARN);
    }

    void show(View v, boolean isHome, int barColor, String category) {
        flush();
        cat = category;
        gen++;
        atHome = isHome;
        // run the old screen's cleanup, then keep the one the new screen registered while it was built
        if (cleanup != null) cleanup.run();
        cleanup = nextCleanup;
        nextCleanup = null;
        resumeHook = null;
        speaker.stop();
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(root.getWindowToken(), 0);
        root.removeAllViews();
        root.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Glass.dress(root, v);
        getWindow().setStatusBarColor(Ui.darker(barColor));
        v.setAlpha(0f);
        v.animate().alpha(1f).setDuration(220).start();
    }

    void home() {
        if (timeUp) {
            showTimeUp();
            return;
        }
        if (!prefs.contains("grade")) {
            show(Grade.picker(this), true, Grade.COLOR, NONE);
            return;
        }
        show(HomeScreen.build(this), true, HomeScreen.COLOR, LEARN);
    }

    /** 0 = pre-school / UKG, 1–5 = Class 1–5. */
    int grade() {
        return prefs.getInt("grade", 1);
    }

    /** Read every button aloud before opening it (for children who can't read yet). */
    boolean voiceGuide() {
        return prefs.getBoolean("voiceGuide", grade() <= 1);
    }

    // ---- time log and daily limit ----

    private void flush() {
        long now = SystemClock.elapsedRealtime();
        if (resumed && !timeUp && mark > 0) stats.add(today(), cat, now - mark);
        mark = now;
    }

    int limitMinutes() {
        return prefs.getInt("limit", 0);
    }

    long allowedMs() {
        return (limitMinutes() + stats.bonus(today())) * 60000L;
    }

    /** Time used today in one category, including the screen that is open right now. */
    long liveUsed(String category) {
        long live = resumed && !timeUp && mark > 0 && category.equals(cat) ? SystemClock.elapsedRealtime() - mark : 0;
        return stats.get(today(), category) + live;
    }

    long usedToday() {
        flush();
        return stats.total(today());
    }

    private void checkLimit() {
        if (timeUp || limitMinutes() <= 0) return;
        if (stats.total(today()) >= allowedMs()) {
            timeUp = true;
            showTimeUp();
        }
    }

    private void showTimeUp() {
        show(ParentScreen.timeUp(this), false, ParentScreen.NIGHT, NONE);
    }

    void unlock(int extraMinutes) {
        stats.addBonus(today(), extraMinutes);
        timeUp = false;
        home();
    }

    /** Opens a parent's YouTube link outside the app; the time away is counted as video time. */
    void openVideo(String url) {
        try {
            awaySince = SystemClock.elapsedRealtime();
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            awaySince = 0;
            Toast.makeText(this, "No app on this phone can open the video", Toast.LENGTH_LONG).show();
        }
    }

    /** Opens a web page for parents (not counted as the child's time). */
    void openLink(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No browser found on this phone", Toast.LENGTH_LONG).show();
        }
    }

    // ---- missing Kannada / Hindi voice ----

    private final java.util.Set<String> askedVoice = new java.util.HashSet<>();
    private boolean voiceInstallPending;

    static String langName(String lang) {
        return lang.equals("kn") ? "Kannada" : lang.equals("hi") ? "Hindi" : "English";
    }

    /** Opens a language section: if the phone has no voice for it, offer to install one first. */
    Runnable withVoice(final String lang, final Runnable go) {
        return () -> {
            go.run();
            if (speaker.started() && !speaker.available(lang)) offerVoice(lang, false);
        };
    }

    /**
     * Asks to install the text-to-speech voice for a language. Asked once per app run for each language, unless a parent
     * opens it on purpose (force) from the parents area.
     */
    void offerVoice(final String lang, boolean force) {
        if (isFinishing() || timeUp) return;
        if (!force && (!askedVoice.add(lang) || prefs.getBoolean("noVoiceAsk_" + lang, false))) return;
        final String name = langName(lang);
        boolean google = speaker.hasGoogleEngine();
        android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(this)
                .setTitle("🔈 " + name + " voice is not installed");
        if (google) {
            b.setMessage("To hear " + name + " letters and words, this phone needs the free " + name + " voice from Google.\n\n"
                            + "1. Tap “Install voice”.\n2. Choose " + name + " (India) and tap download.\n3. Come back to ThinkPhonics.\n\n"
                            + "ThinkPhonics uses Google's voice for " + name + " by itself, even if the phone normally uses another voice.")
                    .setPositiveButton("Install voice", (d, w) -> installVoice());
        } else {
            b.setMessage("To hear " + name + " letters and words, this phone needs “Speech Services by Google”, the free app that has "
                            + "Kannada and Hindi voices.\n\n1. Tap “Get Google voices” and install it.\n2. Come back to ThinkPhonics and open "
                            + name + " again.\n3. Tap “Install voice” and download " + name + " (India).\n\n"
                            + "There is no need to change the phone's voice settings: ThinkPhonics uses Google's voice for " + name + " by itself.")
                    .setPositiveButton("Get Google voices", (d, w) -> {
                        voiceInstallPending = true;
                        openStore(Speaker.GOOGLE_TTS);
                    })
                    .setNeutralButton("Phone settings", (d, w) -> installVoice());
        }
        b.setNegativeButton(force ? "Close" : "Not now", null).show();
    }

    /** Opens the "install voice data" screen of Google's voice engine (or the phone's own), else the phone's voice settings. */
    void installVoice() {
        voiceInstallPending = true;
        Intent i = new Intent(android.speech.tts.TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA);
        String engine = speaker.hasGoogleEngine() ? Speaker.GOOGLE_TTS : speaker.engine();
        if (engine != null) i.setPackage(engine);
        try {
            startActivity(i);
            return;
        } catch (ActivityNotFoundException | SecurityException ignored) {
        }
        try {
            startActivity(new Intent("com.android.settings.TTS_SETTINGS"));
            return;
        } catch (ActivityNotFoundException | SecurityException ignored) {
        }
        try {
            startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Open Settings › Text-to-speech on the phone to add the voice", Toast.LENGTH_LONG).show();
        }
    }

    private void openStore(String pkg) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + pkg)));
        } catch (ActivityNotFoundException e) {
            openLink("https://play.google.com/store/apps/details?id=" + pkg);
        }
    }

    // ---- small helpers for screens ----

    /** Called while a screen is being built: stops its camera, microphone, player or read-along when the child leaves it. */
    void onLeave(Runnable r) {
        nextCleanup = r;
    }

    /** Language tag for voice typing in the chosen English accent, e.g. "en-GB". */
    String enTag() {
        String acc = prefs.getString("accent", "GB");
        return "en-" + acc;
    }

    /** Runs r after ms, unless the child has moved to another screen meanwhile. */
    void later(long ms, final Runnable r) {
        final int g = gen;
        handler.postDelayed(() -> {
            if (g == gen && !isFinishing()) r.run();
        }, ms);
    }

    int stars() {
        return prefs.getInt("stars", 0);
    }

    void addStars(int n) {
        prefs.edit().putInt("stars", stars() + n).apply();
        View pill = root.findViewWithTag("stars");
        if (pill instanceof TextView) {
            ((TextView) pill).setText("⭐ " + stars());
            Ui.bounce(pill);
        }
    }

    void confetti() {
        root.addView(new ConfettiView(this), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    void forResult(Intent i, String failMessage, Result cb) {
        int req = nextReq++;
        results.put(req, cb);
        try {
            startActivityForResult(i, req);
        } catch (ActivityNotFoundException | SecurityException e) {
            results.remove(req);
            Toast.makeText(this, failMessage, Toast.LENGTH_LONG).show();
        }
    }

    void withPermission(String perm, Runnable granted) {
        if (checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED) {
            granted.run();
            return;
        }
        int req = nextReq++;
        perms.put(req, granted);
        requestPermissions(new String[]{perm}, req);
    }

    /** Opens the phone's own voice-typing box so the child can say a word; the words it heard come back to cb. */
    void listen(String languageTag, String hint, final Heard cb) {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag);
        i.putExtra(RecognizerIntent.EXTRA_PROMPT, hint);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
        speaker.stop();
        forResult(i, "Voice typing is not available on this phone", (code, data) -> {
            ArrayList<String> list = data == null ? null : data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (code == RESULT_OK && list != null && !list.isEmpty()) cb.on(list);
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        Result cb = results.get(requestCode);
        results.remove(requestCode);
        if (cb != null) cb.on(resultCode, data);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grants) {
        Runnable r = perms.get(requestCode);
        perms.remove(requestCode);
        if (r == null) return;
        if (grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED) r.run();
        else Toast.makeText(this, "Permission is needed for this", Toast.LENGTH_LONG).show();
    }

    @Override
    public void onBackPressed() {
        if (timeUp) moveTaskToBack(true);
        else if (atHome) super.onBackPressed();
        else home();
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        long now = SystemClock.elapsedRealtime();
        if (awaySince > 0) {
            stats.add(today(), VIDEO, Math.min(now - awaySince, 2 * 3600000L));
            awaySince = 0;
        }
        mark = now;
        if (voiceInstallPending) {
            // a newly downloaded voice is only seen after the voice engine starts again
            voiceInstallPending = false;
            askedVoice.clear();
            speaker.restart();
        }
        if (resumeHook != null) resumeHook.run();
        checkLimit();
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, 15000);
    }

    @Override
    protected void onPause() {
        flush();
        resumed = false;
        handler.removeCallbacks(tick);
        speaker.stop();
        if (cleanup != null) cleanup.run();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (cleanup != null) cleanup.run();
        speaker.shutdown();
        super.onDestroy();
    }
}
