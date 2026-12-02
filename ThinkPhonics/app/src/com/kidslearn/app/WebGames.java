package com.kidslearn.app;

import android.annotation.SuppressLint;
import android.graphics.Color;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;


/**
 * Games from the former Kids Learn app, merged into ThinkPhonics. They are web pages in assets/www, shown one game at a
 * time in a WebView (index.html#play=<game>). ThinkPhonics stays in charge: its voice speaks, its stars are shared, its
 * time limit and PIN apply, and leaving a game comes back here.
 */
final class WebGames {
    static final int GAMES_COLOR = 0xFF00897B;
    static final int SPELL_COLOR = 0xFFF9A825;

    /** web screen name, icon, title */
    private static final String[][] GAMES = {
            {"mathhero", "🦸", "Math Hero"}, {"blockfit", "🟪", "Block Fit"}, {"shapes", "🔷", "Shape Puzzles"},
            {"chef", "🧑‍🍳", "Little Chef"}, {"monster", "👾", "Feed the Monster"}, {"memory", "🃏", "Memory Match"},
            {"town", "🏡", "Pretend Town"}, {"explore", "🔭", "Explore Science"}, {"riddles", "🤔", "Riddles & Jokes"},
            {"move", "🤸", "Move Break"}};
    private static final String[][] SPELLING = {{"spell", "🐝", "Spelling Bee"}, {"typing", "⌨️", "Typing Fun"}};

    private WebGames() {
    }

    static Runnable games(final MainActivity a) {
        return menu(a, "🎮 Games corner", GAMES_COLOR, GAMES, MainActivity.LEARN);
    }

    static Runnable spelling(final MainActivity a) {
        return menu(a, "🐝 Spelling & typing", SPELL_COLOR, SPELLING, MainActivity.QUIZ);
    }

    private static Runnable menu(final MainActivity a, final String title, final int color, final String[][] list, final String category) {
        return () -> {
            final Runnable[] self = new Runnable[1];
            String[] labels = new String[list.length];
            Runnable[] go = new Runnable[list.length];
            for (int i = 0; i < list.length; i++) {
                final String game = list[i][0];
                labels[i] = list[i][1] + "  " + list[i][2];
                go[i] = () -> open(a, game, color, category, self[0]);
            }
            self[0] = HomeScreen.menu(a, title, color, labels, go);
            self[0].run();
        };
    }

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    private static void open(final MainActivity a, String game, int color, String category, final Runnable back) {
        final WebView web = new WebView(a);
        web.setBackgroundColor(Color.WHITE);
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setAllowFileAccess(true);
        ws.setMediaPlaybackRequiresUserGesture(false);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                // the games only use their own pages; anything else would leave the child's safe space
                return !"file".equals(req.getUrl().getScheme());
            }
        });
        final Bridge bridge = new Bridge(a, web, back);
        web.addJavascriptInterface(bridge, "Android");
        web.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                // the child moved to another screen: free the page and its timers once it is fully off screen
                bridge.alive = false;
                new android.os.Handler(android.os.Looper.getMainLooper()).post(web::destroy);
            }
        });
        // pause the game's timers and voice when the app goes to the background (onLeave also runs then)
        a.onLeave(() -> {
            a.speaker.stop();
            web.onPause();
            web.pauseTimers();
        });
        a.show(web, false, color, category);
        a.resumeHook = () -> {
            web.onResume();
            web.resumeTimers();
        };
        web.resumeTimers();
        web.loadUrl("file:///android_asset/www/index.html#play=" + game + "&cls=" + Math.max(1, a.grade()));
    }

    /** What the game pages can ask ThinkPhonics to do (window.Android in the page). Called on a background thread. */
    static final class Bridge {
        private final MainActivity a;
        private final WebView web;
        private final Runnable back;
        volatile boolean alive = true;
        private String speaking;
        private int speakingJs;

        Bridge(MainActivity a, WebView web, Runnable back) {
            this.a = a;
            this.web = web;
            this.back = back;
        }

        private void js(final String code) {
            a.runOnUiThread(() -> {
                if (alive) web.evaluateJavascript(code, null);
            });
        }

        private static String lang(String tag) {
            if (tag != null && tag.startsWith("kn")) return "kn";
            if (tag != null && tag.startsWith("hi")) return "hi";
            return "en";
        }

        @JavascriptInterface
        public void speak(final String text, final String langTag, final double rate, final int id) {
            a.runOnUiThread(() -> {
                if (!alive) return;
                a.speaker.track = new Speaker.Track() {
                    @Override
                    public void range(String sid, int start, int end) {
                    }

                    @Override
                    public void done(String sid) {
                        if (sid.equals(speaking)) js("window.onTtsDone&&window.onTtsDone(" + speakingJs + ")");
                    }
                };
                speakingJs = id;
                speaking = a.speaker.sayTracked(text, lang(langTag));
                // sound off or no voice: tell the page at once so it doesn't wait
                if (speaking == null) js("window.onTtsDone&&window.onTtsDone(" + id + ")");
            });
        }

        @JavascriptInterface
        public void stopSpeak() {
            a.runOnUiThread(() -> a.speaker.stop());
        }

        @JavascriptInterface
        public boolean canListen() {
            return false;
        }

        @JavascriptInterface
        public void listen(String lang) {
            js("window.onSpeechError&&window.onSpeechError('unsupported')");
        }

        @JavascriptInterface
        public void exportData(String json, String fileName) {
            js("window.onExportDone&&window.onExportDone(false)");
        }

        @JavascriptInterface
        public void saveFile(String base64, String fileName, String mime) {
            a.runOnUiThread(() -> Toast.makeText(a, "Saving isn't available here", Toast.LENGTH_SHORT).show());
            js("window.onExportDone&&window.onExportDone(false)");
        }

        @JavascriptInterface
        public void importData() {
            js("window.onImport&&window.onImport(null)");
        }

        @JavascriptInterface
        public int stars() {
            return a.stars();
        }

        @JavascriptInterface
        public void addStars(final int n) {
            if (n <= 0 || n > 20) return;
            a.runOnUiThread(() -> {
                if (alive) a.addStars(n);
            });
        }

        /** The child left the game (its back button): return to the ThinkPhonics menu it came from. */
        @JavascriptInterface
        public void exit() {
            a.runOnUiThread(() -> {
                if (!alive) return;
                alive = false;
                a.speaker.stop();
                if (back != null) back.run();
                else a.home();
            });
        }
    }
}
