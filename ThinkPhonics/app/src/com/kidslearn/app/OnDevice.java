package com.kidslearn.app;

import android.os.Handler;
import android.os.Looper;

import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.common.model.RemoteModelManager;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.TranslateRemoteModel;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.TranslatorOptions;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Translation on the phone itself with Google ML Kit: free, no key, and it works without internet once the two languages'
 * models are downloaded (about 30 MB each, kept by the phone until removed in the Parents area). Not every language
 * has a model: Malayalam, Punjabi and Odia, for example, do not.
 */
final class OnDevice {
    interface Done {
        /** error is null on success. */
        void on(String error);
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static com.google.mlkit.nl.translate.Translator client;
    private static String clientPair = "";

    private OnDevice() {
    }

    /** ML Kit's code for one of our language codes, or null when it has no model for it. */
    static String code(String lang) {
        String l = lang.equals("zh-CN") ? "zh" : lang;
        try {
            return TranslateLanguage.fromLanguageTag(l);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    static boolean supported(String lang) {
        return code(lang) != null;
    }

    /** Languages whose models are on the phone (blocking: call off the main thread). */
    static Set<String> downloadedNow() throws Exception {
        Set<TranslateRemoteModel> models = Tasks.await(RemoteModelManager.getInstance().getDownloadedModels(TranslateRemoteModel.class),
                20, TimeUnit.SECONDS);
        Set<String> out = new HashSet<>();
        for (TranslateRemoteModel m : models) out.add(m.getLanguage());
        return out;
    }

    /** True when both languages can be translated on the phone right now (blocking). */
    static boolean ready(String from, String to) {
        String f = code(from), t = code(to);
        if (f == null || t == null) return false;
        try {
            Set<String> have = downloadedNow();
            return have.contains(f) && have.contains(t);
        } catch (Exception | LinkageError e) {
            return false;
        }
    }

    /** Translates on the phone (blocking). Both models must already be downloaded. */
    static synchronized String translate(String text, String from, String to) throws Exception {
        String pair = code(from) + ">" + code(to);
        if (client == null || !pair.equals(clientPair)) {
            if (client != null) client.close();
            client = Translation.getClient(new TranslatorOptions.Builder()
                    .setSourceLanguage(code(from)).setTargetLanguage(code(to)).build());
            clientPair = pair;
        }
        return Tasks.await(client.translate(text), 30, TimeUnit.SECONDS);
    }

    /** Downloads a language's model; answers on the main thread. */
    static void download(String lang, boolean wifiOnly, Done cb) {
        String c = code(lang);
        if (c == null) {
            cb.on("there is no offline model for this language");
            return;
        }
        try {
            DownloadConditions.Builder b = new DownloadConditions.Builder();
            if (wifiOnly) b.requireWifi();
            RemoteModelManager.getInstance().download(new TranslateRemoteModel.Builder(c).build(), b.build())
                    .addOnSuccessListener(v -> MAIN.post(() -> cb.on(null)))
                    .addOnFailureListener(e -> MAIN.post(() -> cb.on(e.getMessage() == null ? "download failed" : e.getMessage())));
        } catch (RuntimeException | LinkageError e) {
            cb.on("offline translation is not available on this phone");
        }
    }

    /** Removes a language's model from the phone; answers on the main thread. */
    static void delete(String lang, Done cb) {
        String c = code(lang);
        if (c == null) {
            cb.on(null);
            return;
        }
        try {
            synchronized (OnDevice.class) {
                if (client != null) {
                    client.close();
                    client = null;
                    clientPair = "";
                }
            }
            RemoteModelManager.getInstance().deleteDownloadedModel(new TranslateRemoteModel.Builder(c).build())
                    .addOnSuccessListener(v -> MAIN.post(() -> cb.on(null)))
                    .addOnFailureListener(e -> MAIN.post(() -> cb.on(e.getMessage())));
        } catch (RuntimeException | LinkageError e) {
            cb.on(e.getMessage());
        }
    }

    /** The phone's downloaded languages, answered on the main thread (null if ML Kit is unavailable). */
    static void downloaded(java.util.function.Consumer<Set<String>> cb) {
        new Thread(() -> {
            Set<String> s;
            try {
                s = downloadedNow();
            } catch (Exception | LinkageError e) {
                s = null;
            }
            final Set<String> r = s;
            MAIN.post(() -> cb.accept(r));
        }).start();
    }
}
