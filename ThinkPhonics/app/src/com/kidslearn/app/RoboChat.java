package com.kidslearn.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Talk to a robot. "Robo" is a playful friend (chat, jokes, riddles, stories, maths games, dancing);
 * "Gyan" answers knowledge questions (science, space, body, animals, India, maths facts, words in Kannada
 * and Hindi). Both listen with the phone's speech recognition or a typed question and answer aloud.
 * Everything is answered from knowledge kept inside the app: no internet and no account.
 */
final class RoboChat {
    static final int ROBO = 0xFF1565C0, GYAN = 0xFF6A1B9A;

    private final MainActivity a;
    private final boolean buddy;
    private final String name;
    private final int color;
    private final Random rnd = new Random();
    private LinearLayout chat;
    private ScrollView scroll;
    private EditText input;
    private Face face;
    /** What the robot is waiting for: a maths answer or a riddle answer (null = nothing). */
    private String expect, expectText;
    private int quizRight;

    private RoboChat(MainActivity a, boolean buddy) {
        this.a = a;
        this.buddy = buddy;
        this.name = buddy ? "Robo" : "Gyan";
        this.color = buddy ? ROBO : GYAN;
    }

    static Runnable buddy(final MainActivity a) {
        return () -> new RoboChat(a, true).show();
    }

    static Runnable knowledge(final MainActivity a) {
        return () -> new RoboChat(a, false).show();
    }

    // ---- screen ----

    private void show() {
        LinearLayout page = WordPlay.page(a, buddy ? "🤖 Robo, my robot friend" : "🧠 Ask Gyan anything", color);
        face = new Face(a);
        page.addView(face, Ui.lp(Ui.MATCH, Ui.dp(a, buddy ? 170 : 130), 0));
        chat = new LinearLayout(a);
        chat.setOrientation(LinearLayout.VERTICAL);
        chat.setPadding(Ui.dp(a, 10), Ui.dp(a, 6), Ui.dp(a, 10), Ui.dp(a, 6));
        scroll = new ScrollView(a);
        scroll.setBackground(Ui.round(0x22FFFFFF, 0));
        scroll.addView(chat);
        page.addView(scroll, Ui.lp(Ui.MATCH, 0, 1));

        // suggestions
        String[] tips = buddy
                ? new String[]{"Hello!", "Tell me a joke", "Ask me a riddle", "Quiz me", "Dance!", "Tell me a story", "Sing a song", "Count to 20", "What is 7 times 8?"}
                : new String[]{"Why is the sky blue?", "How many planets are there?", "What is apple in Kannada?", "Fastest animal?",
                "How many bones do we have?", "Capital of India?", "Why do we sleep?", "Tell me a fun fact", "25 in Hindi"};
        HorizontalScrollView hs = new HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(a);
        chips.setPadding(Ui.dp(a, 6), Ui.dp(a, 6), Ui.dp(a, 6), 0);
        for (final String t : tips) {
            TextView c = Ui.text(a, t, 14, Ui.INK, true);
            c.setBackground(Ui.round(0xFFFFF59D, Ui.dp(a, 16)));
            c.setPadding(Ui.dp(a, 12), Ui.dp(a, 8), Ui.dp(a, 12), Ui.dp(a, 8));
            Ui.click(c, () -> ask(t));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.WRAP, Ui.WRAP);
            lp.rightMargin = Ui.dp(a, 6);
            chips.addView(c, lp);
        }
        hs.addView(chips);
        page.addView(hs);

        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(a, 8), Ui.dp(a, 6), Ui.dp(a, 8), Ui.dp(a, 8));
        input = new EditText(a);
        input.setHint("Type a question…");
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setImeOptions(EditorInfo.IME_ACTION_SEND);
        input.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 22)));
        input.setPadding(Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 14), Ui.dp(a, 10));
        input.setOnEditorActionListener((v, id, ev) -> {
            if (id == EditorInfo.IME_ACTION_SEND || (ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                sendTyped();
                return true;
            }
            return false;
        });
        row.addView(input, Ui.lp(0, Ui.WRAP, 1));
        TextView send = Ui.circleButton(a, "➤", 20, this::sendTyped);
        row.addView(send, Ui.lp(a, Ui.dp(a, 48), Ui.dp(a, 48), 0, 4));
        TextView mic = Ui.circleButton(a, "🎤", 22, this::listen);
        mic.setBackground(Ui.round(0xFFFFD54F, Ui.dp(a, 30)));
        row.addView(mic, Ui.lp(a, Ui.dp(a, 60), Ui.dp(a, 60), 0, 4));
        page.addView(row);

        a.show(page, false, color, MainActivity.LEARN);
        String kid = a.prefs.getString("robo_kid", "");
        String hello = buddy
                ? "Hi" + (kid.isEmpty() ? "" : " " + kid) + "! I'm Robo, your robot friend. Tap the microphone and talk to me, or tap a yellow button."
                : "Namaste! I'm Gyan, the knowledge robot. Ask me about space, animals, your body, India, numbers, or words in Kannada and Hindi.";
        a.later(400, () -> reply(hello));
    }

    private void sendTyped() {
        String t = input.getText().toString().trim();
        if (t.isEmpty()) return;
        input.setText("");
        ask(t);
    }

    private void listen() {
        a.listen("en-IN", buddy ? "Talk to Robo" : "Ask Gyan a question", list -> ask(list.get(0)));
    }

    private void bubble(String text, boolean mine) {
        TextView t = Ui.text(a, text, 17, mine ? Color.WHITE : Ui.INK, false);
        t.setBackground(Ui.round(mine ? 0xFF43A047 : Color.WHITE, Ui.dp(a, 16)));
        t.setPadding(Ui.dp(a, 12), Ui.dp(a, 8), Ui.dp(a, 12), Ui.dp(a, 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.WRAP, Ui.WRAP);
        lp.gravity = mine ? Gravity.END : Gravity.START;
        lp.topMargin = Ui.dp(a, 6);
        if (mine) lp.leftMargin = Ui.dp(a, 50);
        else lp.rightMargin = Ui.dp(a, 30);
        chat.addView(t, lp);
        Ui.popIn(t, 0);
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }

    private void ask(String q) {
        bubble(q, true);
        final String r = answer(q);
        a.later(350, () -> reply(r));
    }

    /** Shows and speaks a reply. Text after "@@kn:" / "@@hi:" is then said in that language. */
    private void reply(String r) {
        String extraLang = null, extra = null;
        int at = r.indexOf("@@");
        if (at >= 0) {
            extraLang = r.substring(at + 2, at + 4);
            extra = r.substring(at + 5);
            r = r.substring(0, at);
        }
        bubble(r + (extra != null ? " " + extra : ""), false);
        float normal = a.prefs.getFloat("pitch", 1.1f);
        if (buddy) a.speaker.setPitch(0.8f);
        String spoken = r.replaceAll("[\\p{So}\\p{Cn}]", "");
        if (extra == null) a.speaker.say(spoken);
        else {
            List<String> parts = new ArrayList<>();
            parts.add(spoken);
            a.speaker.say(spoken);
            final String e = extra, l = extraLang;
            a.later(Math.min(6000, 600 + spoken.length() * 65L), () -> a.speaker.say(e, l));
        }
        if (buddy) a.speaker.setPitch(normal);
        face.talk(Math.min(6000, 400 + r.length() * 60L));
    }

    // ---- the brain ----

    String answer(String raw) {
        String q = norm(raw);
        if (q.isEmpty()) return "I didn't hear anything. Try again!";
        String nq = withDigits(q);

        // 1. waiting for an answer to my own question?
        if (expect != null) {
            String want = expect;
            String asked = expectText;
            expect = null;
            if (want.matches("-?\\d+")) {
                Matcher m = Pattern.compile("-?\\d+").matcher(nq);
                if (m.find()) {
                    if (m.group().equals(want)) {
                        quizRight++;
                        if (quizRight % 3 == 0) a.addStars(1);
                        face.happy();
                        return pick("Correct! ", "Yes! Well done! ", "Brilliant! ") + want + " is right. " + (buddy ? "Say \"quiz me\" for another one." : "");
                    }
                    return "Not quite. " + asked + " is " + want + ". Say \"quiz me\" to try another.";
                }
            } else {
                for (String w : want.split("/"))
                    if (q.contains(w)) {
                        face.happy();
                        a.addStars(1);
                        return "Yes! The answer is " + want.split("/")[0] + ". You are clever!";
                    }
                if (!q.startsWith("what") && !q.startsWith("why") && !q.startsWith("how") && !q.startsWith("who"))
                    return "Good guess! The answer is " + want.split("/")[0] + ".";
            }
        }

        // 2. my name is …
        Matcher nm = Pattern.compile("(?:my name is|i am called|call me) ([a-z]+)").matcher(q);
        if (nm.find()) {
            String kid = cap(nm.group(1));
            a.prefs.edit().putString("robo_kid", kid).apply();
            return "Nice to meet you, " + kid + "! I will remember your name.";
        }
        if (has(q, "what is my name") || has(q, "do you know my name")) {
            String kid = a.prefs.getString("robo_kid", "");
            return kid.isEmpty() ? "You haven't told me yet. Say \"my name is\" and then your name." : "Your name is " + kid + "!";
        }

        // 3. words and numbers in Kannada / Hindi
        String tr = translate(nq);
        if (tr != null) return tr;

        // 4. sums
        String sum = maths(nq);
        if (sum != null) return sum;

        // 5. spelling
        Matcher sp = Pattern.compile("(?:how do you spell|how to spell|spell) (?:the word )?([a-z]+)").matcher(q);
        if (sp.find()) {
            String w = sp.group(1);
            StringBuilder b = new StringBuilder();
            for (char ch : w.toUpperCase(Locale.ROOT).toCharArray()) b.append(b.length() > 0 ? " - " : "").append(ch);
            return w + " is spelt " + b + ".";
        }

        // 6. counting
        Matcher cnt = Pattern.compile("count (?:to|till|up to) (\\d+)").matcher(nq);
        if (cnt.find()) {
            int n = Math.min(100, Math.max(1, Integer.parseInt(cnt.group(1))));
            StringBuilder b = new StringBuilder();
            for (int i = 1; i <= n; i++) b.append(i).append(i < n ? ", " : "!");
            return b.toString();
        }

        // 7. time and date
        Calendar cal = Calendar.getInstance();
        if (has(q, "what time") || q.equals("time") || has(q, "time is it")) {
            int h = cal.get(Calendar.HOUR), m = cal.get(Calendar.MINUTE);
            return "It is " + (h == 0 ? 12 : h) + ":" + (m < 10 ? "0" : "") + m + (cal.get(Calendar.AM_PM) == Calendar.AM ? " in the morning." : " after noon.");
        }
        if (has(q, "what day") || has(q, "which day") || has(q, "today")) {
            String[] d = DailyPractice.DAYS[cal.get(Calendar.DAY_OF_WEEK) - 1], mo = DailyPractice.MONTHS[cal.get(Calendar.MONTH)];
            return "Today is " + d[0] + ", " + cal.get(Calendar.DAY_OF_MONTH) + " " + mo[0] + " " + cal.get(Calendar.YEAR) + ".";
        }

        // 8. fun things
        if (has(q, "joke") || has(q, "funny")) {
            face.happy();
            return pick(JOKES);
        }
        if (has(q, "riddle") || has(q, "puzzle me")) {
            String[] r = RIDDLES[rnd.nextInt(RIDDLES.length)];
            expect = r[1];
            expectText = r[0];
            return r[0] + " What am I?";
        }
        if (has(q, "quiz") || has(q, "maths question") || has(q, "math question") || has(q, "play a game") || has(q, "test me")) return mathsQuestion();
        if (has(q, "story")) return pick(STORIES);
        if (has(q, "sing") || has(q, "song") || has(q, "rhyme") || has(q, "poem")) {
            face.dance(5000);
            return pick(RHYMES);
        }
        if (has(q, "dance") || has(q, "move")) {
            face.dance(5000);
            return pick("Beep boop! Watch my robot dance! 🕺", "Robot dance time! Left, right, spin! 🤖", "Bzzt! Dancing mode on! 💃");
        }
        if (has(q, "fact") || has(q, "tell me something") || has(q, "teach me")) {
            String[][][] all = Facts.FACTS;
            String[][] t = all[rnd.nextInt(all.length)];
            String[] f = t[rnd.nextInt(t.length)];
            return f[0] + " " + f[2];
        }

        // 9. what I know
        String best = null;
        int bestScore = 0;
        for (String e : KB) {
            int bar = e.indexOf('|');
            String[] keys = e.substring(0, bar).split(" ");
            int score = 0;
            for (String k : keys) {
                boolean found = false;
                for (String alt : k.split("/")) if (word(q, alt)) found = true;
                if (!found) {
                    score = -1;
                    break;
                }
                score++;
            }
            if (score > bestScore) {
                bestScore = score;
                best = e.substring(bar + 1);
            }
        }
        if (best != null) {
            String kid = a.prefs.getString("robo_kid", "");
            return best.replace("{name}", name).replace("{kid}", kid.isEmpty() ? "friend" : kid);
        }

        // 10. a fact whose title matches
        for (String[][] topic : Facts.FACTS)
            for (String[] f : topic)
                for (String w : norm(f[1]).split(" "))
                    if (w.length() > 3 && word(q, w.endsWith("s") ? w.substring(0, w.length() - 1) : w)) return f[0] + " " + f[2];

        // 11. a word I know: give it in three languages
        for (WordsData.Word w : WordsData.bank(a)) {
            String en = w.en.toLowerCase(Locale.ROOT);
            if (en.length() > 2 && (q.endsWith(" " + en) || q.equals(en) || q.contains(" " + en + " ")))
                return (w.pic.isEmpty() ? "" : w.pic + " ") + w.en + " is \"" + w.kn + "\" in Kannada and \"" + w.hi + "\" in Hindi.";
        }

        return buddy
                ? pick("Hmm, I don't know that one yet. Ask a grown-up, or ask me for a joke, a riddle, or a quiz!",
                "Beep… my robot brain can't find that. Try asking about animals, space or numbers!",
                "That's a good question! I'm still learning. Ask me something else!")
                : "I don't know that yet. Try asking about space, animals, plants, weather, your body, India, numbers, or a word in Kannada or Hindi.";
    }

    private String mathsQuestion() {
        int g = a.grade();
        int x, y;
        String op;
        int ans;
        int kind = rnd.nextInt(g <= 1 ? 2 : 4);
        if (kind == 0) {
            x = 1 + rnd.nextInt(g <= 1 ? 9 : 50);
            y = 1 + rnd.nextInt(g <= 1 ? 9 : 50);
            op = "plus";
            ans = x + y;
        } else if (kind == 1) {
            x = 5 + rnd.nextInt(g <= 1 ? 10 : 60);
            y = 1 + rnd.nextInt(x);
            op = "minus";
            ans = x - y;
        } else if (kind == 2) {
            x = 2 + rnd.nextInt(9);
            y = 2 + rnd.nextInt(9);
            op = "times";
            ans = x * y;
        } else {
            y = 2 + rnd.nextInt(9);
            ans = 2 + rnd.nextInt(9);
            x = y * ans;
            op = "divided by";
        }
        expect = String.valueOf(ans);
        expectText = x + " " + op + " " + y;
        return "Here's one: what is " + x + " " + op + " " + y + "?";
    }

    // ---- Kannada / Hindi ----

    private String translate(String q) {
        Matcher m = Pattern.compile("(?:how do you say |how do i say |what is |what's |whats |say |tell me )?(?:the word |a |an |the )?([a-z0-9 ]+?) in (kannada|hindi)").matcher(q);
        if (!m.find()) return null;
        String w = m.group(1).trim(), lang = m.group(2).equals("kannada") ? "kn" : "hi", L = cap(m.group(2));
        if (w.matches("\\d+")) {
            int n = Integer.parseInt(w);
            if (n >= 1 && n <= 100) {
                String word = lang.equals("kn") ? Data.KN_NUM[n - 1] : Data.HI_NUM[n - 1];
                String lat = lang.equals("kn") ? Data.KN_NUM_TR[n - 1] : Data.HI_NUM_TR[n - 1];
                return n + " in " + L + " is " + word + " (" + lat + "), written " + Data.digits(n, lang) + ".@@" + lang + ":" + word;
            }
            return "I know the numbers 1 to 100 in " + L + ". Try a smaller number!";
        }
        for (WordsData.Word x : WordsData.bank(a)) {
            if (x.en.equalsIgnoreCase(w) || (x.en + "s").equalsIgnoreCase(w)) {
                String t = x.in(lang);
                return (x.pic.isEmpty() ? "" : x.pic + " ") + cap(x.en) + " in " + L + " is " + t + ".@@" + lang + ":" + t;
            }
        }
        String[] days = {"sunday", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday"};
        for (int i = 0; i < 7; i++)
            if (w.equals(days[i])) {
                String t = DailyPractice.DAYS[i][lang.equals("kn") ? 1 : 3];
                return cap(w) + " in " + L + " is " + t + ".@@" + lang + ":" + t;
            }
        return "I don't know \"" + w + "\" in " + L + " yet. Try a word like apple, dog, mother or water.";
    }

    // ---- sums ----

    private String maths(String q) {
        Matcher m = Pattern.compile("(-?\\d+(?:\\.\\d+)?) ?(plus|\\+|add|and|minus|-|take away|times|x|\\*|multiplied by|into|divided by|/|by|over) ?(-?\\d+(?:\\.\\d+)?)").matcher(q);
        if (m.find()) {
            String op = m.group(2);
            if (op.equals("and") && !(q.contains("add") || q.contains("sum") || q.contains("total"))) return null;
            double x = Double.parseDouble(m.group(1)), y = Double.parseDouble(m.group(3)), r;
            String word;
            switch (op) {
                case "plus": case "+": case "add": case "and":
                    r = x + y; word = "plus"; break;
                case "minus": case "-": case "take away":
                    r = x - y; word = "minus"; break;
                case "times": case "x": case "*": case "multiplied by": case "into":
                    r = x * y; word = "times"; break;
                default:
                    if (y == 0) return "Oops! We can't divide by zero. Even robots can't!";
                    r = x / y; word = "divided by";
            }
            return num(x) + " " + word + " " + num(y) + " is " + num(r) + ".";
        }
        Matcher sq = Pattern.compile("square of (\\d+)|(\\d+) squared").matcher(q);
        if (sq.find()) {
            long n = Long.parseLong(sq.group(1) != null ? sq.group(1) : sq.group(2));
            return "The square of " + n + " is " + n * n + ". That's " + n + " times " + n + ".";
        }
        Matcher tb = Pattern.compile("(\\d+) times table|table of (\\d+)").matcher(q);
        if (tb.find()) {
            int n = Integer.parseInt(tb.group(1) != null ? tb.group(1) : tb.group(2));
            StringBuilder b = new StringBuilder();
            for (int i = 1; i <= 10; i++) b.append(n).append(" × ").append(i).append(" = ").append(n * i).append(i < 10 ? "\n" : "");
            return b.toString();
        }
        Matcher ev = Pattern.compile("is (\\d+) (?:an )?(even|odd)").matcher(q);
        if (ev.find()) {
            int n = Integer.parseInt(ev.group(1));
            boolean even = n % 2 == 0;
            return n + " is " + (even ? "even" : "odd") + ". " + (even ? "It can be shared into two equal groups." : "It leaves one over when shared into two groups.");
        }
        return null;
    }

    private static String num(double v) {
        if (v == Math.rint(v) && Math.abs(v) < 1e12) return String.valueOf((long) v);
        return String.format(Locale.ROOT, "%.2f", v).replaceAll("0+$", "");
    }

    // ---- text helpers ----

    private static String norm(String s) {
        return s.toLowerCase(Locale.ROOT).replace("’", "'").replaceAll("[^a-z0-9+*/\\-. ']", " ").replace("'s", "s")
                .replaceAll("\\s+", " ").trim().replaceAll("[.?]+$", "");
    }

    private static final String[] SMALL = {"zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven",
            "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen"};
    private static final String[] TENS = {"", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"};

    /** "twenty five plus three" → "25 plus 3". */
    static String withDigits(String q) {
        String[] w = q.split(" ");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < w.length; i++) {
            int v = -1;
            for (int k = 0; k < SMALL.length; k++) if (w[i].equals(SMALL[k])) v = k;
            for (int k = 2; k < TENS.length; k++)
                if (w[i].equals(TENS[k]) || w[i].startsWith(TENS[k] + "-")) {
                    v = k * 10;
                    int unit = 0;
                    for (int u = 1; u < 10; u++) {
                        if (w[i].endsWith("-" + SMALL[u])) unit = u;
                        else if (!w[i].contains("-") && i + 1 < w.length && w[i + 1].equals(SMALL[u])) unit = -u;
                    }
                    if (unit < 0) i++; // "twenty five": the next word was the unit
                    v += Math.abs(unit);
                }
            if (w[i].equals("hundred")) v = 100;
            if (w[i].equals("a") && i + 1 < w.length && w[i + 1].equals("hundred")) {
                v = 100;
                i++;
            }
            if (out.length() > 0) out.append(' ');
            out.append(v >= 0 ? String.valueOf(v) : w[i]);
        }
        return out.toString();
    }

    private static boolean has(String q, String phrase) {
        // the phrase must start at the beginning of a word ("jokes" has "joke"; "history" does not have "story")
        return (" " + q).contains(" " + phrase);
    }

    /** Whole-word match, also accepting a plural ending on the word in the question. */
    private static boolean word(String q, String w) {
        if (w.contains("_")) return has(q, w.replace('_', ' '));
        String s = " " + q + " ";
        return s.contains(" " + w + " ") || s.contains(" " + w + "s ") || s.contains(" " + w + "es ");
    }

    private static String cap(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private String pick(String... s) {
        return s[rnd.nextInt(s.length)];
    }

    // ---- what the robots know ----
    // "keys|answer": every key must be in the question (a/b = either; under_score = a phrase). The answer with most keys wins.

    static final String[] KB = {
            // chatting
            "hello/hi/hey/namaste/namaskara/hai|Hello {kid}! I'm {name}. What shall we talk about?",
            "good morning|Good morning! Did you brush your teeth today?",
            "good night|Good night! Sleep tight and have happy dreams. 🌙",
            "good afternoon/good evening|Hello! I hope you're having a lovely day.",
            "your name|My name is {name}. I'm a robot who lives inside this phone. What's your name?",
            "who you|I'm {name}, a friendly robot. I love questions!",
            "how you|I'm full of energy, thank you! How are you?",
            "old you|I was built this year, so I'm a baby robot!",
            "who made/built/created you|I was made to help children learn and have fun. I live inside ThinkPhonics.",
            "you real/human/alive|I'm a robot made of computer code. I can talk, but I'm not alive like you.",
            "where you live|I live inside this phone. It's cosy in here!",
            "what you eat|I eat electricity! Charging the phone is my lunch. 🔋",
            "you sleep|Robots don't sleep, but I rest when the phone is switched off.",
            "favourite colour/color|Electric blue, like my eyes! What's yours?",
            "favourite food|Batteries! Just joking. If I could eat, I'd try mango. 🥭",
            "favourite animal|I like owls because they're wise, and cats because they're funny.",
            "you fly|I can't fly, but I'd love to ride in a rocket one day! 🚀",
            "i sad/upset/unhappy|I'm sorry you feel sad. It's OK to feel sad sometimes. Telling a grown-up you trust can help. Would you like a joke?",
            "i happy|Yay! Being happy is the best! 😄",
            "i bored|Let's play! Say \"quiz me\", \"tell me a riddle\" or \"tell me a story\".",
            "i scared/afraid|It's OK to feel scared. Take a big slow breath in… and out. A grown-up can help you feel safe.",
            "i angry|When I feel cross, I count slowly to ten and take deep breaths. Shall we try? One… two… three…",
            "i tired|Maybe it's time for a little rest, or a glass of water.",
            "i hungry|Ask a grown-up for a healthy snack, like fruit! 🍎",
            "love/like you|I like you too! You're a great friend. 💙",
            "you smart/clever|Thank you! You're clever too. Keep asking questions!",
            "thank/thanks|You're welcome!",
            "bye/goodbye/see_you|Bye bye! Come back soon. 👋",
            "sorry|That's OK! Everyone makes mistakes.",
            "can you help|Of course! Ask me a question, or say \"quiz me\".",
            "what you do/can|I can chat, tell jokes and stories, ask riddles, do sums, spell words, count, say words in Kannada and Hindi, and answer questions!",
            // sky, weather, earth
            "sky blue|The sky looks blue because sunlight has all the colours in it, and the air scatters the blue light the most.",
            "sunset red/orange|At sunset the light travels through more air, so the blue is scattered away and we see red and orange.",
            "rainbow|A rainbow appears when sunlight shines through raindrops. The drops split the light into seven colours: violet, indigo, blue, green, yellow, orange and red. 🌈",
            "rain|Rain comes from clouds. Tiny water drops in a cloud join together, get heavy, and fall down. 🌧️",
            "cloud|Clouds are made of tiny drops of water or bits of ice floating in the air. ☁️",
            "thunder|Thunder is the sound of lightning. Lightning heats the air so fast that it makes a big BOOM!",
            "lightning|Lightning is a giant spark of electricity jumping inside a cloud or down to the ground. ⚡",
            "wind|Wind is moving air. The Sun warms some places more than others, and the air moves around.",
            "snow|Snow is frozen water that falls from clouds as soft ice crystals. Every snowflake has six sides. ❄️",
            "season|India has summer, the monsoon (rainy season) and winter. Some places also have spring and autumn.",
            "monsoon|The monsoon is the rainy season. In most of India it comes from June to September.",
            "earth shape/round|The Earth is round like a ball, a little flat at the top and bottom. 🌍",
            "how many ocean|There are five oceans: Pacific, Atlantic, Indian, Southern and Arctic. The Pacific is the biggest.",
            "how many continent|There are seven continents: Asia, Africa, North America, South America, Antarctica, Europe and Australia.",
            "biggest continent|Asia is the biggest continent. India is in Asia.",
            "tallest/highest mountain|Mount Everest is the highest mountain in the world, about 8,849 metres tall. 🏔️",
            "longest river|The Nile in Africa is usually called the longest river in the world. In India the longest is the Ganga.",
            "biggest desert|The biggest hot desert is the Sahara in Africa. India has the Thar desert. 🐪",
            "volcano|A volcano is a mountain with an opening where hot melted rock, called lava, comes out from inside the Earth. 🌋",
            "earthquake|An earthquake is when the ground shakes because huge pieces of the Earth's crust move.",
            "water boil|Water boils at 100 degrees Celsius.",
            "water freeze/ice|Water freezes into ice at 0 degrees Celsius. 🧊",
            "water made|Water is made of hydrogen and oxygen. Its formula is H2O. 💧",
            "air made|Air is mostly nitrogen and oxygen. We breathe in oxygen and breathe out carbon dioxide.",
            "why sea/ocean salty|The sea is salty because rivers carry tiny bits of salt from rocks into it, and the salt stays when water evaporates.",
            // space
            "sun|The Sun is a star, a giant ball of hot glowing gas. It gives us light and warmth. ☀️",
            "sun far|The Sun is about 150 million kilometres away. Its light takes about 8 minutes to reach us.",
            "moon shine|The Moon has no light of its own. It shines because sunlight bounces off it. 🌙",
            "moon shape/change/phase|The Moon goes around the Earth every month, so we see different amounts of its sunny side. These are its phases.",
            "star twinkle|Stars twinkle because their light passes through moving air around the Earth. ✨",
            "how many planet|There are eight planets: Mercury, Venus, Earth, Mars, Jupiter, Saturn, Uranus and Neptune. 🪐",
            "biggest/largest planet|Jupiter is the biggest planet. More than a thousand Earths could fit inside it!",
            "smallest planet|Mercury is the smallest planet and the closest to the Sun.",
            "hottest planet|Venus is the hottest planet, because its thick clouds trap the heat.",
            "red planet/mars|Mars is called the red planet because its soil has rusty iron in it. 🔴",
            "planet ring/rings/saturn|Saturn has beautiful rings made of ice and rock.",
            "day night|We have day and night because the Earth spins. The side facing the Sun has day; the other side has night.",
            "what year|A year is the time the Earth takes to go around the Sun, about 365 days.",
            "gravity|Gravity is the pull that makes things fall down and keeps us on the ground. It keeps the Moon going around the Earth.",
            "first moon walk/person/man|Neil Armstrong was the first person to walk on the Moon, in 1969. 👨‍🚀",
            "first indian space|Rakesh Sharma was the first Indian in space, in 1984.",
            "chandrayaan|Chandrayaan-3 landed near the Moon's south pole in 2023. India was the first country to land there! 🚀",
            "isro|ISRO is the Indian Space Research Organisation. It builds rockets and satellites.",
            "astronaut|An astronaut is a person trained to travel and work in space. 🧑‍🚀",
            "galaxy/milky_way|A galaxy is a huge family of stars. We live in the Milky Way galaxy.",
            "black hole|A black hole is a place in space where gravity is so strong that not even light can escape.",
            // living things
            "plant food/eat|Plants make their own food from sunlight, water and air. This is called photosynthesis. 🌱",
            "plant need|Plants need sunlight, water, air and soil to grow.",
            "leaf/leaves green|Leaves are green because of chlorophyll, which helps the plant use sunlight to make food.",
            "tree important/why|Trees give us oxygen, shade, fruit and wood, and they are homes for birds and animals. 🌳",
            "seed grow|A seed needs water, warmth and air. It sprouts a root and a shoot, then grows into a plant.",
            "fastest animal|The cheetah is the fastest animal on land. The peregrine falcon is the fastest bird when it dives. 🐆",
            "biggest/largest animal|The blue whale is the biggest animal that has ever lived. 🐋",
            "biggest/largest land animal|The African elephant is the biggest land animal. 🐘",
            "tallest animal|The giraffe is the tallest animal. 🦒",
            "slowest animal|The sloth is one of the slowest animals. It moves very slowly through the trees. 🦥",
            "cat purr|Cats purr when they are happy and relaxed, and sometimes to calm themselves. 🐱",
            "dog bark|Dogs bark to talk: to warn, to say hello, or when they want something. 🐶",
            "bee honey|Bees make honey from the nectar of flowers, and they help plants make fruit. 🐝",
            "butterfly|A butterfly starts as an egg, becomes a caterpillar, then a pupa, and finally a butterfly. 🦋",
            "frog|A frog starts life as an egg, then a tadpole that swims with a tail, and then grows legs. 🐸",
            "fish breathe|Fish breathe with gills, which take oxygen from the water. 🐟",
            "bird fly|Birds can fly because they have light, hollow bones, strong wings and feathers. 🐦",
            "spider leg|A spider has eight legs. Spiders are not insects! 🕷️",
            "insect leg|Insects have six legs and three body parts.",
            "octopus heart|An octopus has three hearts and eight arms. 🐙",
            "dinosaur|Dinosaurs lived millions of years ago. Most of them died out about 66 million years ago. Birds are their relatives! 🦖",
            "mammal|Mammals are animals that have hair or fur and feed their babies milk. Humans, cows and whales are mammals.",
            // body
            "heart|Your heart is a strong muscle that pumps blood all around your body. It beats about 100 times a minute in children. ❤️",
            "brain|Your brain is inside your head. It helps you think, remember, feel and move. 🧠",
            "lung|Your lungs help you breathe. They take in oxygen from the air.",
            "how many bone|A grown-up has 206 bones. Babies have even more, and some join together as they grow. 🦴",
            "how many teeth|Children have 20 milk teeth. Grown-ups have up to 32 teeth. 🦷",
            "biggest organ|Your skin is your biggest organ. It protects your body.",
            "blood red|Blood is red because it has haemoglobin, which carries oxygen.",
            "how many sense|We have five senses: seeing, hearing, smelling, tasting and touching. 👀👂👃👅✋",
            "why sleep|Sleep helps your body grow and rest, and helps your brain remember what you learned. 😴",
            "why brush/teeth brush|Brushing removes germs and food from your teeth so they stay strong. Brush twice a day! 🪥",
            "why wash hand|Washing hands with soap removes germs that can make us ill. 🧼",
            "why exercise|Exercise makes your heart, muscles and bones strong, and it makes you feel happy! 🤸",
            "yawn|We yawn when we're tired or bored. Yawning stretches the jaw and takes in a big breath.",
            "sneeze|A sneeze pushes dust and germs out of your nose. Cover your mouth when you sneeze! 🤧",
            "healthy food/eat|Healthy food includes fruit, vegetables, dal, rice or roti, milk and nuts. Drink plenty of water!",
            // India
            "capital india|New Delhi is the capital of India. 🇮🇳",
            "capital karnataka|Bengaluru is the capital of Karnataka.",
            "national animal|The tiger is India's national animal. 🐯",
            "national bird|The peacock is India's national bird. 🦚",
            "national flower|The lotus is India's national flower. 🪷",
            "national fruit|The mango is India's national fruit. 🥭",
            "national tree|The banyan is India's national tree. 🌳",
            "national river|The Ganga is India's national river.",
            "national anthem|India's national anthem is Jana Gana Mana, written by Rabindranath Tagore.",
            "national song|India's national song is Vande Mataram, written by Bankim Chandra Chatterjee.",
            "flag colour/color/india flag|India's flag has saffron, white and green stripes, with a blue Ashoka Chakra of 24 spokes in the middle.",
            "independence day|India's Independence Day is on 15 August. India became free in 1947.",
            "republic day|Republic Day is on 26 January. India's Constitution started on that day in 1950.",
            "gandhi|Mahatma Gandhi is called the Father of the Nation. He was born on 2 October 1869 and led India's freedom struggle peacefully.",
            "children day|Children's Day in India is on 14 November, the birthday of Jawaharlal Nehru.",
            "teacher day|Teachers' Day in India is on 5 September, the birthday of Dr. Sarvepalli Radhakrishnan.",
            "how many state|India has 28 states and 8 union territories.",
            "largest/biggest state|Rajasthan is the largest state of India by area.",
            "currency/money india|India's money is the Indian rupee. Its sign is ₹.",
            "kannada|Kannada is the language of Karnataka. Kannada Rajyotsava is celebrated on 1 November.",
            "hindi day|Hindi Diwas is celebrated on 14 September.",
            "taj mahal|The Taj Mahal is in Agra. It was built by the emperor Shah Jahan in memory of his wife Mumtaz Mahal.",
            "who invented zero|Indian mathematicians gave the world the zero. Brahmagupta wrote rules for using it about 1,400 years ago.",
            "prime minister|The Prime Minister leads the government of India. Ask a grown-up who it is now!",
            // numbers and time
            "how many day week|There are 7 days in a week.",
            "how many month|There are 12 months in a year.",
            "how many day year|A year has 365 days, and a leap year has 366.",
            "how many hour day|There are 24 hours in a day.",
            "how many minute hour|There are 60 minutes in an hour.",
            "how many second minute|There are 60 seconds in a minute.",
            "february day|February has 28 days, or 29 in a leap year.",
            "what zero|Zero means nothing at all. 0 apples means no apples!",
            "even number|Even numbers can be split into two equal groups: 2, 4, 6, 8, 10…",
            "odd number|Odd numbers leave one over when split into two: 1, 3, 5, 7, 9…",
            "prime number|A prime number can only be divided exactly by 1 and itself, like 2, 3, 5, 7 and 11.",
            "triangle side|A triangle has 3 sides and 3 corners. 🔺",
            "square side|A square has 4 equal sides and 4 corners. 🟥",
            "rectangle|A rectangle has 4 sides; the opposite sides are equal.",
            "circle side/corner|A circle has no corners and one curved side. ⭕",
            "hexagon|A hexagon has 6 sides. Honeycomb cells are hexagons!",
            "biggest number|There is no biggest number. You can always add one more!",
            // science and inventions
            "electricity|Electricity is a kind of energy that flows through wires to light bulbs and run machines. Never touch plugs with wet hands! ⚡",
            "magnet|A magnet pulls things made of iron. Every magnet has a north pole and a south pole. 🧲",
            "light fast|Light is the fastest thing there is. It travels about 300,000 kilometres every second!",
            "sound|Sound is made when things vibrate. It travels through air to our ears. 🔊",
            "shadow|A shadow forms when something blocks light.",
            "float sink|Things float if they are lighter than the water they push away, and sink if they are heavier.",
            "telephone invent|Alexander Graham Bell is known for inventing the telephone in 1876. ☎️",
            "bulb invent|Thomas Edison made the first long-lasting electric light bulb. 💡",
            "aeroplane/airplane/plane invent|The Wright brothers flew the first aeroplane in 1903. ✈️",
            "gravity discover/newton|Isaac Newton explained gravity. A story says he thought about it when he saw an apple fall! 🍎",
            "computer|A computer is a machine that follows instructions called programs very fast. 💻",
            "internet|The internet joins computers all over the world so they can share information. Always ask a grown-up before going online.",
            "robot|A robot is a machine that can do jobs by itself, following a program. Like me! 🤖",
            "artificial intelligence/ai|Artificial intelligence means computers that can learn and answer questions. I'm a small helper robot with my own little brain!",
            // colours
            "blue yellow|Blue and yellow mixed together make green! 💚",
            "red yellow|Red and yellow mixed together make orange! 🧡",
            "red blue|Red and blue mixed together make purple! 💜",
            "primary colour/color|The primary colours for painting are red, yellow and blue. You can mix them to make other colours.",
            "red white|Red and white mixed together make pink!",
    };

    static final String[] JOKES = {
            "Why did the teddy bear say no to dessert? Because it was already stuffed! 🧸",
            "What do you call a sleeping dinosaur? A dino-snore! 🦖",
            "Why was six afraid of seven? Because seven, eight, nine! 🔢",
            "What do you call a fish with no eyes? A fsh! 🐟",
            "Why did the robot go on holiday? To recharge its batteries! 🔋",
            "What has ears but cannot hear? A cornfield! 🌽",
            "Why did the student eat his homework? The teacher said it was a piece of cake! 🍰",
            "What do elves learn in school? The elf-abet! 📚",
            "Why can't a bicycle stand up by itself? Because it's two-tired! 🚲",
            "What do you call a cow with no legs? Ground beef! Just kidding, call her Gauri! 🐄",
            "Why did the banana go to the doctor? Because it wasn't peeling well! 🍌",
            "What's a cat's favourite colour? Purr-ple! 🐱",
            "How do you make an octopus laugh? With ten-tickles! 🐙",
            "Why are fish so smart? Because they live in schools! 🐠"};

    static final String[][] RIDDLES = {
            {"I have hands but I cannot clap.", "clock/watch"},
            {"You must break me before you can use me.", "egg"},
            {"I have keys but I can't open any locks.", "piano/keyboard"},
            {"The more I dry, the wetter I get.", "towel"},
            {"I'm full of holes, but I can still hold water.", "sponge"},
            {"I have legs, but I cannot walk.", "table/chair"},
            {"You can catch me, but you can't throw me.", "cold"},
            {"I have one eye, but I cannot see.", "needle"},
            {"I have a neck but no head.", "bottle"},
            {"I am yellow and long, and monkeys love me.", "banana"},
            {"I go up when the rain comes down.", "umbrella"},
            {"I have a face, I tell the time, and I live on your wrist.", "watch/clock"},
            {"I am white, I come from a cow, and you drink me.", "milk"},
            {"I have stripes and I am the national animal of India.", "tiger"},
            {"I fly without wings and cry without eyes.", "cloud"}};

    static final String[] STORIES = {
            "Once upon a time, a thirsty crow found a pot with a little water at the bottom. He could not reach it. So he dropped pebbles into the pot, one by one, until the water came up. He drank and flew away happy. When there's a will, there's a way! 🐦",
            "A hare laughed at a slow tortoise and challenged him to a race. The hare ran fast, then took a nap under a tree. The tortoise kept walking, slow and steady, and won the race! Slow and steady wins the race. 🐢",
            "A tiny mouse woke up a sleeping lion. The lion wanted to eat it, but the mouse said, \"Please let me go, one day I'll help you.\" Later the lion was caught in a net, and the mouse chewed the ropes and set him free. Even small friends can be a big help! 🦁🐭",
            "Little Robo wanted to see the stars. Every night he built a taller ladder, but it was never tall enough. Then a girl lent him her telescope, and he saw Saturn's rings! Sometimes friends help us reach our dreams. 🔭",
            "Once a monkey and a crocodile were friends. The crocodile's wife wanted to eat the monkey's heart. The clever monkey said, \"I left my heart up in the tree!\" and jumped away to safety. Keep calm and think when you are in trouble. 🐒🐊"};

    static final String[] RHYMES = {
            "🎵 Twinkle, twinkle, little star, how I wonder what you are. Up above the world so high, like a diamond in the sky! 🎵",
            "🎵 Row, row, row your boat, gently down the stream. Merrily, merrily, merrily, merrily, life is but a dream! 🎵",
            "🎵 Head, shoulders, knees and toes, knees and toes! Eyes and ears and mouth and nose! 🎵",
            "🎵 Rain, rain, go away, come again another day. Little children want to play! 🎵",
            "🎵 Beep boop, beep boop, I'm a robot in a loop! I can dance and I can sing, I can do most anything! 🎵"};

    // ---- the robot's face ----

    final class Face extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private long talkUntil, danceUntil, happyUntil, blinkAt = SystemClock.uptimeMillis() + 1500;

        Face(Context c) {
            super(c);
        }

        void talk(long ms) {
            talkUntil = SystemClock.uptimeMillis() + ms;
        }

        void dance(long ms) {
            danceUntil = SystemClock.uptimeMillis() + ms;
            final MusicStudio.Bank bank = new MusicStudio.Bank(a);
            int[] beat = {0, 4, 7, 4, 0, 4, 7, 4, 5, 2, 0, 0};
            for (int i = 0; i < beat.length; i++) {
                final int n = beat[i];
                a.later(i * 380L, () -> {
                    bank.note(2, n, 0.5f);
                    bank.drum(i2(n), 0.6f);
                });
            }
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(bank::release, beat.length * 380L + 600);
        }

        private int i2(int n) {
            return n == 0 ? 0 : 1;
        }

        void happy() {
            happyUntil = SystemClock.uptimeMillis() + 2000;
        }

        @Override
        protected void onDraw(Canvas c) {
            long now = SystemClock.uptimeMillis();
            float w = getWidth(), h = getHeight();
            float s = Math.min(w * 0.5f, h * 0.8f);
            float sway = now < danceUntil ? (float) Math.sin(now / 160.0) : 0;
            float cx = w / 2 + sway * s * 0.15f, cy = h * 0.56f + (now < danceUntil ? (float) Math.abs(Math.cos(now / 160.0)) * -s * 0.05f : 0);
            c.save();
            c.rotate(sway * 10, cx, cy);
            // antenna
            p.setColor(0xFFB0BEC5);
            p.setStrokeWidth(s * 0.03f);
            c.drawLine(cx, cy - s * 0.45f, cx, cy - s * 0.62f, p);
            p.setColor((now / 400) % 2 == 0 || now < talkUntil ? 0xFFFF5252 : 0xFFFFCDD2);
            c.drawCircle(cx, cy - s * 0.65f, s * 0.05f, p);
            // ears
            p.setColor(0xFF90A4AE);
            c.drawRoundRect(new RectF(cx - s * 0.68f, cy - s * 0.12f, cx - s * 0.58f, cy + s * 0.14f), 8, 8, p);
            c.drawRoundRect(new RectF(cx + s * 0.58f, cy - s * 0.12f, cx + s * 0.68f, cy + s * 0.14f), 8, 8, p);
            // head
            p.setColor(buddy ? 0xFFE3F2FD : 0xFFF3E5F5);
            c.drawRoundRect(new RectF(cx - s * 0.6f, cy - s * 0.45f, cx + s * 0.6f, cy + s * 0.38f), s * 0.18f, s * 0.18f, p);
            p.setColor(0xFF263238);
            c.drawRoundRect(new RectF(cx - s * 0.5f, cy - s * 0.35f, cx + s * 0.5f, cy + s * 0.28f), s * 0.12f, s * 0.12f, p);
            // eyes
            boolean blink = now > blinkAt && now < blinkAt + 150;
            if (now > blinkAt + 150) blinkAt = now + 2500 + (long) (Math.random() * 2500);
            int eye = buddy ? 0xFF4FC3F7 : 0xFFCE93D8;
            p.setColor(eye);
            float ey = cy - s * 0.1f, ex = s * 0.22f, er = s * 0.1f;
            for (int k = -1; k <= 1; k += 2) {
                if (blink) c.drawRect(cx + k * ex - er, ey - er * 0.12f, cx + k * ex + er, ey + er * 0.12f, p);
                else if (now < happyUntil) {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(s * 0.035f);
                    c.drawArc(new RectF(cx + k * ex - er, ey - er * 0.6f, cx + k * ex + er, ey + er * 1.2f), 200, 140, false, p);
                    p.setStyle(Paint.Style.FILL);
                } else {
                    c.drawCircle(cx + k * ex, ey, er, p);
                    p.setColor(Color.WHITE);
                    c.drawCircle(cx + k * ex - er * 0.35f, ey - er * 0.35f, er * 0.28f, p);
                    p.setColor(eye);
                }
            }
            // mouth: equaliser bars while talking
            float my = cy + s * 0.14f;
            int bars = 7;
            float bw = s * 0.06f;
            for (int i = 0; i < bars; i++) {
                float bx = cx - (bars - 1) * bw * 0.75f + i * bw * 1.5f;
                float hgt = now < talkUntil ? (float) (0.2 + 0.8 * Math.abs(Math.sin(now / 90.0 + i * 1.3))) * s * 0.09f : s * 0.015f;
                c.drawRoundRect(new RectF(bx - bw / 2, my - hgt, bx + bw / 2, my + hgt), 6, 6, p);
            }
            c.restore();
            if (now < danceUntil) {
                p.setTextSize(s * 0.2f);
                p.setTextAlign(Paint.Align.CENTER);
                c.drawText("🎵", w * 0.12f, h * 0.4f + sway * 20, p);
                c.drawText("🎶", w * 0.88f, h * 0.5f - sway * 20, p);
            }
            postInvalidateOnAnimation();
        }
    }
}
