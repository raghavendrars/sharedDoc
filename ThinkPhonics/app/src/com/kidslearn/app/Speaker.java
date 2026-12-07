package com.kidslearn.app;

import android.content.Context;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Speaks with the phone's own text-to-speech voice (English in one chosen accent, Kannada, Hindi), plays right/wrong
 * tones, tells the talking face when it speaks, and reports which word is being read (for read-along).
 * <p>
 * Many phones use their maker's voice engine, which often has no Kannada or Hindi. When the phone's main engine cannot
 * speak a language, the Speaker looks through the other voice engines on the phone (usually "Speech Services by
 * Google") and speaks that language with the first one that can, without the parent changing any phone settings.
 */
final class Speaker implements TextToSpeech.OnInitListener {
    /** Google's voice engine, which has Kannada and Hindi voices. */
    static final String GOOGLE_TTS = "com.google.android.tts";

    interface Talk {
        void talking(boolean on);
    }

    interface Track {
        void range(String id, int start, int end);

        void done(String id);
    }

    interface Missing {
        void voice(String lang);
    }

    boolean on;
    Talk talk;
    Track track;
    /** Told (on the main thread) when a language has no installed voice, so the app can offer to install one. */
    Missing missing;
    private boolean initDone;
    private Context ctx;
    private String accent;
    private TextToSpeech tts;
    private boolean ready;
    private String current = "";
    private ToneGenerator tone;
    private int seq;
    private final Handler main = new Handler(Looper.getMainLooper());

    /** A second voice engine used for the Indian languages the main engine lacks; altLangs lists what it can speak. */
    private TextToSpeech alt;
    private String altEngine, altCurrent = "";
    private final Set<String> altLangs = new HashSet<>();
    private boolean probing;
    /** Engine that spoke last, so stop() silences the right one. */
    private TextToSpeech last;
    private int generation;

    Speaker(Context c, boolean on, String accent) {
        this.ctx = c.getApplicationContext();
        this.on = on;
        this.accent = accent;
        try {
            tts = new TextToSpeech(c.getApplicationContext(), this);
        } catch (RuntimeException e) {
            tts = null;
        }
        try {
            tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 60);
        } catch (RuntimeException e) {
            tone = null;
        }
    }

    /** "GB", "US" or "IN": the one English accent used everywhere in the app. */
    static Locale english(String accent) {
        if ("US".equals(accent)) return Locale.US;
        if ("IN".equals(accent)) return new Locale("en", "IN");
        return Locale.UK;
    }

    void setAccent(String accent) {
        this.accent = accent;
        current = "";
    }

    private float rate = 0.85f, pitch = 1.1f;
    private final java.util.Map<String, String> voiceNames = new java.util.HashMap<>();

    void setRate(float r) {
        rate = r;
        if (tts != null && ready) tts.setSpeechRate(r);
    }

    void setPitch(float p) {
        pitch = p;
        if (tts != null && ready) tts.setPitch(p);
    }

    /** A chosen installed voice for "en", "kn" or "hi" (null = the phone's default). */
    void setVoice(String lang, String name) {
        if (name == null || name.isEmpty()) voiceNames.remove(lang);
        else voiceNames.put(lang, name);
        current = "";
        altCurrent = "";
    }

    /** Names of the installed voices for a language (empty until the voice engine is ready). */
    java.util.List<String> voices(String lang) {
        java.util.List<String> out = new java.util.ArrayList<>();
        if (tts == null || !ready) return out;
        TextToSpeech t = !lang.equals("en") && !mainHas(lang) && altLangs.contains(lang) ? alt : tts;
        String want = lang.equals("en") ? "en" : lang;
        try {
            for (android.speech.tts.Voice v : t.getVoices()) {
                if (v.getLocale() == null || !want.equals(v.getLocale().getLanguage())) continue;
                if (lang.equals("en") && !v.getLocale().getCountry().equals(english(accent).getCountry())) continue;
                if (v.getFeatures() != null && v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)) continue;
                out.add(v.getName());
            }
        } catch (RuntimeException ignored) {
        }
        java.util.Collections.sort(out);
        return out;
    }

    private void applyVoice(TextToSpeech t, String lang) {
        String name = voiceNames.get(lang);
        if (name == null) return;
        try {
            for (android.speech.tts.Voice v : t.getVoices())
                if (v.getName().equals(name)) {
                    t.setVoice(v);
                    return;
                }
        } catch (RuntimeException ignored) {
        }
    }

    @Override
    public void onInit(int status) {
        initDone = true;
        if (status != TextToSpeech.SUCCESS || tts == null) return;
        try {
            tts.setSpeechRate(rate);
            tts.setPitch(pitch);
            ready = use("en");
            listen(tts);
            if (!mainHas("kn") || !mainHas("hi")) findOtherEngine();
        } catch (RuntimeException e) {
            ready = false;
        }
    }

    private void listen(TextToSpeech t) {
        t.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override
            public void onStart(String id) {
                post(!id.startsWith("gap"));
            }

            @Override
            public void onDone(final String id) {
                post(false);
                main.post(() -> {
                    if (track != null) track.done(id);
                });
            }

            @Override
            public void onError(String id) {
                post(false);
            }

            @Override
            public void onStop(String id, boolean interrupted) {
                post(false);
            }

            @Override
            public void onRangeStart(final String id, final int start, final int end, int frame) {
                main.post(() -> {
                    if (track != null) track.range(id, start, end);
                });
            }
        });
    }

    private static Locale indian(String lang) {
        return new Locale(lang, "IN");
    }

    private boolean mainHas(String lang) {
        try {
            return tts != null && ready && ok(tts.isLanguageAvailable(indian(lang)));
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Tries the phone's other voice engines (Google's first) for Kannada and Hindi. */
    private void findOtherEngine() {
        if (probing || tts == null) return;
        List<String> engines = new ArrayList<>();
        String def = engine();
        try {
            for (TextToSpeech.EngineInfo e : tts.getEngines())
                if (!e.name.equals(def)) {
                    if (e.name.equals(GOOGLE_TTS)) engines.add(0, e.name);
                    else engines.add(e.name);
                }
        } catch (RuntimeException ignored) {
        }
        if (engines.isEmpty()) return;
        probing = true;
        probe(engines, 0, generation);
    }

    private void probe(final List<String> engines, final int i, final int gen) {
        if (i >= engines.size() || gen != generation) {
            probing = false;
            return;
        }
        final String pkg = engines.get(i);
        final TextToSpeech[] box = new TextToSpeech[1];
        try {
            box[0] = new TextToSpeech(ctx, status -> main.post(() -> {
                TextToSpeech t = box[0];
                if (t == null) return;
                Set<String> can = new HashSet<>();
                if (status == TextToSpeech.SUCCESS && gen == generation) {
                    for (String l : new String[]{"kn", "hi"}) {
                        try {
                            if (!mainHas(l) && ok(t.isLanguageAvailable(indian(l)))) can.add(l);
                        } catch (RuntimeException ignored) {
                        }
                    }
                }
                if (can.isEmpty()) {
                    try {
                        t.shutdown();
                    } catch (RuntimeException ignored) {
                    }
                    probe(engines, i + 1, gen);
                    return;
                }
                alt = t;
                altEngine = pkg;
                altCurrent = "";
                altLangs.clear();
                altLangs.addAll(can);
                listen(t);
                probing = false;
            }), pkg);
        } catch (RuntimeException e) {
            probe(engines, i + 1, gen);
        }
    }

    private void post(final boolean v) {
        main.post(() -> {
            if (talk != null) talk.talking(v);
        });
    }

    private static boolean ok(int result) {
        return result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED;
    }

    /** Switches the voice. English uses the chosen accent, falling back to any English voice. */
    private boolean use(String lang) {
        boolean good;
        if (lang.equals("en")) good = ok(tts.setLanguage(english(accent))) || ok(tts.setLanguage(Locale.ENGLISH));
        else good = ok(tts.setLanguage(indian(lang)));
        if (good) {
            current = lang;
            applyVoice(tts, lang);
            tts.setSpeechRate(rate);
            tts.setPitch(pitch);
        }
        return good;
    }

    /** The engine to speak this language with, already switched to it; null if none can. */
    private TextToSpeech engineFor(String lang) {
        if (lang.equals(current) || use(lang)) return tts;
        if (alt != null && altLangs.contains(lang)) {
            try {
                if (!lang.equals(altCurrent)) {
                    if (!ok(alt.setLanguage(indian(lang)))) return null;
                    altCurrent = lang;
                    applyVoice(alt, lang);
                }
                alt.setSpeechRate(rate);
                alt.setPitch(pitch);
                return alt;
            } catch (RuntimeException e) {
                return null;
            }
        }
        return null;
    }

    /** Stops whichever engine is not about to speak, so two voices never talk at once. */
    private void hush(TextToSpeech next) {
        if (last != null && last != next) {
            try {
                last.stop();
            } catch (RuntimeException ignored) {
            }
        }
        last = next;
    }

    void say(String s) {
        say(s, "en");
    }

    /** Returns false only when the phone has no voice for that language; true otherwise (including when sound is off). */
    boolean say(String s, String lang) {
        return speak(s, lang, "u" + (seq++));
    }

    /** Speaks and returns the id that read-along callbacks will carry, or null if nothing was spoken. */
    String sayTracked(String s) {
        return sayTracked(s, "en");
    }

    String sayTracked(String s, String lang) {
        String id = "t" + (seq++);
        return speak(s, lang, id) && on && ready ? id : null;
    }

    private void tellMissing(final String lang) {
        main.post(() -> {
            if (missing != null) missing.voice(lang);
        });
    }

    /** True when the phone can speak this language (or the voice engine hasn't started yet, so we can't tell). */
    boolean available(String lang) {
        if (tts == null) return !initDone;
        if (!ready) return !initDone;
        if (lang.equals("en")) return true;
        if (altLangs.contains(lang)) return true;
        return mainHas(lang) || probing;
    }

    /** True once the voice engine has finished starting (or failed to start). */
    boolean started() {
        return initDone;
    }

    /** Package name of the phone's text-to-speech engine, or null. */
    String engine() {
        try {
            return tts == null ? null : tts.getDefaultEngine();
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** The extra engine used for Kannada/Hindi (null when the main engine has them or none was found). */
    String helperEngine() {
        return alt == null ? null : altEngine;
    }

    /** True when Google's voice engine is installed on the phone. */
    boolean hasGoogleEngine() {
        try {
            if (tts != null) for (TextToSpeech.EngineInfo e : tts.getEngines()) if (e.name.equals(GOOGLE_TTS)) return true;
        } catch (RuntimeException ignored) {
        }
        try {
            ctx.getPackageManager().getPackageInfo(GOOGLE_TTS, 0);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Starts the voice engines again, e.g. after the parent installed a new voice. */
    void restart() {
        generation++;
        probing = false;
        for (TextToSpeech t : new TextToSpeech[]{tts, alt}) {
            if (t == null) continue;
            try {
                t.shutdown();
            } catch (RuntimeException ignored) {
            }
        }
        alt = null;
        altLangs.clear();
        altCurrent = "";
        last = null;
        ready = false;
        initDone = false;
        current = "";
        try {
            tts = new TextToSpeech(ctx, this);
        } catch (RuntimeException e) {
            tts = null;
            initDone = true;
        }
    }

    private boolean speak(String s, String lang, String id) {
        if (!on || s == null || s.isEmpty()) return true;
        if (!ready) {
            if (initDone && !lang.equals("en")) tellMissing(lang);
            return lang.equals("en");
        }
        try {
            TextToSpeech t = engineFor(lang);
            if (t == null) {
                use("en");
                tellMissing(lang);
                return false;
            }
            hush(t);
            t.speak(s, TextToSpeech.QUEUE_FLUSH, null, id);
        } catch (RuntimeException ignored) {
        }
        return true;
    }

    /** Speaks the lines one after another with a pause after each. */
    boolean sayLines(List<String> lines, String lang, int gapMs) {
        if (!on || lines.isEmpty()) return true;
        if (!ready) {
            if (initDone && !lang.equals("en")) tellMissing(lang);
            return lang.equals("en");
        }
        try {
            TextToSpeech t = engineFor(lang);
            if (t == null) {
                use("en");
                tellMissing(lang);
                return false;
            }
            hush(t);
            for (int i = 0; i < lines.size(); i++) {
                t.speak(lines.get(i), i == 0 ? TextToSpeech.QUEUE_FLUSH : TextToSpeech.QUEUE_ADD, null, "u" + (seq++));
                if (gapMs > 0 && i < lines.size() - 1) t.playSilentUtterance(gapMs, TextToSpeech.QUEUE_ADD, "gap" + (seq++));
            }
        } catch (RuntimeException ignored) {
        }
        return true;
    }

    void good() {
        beep(ToneGenerator.TONE_PROP_ACK);
    }

    void bad() {
        beep(ToneGenerator.TONE_PROP_NACK);
    }

    private void beep(int type) {
        if (!on || tone == null) return;
        try {
            tone.startTone(type, 180);
        } catch (RuntimeException ignored) {
        }
    }

    void stop() {
        for (TextToSpeech t : new TextToSpeech[]{tts, alt}) {
            if (t == null || (t == tts && !ready)) continue;
            try {
                t.stop();
            } catch (RuntimeException ignored) {
            }
        }
        post(false);
    }

    void shutdown() {
        generation++;
        for (TextToSpeech t : new TextToSpeech[]{tts, alt}) {
            if (t == null) continue;
            try {
                t.shutdown();
            } catch (RuntimeException ignored) {
            }
        }
        if (tone != null) tone.release();
    }
}
