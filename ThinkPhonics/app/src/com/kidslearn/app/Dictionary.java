package com.kidslearn.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Offline English-to-English dictionary: about 62,000 words with meanings, examples, words that mean the same and
 * opposites, from WordNet 3.0 (Princeton University; licence in assets/dict/LICENSE-WordNet.txt), trimmed and filtered
 * for children by tools/DictBuild.java. Words that are also in the word bank show their picture and Kannada and Hindi.
 */
final class Dictionary {
    static final int COLOR = 0xFF1565C0;
    private static final String[] POS_NAME = {"n", "noun · a naming word", "v", "verb · a doing word", "a", "adjective · a describing word",
            "r", "adverb · tells how, when or where"};

    private Dictionary() {
    }

    // ---------- data ----------

    /** One meaning of a word. */
    static final class Sense {
        final String pos, meaning, example;
        final String[] same, opposite;

        Sense(String raw) {
            String[] p = raw.split("\\|", -1);
            pos = p[0];
            meaning = p.length > 1 ? p[1] : "";
            example = p.length > 2 ? p[2] : "";
            same = p.length > 3 && !p[3].isEmpty() ? p[3].split(",") : new String[0];
            opposite = p.length > 4 && !p[4].isEmpty() ? p[4].split(",") : new String[0];
        }

        String posName() {
            for (int i = 0; i < POS_NAME.length; i += 2) if (POS_NAME[i].equals(pos)) return POS_NAME[i + 1];
            return "";
        }
    }

    /** The last few letters' word lists (a.txt … z.txt), each sorted, kept while the dictionary is in use. */
    private static final Map<Character, String[]> LETTERS = new LinkedHashMap<Character, String[]>(8, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Character, String[]> e) {
            return size() > 4;
        }
    };
    private static Map<String, String> forms;
    private static final int[] SIZES = new int[26];

    private static synchronized String[] letter(Context c, char ch) {
        if (ch < 'a' || ch > 'z') return new String[0];
        String[] lines = LETTERS.get(ch);
        if (lines != null) return lines;
        List<String> out = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getAssets().open("dict/" + ch + ".txt"), StandardCharsets.UTF_8), 65536)) {
            for (String l; (l = r.readLine()) != null; ) if (!l.isEmpty()) out.add(l);
        } catch (Exception ignored) {
            // a missing letter file just means no words for it
        }
        lines = out.toArray(new String[0]);
        LETTERS.put(ch, lines);
        SIZES[ch - 'a'] = lines.length;
        return lines;
    }

    private static String head(String line) {
        int t = line.indexOf('\t');
        return t < 0 ? line : line.substring(0, t);
    }

    /** Index of the first line whose word is >= w. */
    private static int lower(String[] lines, String w) {
        int lo = 0, hi = lines.length;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (head(lines[mid]).compareTo(w) < 0) lo = mid + 1;
            else hi = mid;
        }
        return lo;
    }

    /** The dictionary line for exactly this headword, or null. */
    static String line(Context c, String w) {
        if (w == null || w.isEmpty()) return null;
        String[] lines = letter(c, w.charAt(0));
        int i = lower(lines, w);
        return i < lines.length && head(lines[i]).equals(w) ? lines[i] : null;
    }

    static List<Sense> senses(String line) {
        List<Sense> out = new ArrayList<>();
        if (line == null) return out;
        String[] p = line.split("\t");
        for (int i = 1; i < p.length; i++) out.add(new Sense(p[i]));
        return out;
    }

    private static synchronized Map<String, String> forms(Context c) {
        if (forms != null) return forms;
        forms = new HashMap<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getAssets().open("dict/forms.txt"), StandardCharsets.UTF_8))) {
            for (String l; (l = r.readLine()) != null; ) {
                int s = l.indexOf(' ');
                if (s > 0) forms.put(l.substring(0, s), l.substring(s + 1));
            }
        } catch (Exception ignored) {
        }
        return forms;
    }

    /** The headword for what was typed: the word itself, or its plain form ("mice" → mouse, "running" → run). */
    static String find(Context c, String typed) {
        String w = typed == null ? "" : typed.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
        if (w.isEmpty()) return null;
        if (line(c, w) != null) return w;
        String f = forms(c).get(w);
        if (f != null && line(c, f) != null) return f;
        // WordNet's ending rules (morphy), plus doubled letters (running → run, stopped → stop)
        String[][] rules = {{"ies", "y"}, {"ses", "s"}, {"xes", "x"}, {"zes", "z"}, {"ches", "ch"}, {"shes", "sh"}, {"men", "man"},
                {"es", "e"}, {"es", ""}, {"s", ""}, {"ied", "y"}, {"ed", "e"}, {"ed", ""}, {"ing", "e"}, {"ing", ""}, {"iest", "y"},
                {"ier", "y"}, {"est", "e"}, {"est", ""}, {"er", "e"}, {"er", ""}, {"ily", "y"}, {"ly", ""}};
        for (String[] r : rules) {
            if (!w.endsWith(r[0]) || w.length() <= r[0].length() + 1) continue;
            String base = w.substring(0, w.length() - r[0].length());
            if (line(c, base + r[1]) != null) return base + r[1];
            int n = base.length();
            if (r[1].isEmpty() && n > 2 && base.charAt(n - 1) == base.charAt(n - 2) && line(c, base.substring(0, n - 1)) != null)
                return base.substring(0, n - 1);
        }
        return null;
    }

    /** Words that start with p (at most max). */
    static List<String> starting(Context c, String p, int max) {
        List<String> out = new ArrayList<>();
        p = p.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
        if (p.isEmpty()) return out;
        String[] lines = letter(c, p.charAt(0));
        for (int i = lower(lines, p); i < lines.length && out.size() < max; i++) {
            String h = head(lines[i]);
            if (!h.startsWith(p)) break;
            out.add(h);
        }
        return out;
    }

    /** Close words for something not found: the longest beginning that has words. */
    static List<String> close(Context c, String typed, int max) {
        String w = typed.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
        for (int n = w.length() - 1; n >= 2; n--) {
            List<String> s = starting(c, w.substring(0, n), max);
            if (!s.isEmpty()) return s;
        }
        return new ArrayList<>();
    }

    /** Word-bank words (pictures, Kannada, Hindi) that the dictionary also has: the "children's words". */
    static synchronized List<WordsData.Word> kidWords(Context c) {
        if (kids != null) return kids;
        List<WordsData.Word> all = new ArrayList<>(WordsData.bank(c));
        all.sort((x, y) -> x.en.compareTo(y.en)); // letter by letter, so each letter file is read once
        List<WordsData.Word> out = new ArrayList<>();
        for (WordsData.Word w : all)
            if (w.en.matches("[a-z]{3,12}") && !w.pic.isEmpty() && line(c, w.en) != null) out.add(w);
        kids = out;
        return out;
    }

    private static List<WordsData.Word> kids;

    private static WordsData.Word bankWord(Context c, String en) {
        for (WordsData.Word w : WordsData.bank(c)) if (w.en.equalsIgnoreCase(en)) return w;
        return null;
    }

    /**
     * The meaning a child should see first. The dictionary is built with that one first (tools/dict-first.txt picks it for
     * the picture words), so this is the first meaning; quizzes hide the word itself with "___".
     */
    static Sense mainSense(String word, List<Sense> senses) {
        return senses.isEmpty() ? null : senses.get(0);
    }

    // ---------- screen ----------

    static Runnable open(final MainActivity a) {
        return () -> new Screen(a).show();
    }

    private static final class Screen {
        final MainActivity a;
        LinearLayout content;
        EditText field;
        ScrollView scroll;
        boolean typingQuiet;

        Screen(MainActivity a) {
            this.a = a;
        }

        void show() {
            LinearLayout page = WordPlay.page(a, "📖 Dictionary", COLOR);
            LinearLayout bar = new LinearLayout(a);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            int p = Ui.dp(a, 12);
            bar.setPadding(p, 0, p, Ui.dp(a, 8));
            field = new EditText(a);
            field.setHint("Type a word…");
            field.setSingleLine(true);
            field.setTextSize(20);
            field.setTextColor(Ui.INK);
            field.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
            field.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            field.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 26)));
            field.setPadding(Ui.dp(a, 18), Ui.dp(a, 10), Ui.dp(a, 18), Ui.dp(a, 10));
            bar.addView(field, Ui.lp(0, Ui.WRAP, 1));
            TextView go = Ui.circleButton(a, "🔍", 22, () -> lookUp(field.getText().toString()));
            bar.addView(go, Ui.lp(a, Ui.dp(a, 52), Ui.dp(a, 52), 0, 4));
            page.addView(bar);
            scroll = new ScrollView(a);
            content = new LinearLayout(a);
            content.setOrientation(LinearLayout.VERTICAL);
            content.setPadding(p, 0, p, p);
            scroll.addView(content);
            page.addView(scroll, Ui.lp(Ui.MATCH, 0, 1));

            field.setOnEditorActionListener((v, id, ev) -> {
                if (id == EditorInfo.IME_ACTION_SEARCH || (ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                    lookUp(field.getText().toString());
                    return true;
                }
                return false;
            });
            field.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int st, int c, int af) {
                }

                @Override
                public void onTextChanged(CharSequence s, int st, int b, int c) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    if (typingQuiet) return;
                    if (s.toString().trim().isEmpty()) home();
                    else suggest(s.toString());
                }
            });
            a.show(page, false, COLOR, MainActivity.LEARN);
            home();
        }

        private void hideKeyboard() {
            InputMethodManager im = (InputMethodManager) a.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (im != null) im.hideSoftInputFromWindow(field.getWindowToken(), 0);
        }

        private LinearLayout card(int bg) {
            LinearLayout c = new LinearLayout(a);
            c.setOrientation(LinearLayout.VERTICAL);
            int p = Ui.dp(a, 16);
            c.setPadding(p, p, p, p);
            c.setBackground(Ui.round(bg, Ui.dp(a, 20)));
            LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
            lp.topMargin = Ui.dp(a, 10);
            content.addView(c, lp);
            return c;
        }

        private TextView left(String s, float sp, int color, boolean bold) {
            TextView t = Ui.text(a, s, sp, color, bold);
            t.setGravity(Gravity.START);
            return t;
        }

        /** Tappable words in a wrapping row. */
        private View chips(String label, String[] words, int bg) {
            FlowLayout f = new FlowLayout(a);
            TextView l = left(label, 15, 0xFF607D8B, true);
            l.setPadding(0, Ui.dp(a, 6), Ui.dp(a, 6), 0);
            f.addView(l);
            for (final String w : words) {
                TextView t = Ui.text(a, w, 16, Ui.INK, false);
                t.setBackground(Ui.round(bg, Ui.dp(a, 16)));
                t.setPadding(Ui.dp(a, 12), Ui.dp(a, 5), Ui.dp(a, 12), Ui.dp(a, 5));
                Ui.click(t, () -> showWord(w));
                f.addView(t);
            }
            return f;
        }

        // ----- the start page -----

        void home() {
            content.removeAllViews();
            List<WordsData.Word> kids = kidWords(a);
            if (!kids.isEmpty()) {
                Calendar cal = Calendar.getInstance();
                final WordsData.Word w = kids.get(new Random(cal.get(Calendar.YEAR) * 1000L + cal.get(Calendar.DAY_OF_YEAR)).nextInt(kids.size()));
                LinearLayout c = card(0xFFFFF8E1);
                c.addView(left("🌟 Word of the day", 16, 0xFF8D6E63, true));
                c.addView(left(w.pic + "  " + w.en, 30, Ui.INK, true));
                Sense s = mainSense(w.en, senses(line(a, w.en)));
                if (s != null) c.addView(left(s.meaning, 17, Ui.INK, false));
                c.addView(left("Tap to learn more", 14, COLOR, true));
                Ui.click(c, () -> showWord(w.en));
            }
            LinearLayout row = new LinearLayout(a);
            LinearLayout.LayoutParams rl = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
            rl.topMargin = Ui.dp(a, 10);
            row.addView(Ui.button(a, "🎲 Surprise me", 0xFFFFD54F, Ui.INK, this::surprise), Ui.lp(a, 0, Ui.WRAP, 1, 4));
            row.addView(Ui.button(a, "🎯 Meaning quiz", 0xFF81D4FA, Ui.INK, () -> new WordFun.MeaningQuiz(a).start()), Ui.lp(a, 0, Ui.WRAP, 1, 4));
            content.addView(row, rl);
            String[] recent = recent();
            if (recent.length > 0) {
                LinearLayout c = card(0x33FFFFFF);
                c.addView(chips("Recent:", recent, 0xFFE3F2FD));
            }
            LinearLayout help = card(0x22FFFFFF);
            help.addView(left("Type any English word to see what it means, how to use it, words that mean the same and its opposite. "
                    + "Tap 🔊 to hear it. It works without internet.", 15, Color.WHITE, false));
            TextView credit = left("Meanings from WordNet 3.0, © Princeton University.", 12, 0xCCFFFFFF, false);
            credit.setPadding(0, Ui.dp(a, 8), 0, 0);
            help.addView(credit);
        }

        private void surprise() {
            List<WordsData.Word> kids = kidWords(a);
            Random r = new Random();
            if (!kids.isEmpty() && r.nextInt(3) > 0) {
                showWord(kids.get(r.nextInt(kids.size())).en);
                return;
            }
            // any word from the whole dictionary, preferring short everyday-looking ones
            for (int tries = 0; tries < 40; tries++) {
                char ch = (char) ('a' + r.nextInt(26));
                String[] lines = letter(a, ch);
                if (lines.length == 0) continue;
                String l = lines[r.nextInt(lines.length)];
                String h = head(l);
                if (h.length() >= 4 && h.length() <= 9 && l.contains("|" ) && senses(l).get(0).example.length() > 0) {
                    showWord(h);
                    return;
                }
            }
        }

        private String[] recent() {
            String s = a.prefs.getString("dict_recent", "");
            return s.isEmpty() ? new String[0] : s.split(",");
        }

        private void remember(String w) {
            List<String> l = new ArrayList<>(Arrays.asList(recent()));
            l.remove(w);
            l.add(0, w);
            while (l.size() > 12) l.remove(l.size() - 1);
            a.prefs.edit().putString("dict_recent", String.join(",", l)).apply();
        }

        // ----- typing -----

        void suggest(String typed) {
            content.removeAllViews();
            List<String> words = starting(a, typed, 14);
            if (words.isEmpty()) {
                LinearLayout c = card(0x22FFFFFF);
                c.addView(left("No words start with \"" + typed.trim() + "\". Check the spelling.", 16, Color.WHITE, false));
                return;
            }
            LinearLayout c = card(Color.WHITE);
            for (final String w : words) {
                TextView t = left(w, 19, Ui.INK, false);
                t.setPadding(Ui.dp(a, 4), Ui.dp(a, 9), Ui.dp(a, 4), Ui.dp(a, 9));
                Ui.click(t, () -> showWord(w));
                c.addView(t);
            }
        }

        void lookUp(String typed) {
            if (typed.trim().isEmpty()) return;
            String w = find(a, typed);
            if (w != null) {
                showWord(w);
                return;
            }
            hideKeyboard();
            content.removeAllViews();
            LinearLayout c = card(Color.WHITE);
            c.addView(left("🤔 \"" + typed.trim() + "\" is not in this dictionary.", 18, Ui.INK, true));
            List<String> near = close(a, typed, 10);
            if (!near.isEmpty()) c.addView(chips("Did you mean:", near.toArray(new String[0]), 0xFFE3F2FD));
        }

        // ----- one word -----

        void showWord(final String w) {
            final String line = line(a, w);
            if (line == null) {
                lookUp(w);
                return;
            }
            hideKeyboard();
            typingQuiet = true;
            field.setText(w);
            field.setSelection(w.length());
            typingQuiet = false;
            remember(w);
            content.removeAllViews();
            List<Sense> senses = senses(line);
            final WordsData.Word bank = bankWord(a, w);

            LinearLayout top = card(Color.WHITE);
            LinearLayout head = new LinearLayout(a);
            head.setGravity(Gravity.CENTER_VERTICAL);
            TextView word = left((bank != null && !bank.pic.isEmpty() ? bank.pic + "  " : "") + w, 34, Ui.INK, true);
            head.addView(word, Ui.lp(0, Ui.WRAP, 1));
            head.addView(Ui.circleButton(a, "🔊", 22, () -> a.speaker.say(w)), Ui.lp(a, Ui.dp(a, 52), Ui.dp(a, 52), 0, 2));
            top.addView(head);
            if (bank != null) {
                TextView tr = left("ಕನ್ನಡ: " + bank.kn + "    हिंदी: " + bank.hi, 17, 0xFF6D4C41, false);
                tr.setPadding(0, Ui.dp(a, 4), 0, 0);
                Ui.click(tr, () -> a.speaker.say(bank.kn, "kn"));
                top.addView(tr);
            }
            String syll = w.length() > 1 ? spellOut(w) : "";
            if (!syll.isEmpty()) top.addView(left("Spell it: " + syll, 15, 0xFF607D8B, false));

            int n = 1;
            String lastPos = "";
            for (final Sense s : senses) {
                LinearLayout c = card(0xFFF5F9FF);
                if (!s.pos.equals(lastPos)) {
                    c.addView(left(s.posName(), 14, COLOR, true));
                    lastPos = s.pos;
                }
                TextView m = left(n++ + ". " + capital(s.meaning) + ".", 19, Ui.INK, false);
                m.setPadding(0, Ui.dp(a, 4), 0, 0);
                c.addView(m);
                Ui.click(m, () -> a.speaker.say(s.meaning));
                if (!s.example.isEmpty()) {
                    TextView ex = left("“" + capital(s.example) + "”", 17, 0xFF455A64, false);
                    ex.setTypeface(Typeface.create(ex.getTypeface(), Typeface.ITALIC));
                    ex.setPadding(0, Ui.dp(a, 6), 0, 0);
                    Ui.click(ex, () -> a.speaker.say(s.example));
                    c.addView(ex);
                }
                if (s.same.length > 0) c.addView(chips("Same as:", s.same, 0xFFE8F5E9));
                if (s.opposite.length > 0) c.addView(chips("Opposite:", s.opposite, 0xFFFFEBEE));
            }
            LinearLayout row = new LinearLayout(a);
            LinearLayout.LayoutParams rl = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
            rl.topMargin = Ui.dp(a, 12);
            row.addView(Ui.button(a, "🔊 Read it all", 0xFF81D4FA, Ui.INK, () -> readAll(w, senses)), Ui.lp(a, 0, Ui.WRAP, 1, 4));
            row.addView(Ui.button(a, "🎲 Another word", 0xFFFFD54F, Ui.INK, this::surprise), Ui.lp(a, 0, Ui.WRAP, 1, 4));
            content.addView(row, rl);
            scroll.post(() -> scroll.scrollTo(0, 0));
            a.speaker.say(w);
        }

        private void readAll(String w, List<Sense> senses) {
            List<String> lines = new ArrayList<>();
            lines.add(w);
            int n = 1;
            for (Sense s : senses) {
                lines.add((senses.size() > 1 ? "Meaning " + n++ + ": " : "") + s.meaning);
                if (!s.example.isEmpty()) lines.add("For example: " + s.example);
            }
            a.speaker.sayLines(lines, "en", 350);
        }
    }

    static String capital(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** "d - o - g" */
    static String spellOut(String w) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < w.length(); i++) b.append(i == 0 ? "" : " - ").append(w.charAt(i));
        return b.toString();
    }
}
