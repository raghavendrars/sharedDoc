package com.kidslearn.app;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Daily practice in English, Kannada and Hindi: days of the week, months (the calendar months and the Indian months),
 * numbers 1 to 100, a "today is…" card, quizzes, and a short mixed practice that changes every day and keeps a streak.
 */
final class DailyPractice {
    static final int COLOR = 0xFF00796B;
    private static final String[] LANG = {"en", "kn", "hi"};
    private static final String[] LANG_NAME = {"English", "ಕನ್ನಡ", "हिंदी"};

    /** English, Kannada, Kannada in English letters, Hindi, Hindi in English letters. Sunday first. */
    static final String[][] DAYS = {
            {"Sunday", "ಭಾನುವಾರ", "bhaanuvaara", "रविवार", "ravivaar"},
            {"Monday", "ಸೋಮವಾರ", "somavaara", "सोमवार", "somvaar"},
            {"Tuesday", "ಮಂಗಳವಾರ", "mangaLavaara", "मंगलवार", "mangalvaar"},
            {"Wednesday", "ಬುಧವಾರ", "budhavaara", "बुधवार", "budhvaar"},
            {"Thursday", "ಗುರುವಾರ", "guruvaara", "गुरुवार", "guruvaar"},
            {"Friday", "ಶುಕ್ರವಾರ", "shukravaara", "शुक्रवार", "shukravaar"},
            {"Saturday", "ಶನಿವಾರ", "shanivaara", "शनिवार", "shanivaar"}};

    static final String[][] MONTHS = {
            {"January", "ಜನವರಿ", "janavari", "जनवरी", "janavari"},
            {"February", "ಫೆಬ್ರವರಿ", "phebravari", "फ़रवरी", "faravari"},
            {"March", "ಮಾರ್ಚ್", "maarch", "मार्च", "maarch"},
            {"April", "ಏಪ್ರಿಲ್", "epril", "अप्रैल", "aprail"},
            {"May", "ಮೇ", "me", "मई", "mai"},
            {"June", "ಜೂನ್", "joon", "जून", "joon"},
            {"July", "ಜುಲೈ", "julai", "जुलाई", "julaai"},
            {"August", "ಆಗಸ್ಟ್", "aagast", "अगस्त", "agast"},
            {"September", "ಸೆಪ್ಟೆಂಬರ್", "septembar", "सितंबर", "sitambar"},
            {"October", "ಅಕ್ಟೋಬರ್", "aktobar", "अक्टूबर", "aktoobar"},
            {"November", "ನವೆಂಬರ್", "navembar", "नवंबर", "navambar"},
            {"December", "ಡಿಸೆಂಬರ್", "disembar", "दिसंबर", "disambar"}};

    /** The twelve months of the Indian (Hindu lunar) calendar, Chaitra first. */
    static final String[][] INDIAN_MONTHS = {
            {"Chaitra", "ಚೈತ್ರ", "chaitra", "चैत्र", "chaitra"},
            {"Vaishakha", "ವೈಶಾಖ", "vaishaakha", "वैशाख", "vaishaakh"},
            {"Jyeshtha", "ಜ್ಯೇಷ್ಠ", "jyeshTha", "ज्येष्ठ", "jyeshth"},
            {"Ashadha", "ಆಷಾಢ", "aashaaDha", "आषाढ़", "aashaadh"},
            {"Shravana", "ಶ್ರಾವಣ", "shraavaNa", "श्रावण", "shraavan"},
            {"Bhadrapada", "ಭಾದ್ರಪದ", "bhaadrapada", "भाद्रपद", "bhaadrapad"},
            {"Ashvina", "ಆಶ್ವಯುಜ", "aashvayuja", "आश्विन", "aashvin"},
            {"Kartika", "ಕಾರ್ತಿಕ", "kaartika", "कार्तिक", "kaartik"},
            {"Margashira", "ಮಾರ್ಗಶಿರ", "maargashira", "मार्गशीर्ष", "maargsheersh"},
            {"Pausha", "ಪುಷ್ಯ", "pushya", "पौष", "paush"},
            {"Magha", "ಮಾಘ", "maagha", "माघ", "maagh"},
            {"Phalguna", "ಫಾಲ್ಗುಣ", "phaalguNa", "फाल्गुन", "phaalgun"}};

    private DailyPractice() {
    }

    static String[][] numbers() {
        return numbers(1, 20, 1);
    }

    /** Rows for the numbers from..to in steps; the 6th column is the number itself. */
    static String[][] numbers(int from, int to, int step) {
        List<String[]> out = new ArrayList<>();
        for (int n = from; n <= to; n += step) {
            int i = n - 1;
            out.add(new String[]{Data.NUM[i], Data.KN_NUM[i], Data.KN_NUM_TR[i], Data.HI_NUM[i], Data.HI_NUM_TR[i], String.valueOf(n)});
        }
        return out.toArray(new String[0][]);
    }

    private static int num(String[] r, int i) {
        return r.length > 5 ? Integer.parseInt(r[5]) : i + 1;
    }

    // ---- menus ----

    static Runnable today(final MainActivity a) {
        return () -> a.show(todayView(a), false, COLOR, MainActivity.LEARN);
    }

    static Runnable practice(final MainActivity a) {
        return () -> {
            final int day = MainActivity.today();
            WordPlay.Choice c = new WordPlay.Choice(a, "Today's practice", COLOR, 8, mixedMaker(day));
            c.onFinish = () -> finished(a, day);
            a.show(c.make(), false, COLOR, MainActivity.QUIZ);
        };
    }

    static Runnable days(final MainActivity a) {
        return topic(a, "🗓️ Days of the week", DAYS, null, 0);
    }

    static Runnable months(final MainActivity a) {
        return topic(a, "📅 Months", MONTHS, INDIAN_MONTHS, 1);
    }

    static Runnable numbers(final MainActivity a) {
        final String t = "🔢 Numbers 1 to 100";
        String[] labels = new String[9];
        Runnable[] go = new Runnable[9];
        for (int k = 0; k < 5; k++) {
            final int from = k * 20 + 1, to = from + 19;
            labels[k] = "📖  " + from + " to " + to;
            go[k] = () -> a.show(table(a, "🔢 " + from + " to " + to, numbers(from, to, 1), null, 2), false, COLOR, MainActivity.AUDIO);
        }
        labels[5] = "🔟  Count in tens";
        go[5] = () -> a.show(table(a, "🔟 Count in tens", numbers(10, 100, 10), null, 2), false, COLOR, MainActivity.AUDIO);
        labels[6] = "🏆  Quiz: 1 to 20";
        go[6] = quiz(a, "Numbers 1 to 20 quiz", numbers(1, 20, 1));
        labels[7] = "🏆  Quiz: 21 to 50";
        go[7] = quiz(a, "Numbers 21 to 50 quiz", numbers(21, 50, 1));
        labels[8] = "🏆  Quiz: 1 to 100";
        go[8] = quiz(a, "Numbers 1 to 100 quiz", numbers(1, 100, 1));
        return HomeScreen.menu(a, t, COLOR, labels, go);
    }

    private static Runnable quiz(final MainActivity a, final String title, final String[][] rows) {
        return () -> a.show(new WordPlay.Choice(a, title, COLOR, 10, (rnd, n) -> question(rnd, 2, rows)).make(), false, COLOR, MainActivity.QUIZ);
    }

    private static Runnable topic(final MainActivity a, final String title, final String[][] rows, final String[][] extra, final int kind) {
        return HomeScreen.menu(a, title, COLOR,
                new String[]{"📖  Learn in 3 languages", "🏆  Quiz"},
                new Runnable[]{() -> a.show(table(a, title, rows, extra, kind), false, COLOR, MainActivity.AUDIO),
                        () -> a.show(new WordPlay.Choice(a, title.substring(title.indexOf(' ') + 1) + " quiz", COLOR, 10,
                                (rnd, n) -> question(rnd, kind, rows)).make(), false, COLOR, MainActivity.QUIZ)});
    }

    static String streakLabel(MainActivity a) {
        int today = MainActivity.today(), last = a.prefs.getInt("daily_last", -9), streak = a.prefs.getInt("daily_streak", 0);
        if (last == today) return "✅ done today · 🔥 " + streak + (streak == 1 ? " day" : " days");
        if (last == today - 1 && streak > 0) return "🔥 " + streak + "-day streak · keep it going!";
        return "8 quick questions";
    }

    private static void finished(MainActivity a, int day) {
        int last = a.prefs.getInt("daily_last", -9), streak = a.prefs.getInt("daily_streak", 0);
        if (last == day) return;
        streak = last == day - 1 ? streak + 1 : 1;
        a.prefs.edit().putInt("daily_last", day).putInt("daily_streak", streak).apply();
        a.addStars(2);
        a.speaker.say("Daily practice done! " + streak + (streak == 1 ? " day" : " days") + " in a row.");
    }

    // ---- today ----

    private static View todayView(final MainActivity a) {
        LinearLayout page = WordPlay.page(a, "📆 Today is…", COLOR);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(a, 14);
        box.setPadding(p, Ui.dp(a, 4), p, p);
        Calendar cal = Calendar.getInstance();
        int dow = cal.get(Calendar.DAY_OF_WEEK) - 1, month = cal.get(Calendar.MONTH), date = cal.get(Calendar.DAY_OF_MONTH);
        int year = cal.get(Calendar.YEAR);
        String[] d = DAYS[dow], m = MONTHS[month];
        String[] lines = {
                "Today is " + d[0] + ", " + date + " " + m[0] + " " + year + ".",
                "ಇಂದು " + d[1] + ", " + Data.digits(date, "kn") + " " + m[1] + " " + Data.digits(year, "kn") + ".",
                "आज " + d[3] + ", " + Data.digits(date, "hi") + " " + m[3] + " " + Data.digits(year, "hi") + " है।"};
        String[] tr = {"", "Indu " + d[2] + ", " + date + " " + m[2] + " " + year + ".", "Aaj " + d[4] + ", " + date + " " + m[4] + " " + year + " hai."};
        for (int i = 0; i < 3; i++) {
            final String lang = LANG[i], say = lines[i];
            LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 20)));
            card.setPadding(p, p, p, p);
            card.addView(Ui.text(a, LANG_NAME[i] + "  🔊", 15, 0xFF00796B, true));
            card.addView(Ui.text(a, lines[i], 24, Ui.INK, true));
            if (!tr[i].isEmpty()) card.addView(Ui.text(a, tr[i], 14, 0xFF78909C, false));
            Ui.click(card, () -> a.speaker.say(say, lang));
            LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
            lp.topMargin = Ui.dp(a, 10);
            box.addView(card, lp);
        }
        // yesterday and tomorrow, to practise "before" and "after"
        String[] y = DAYS[(dow + 6) % 7], t = DAYS[(dow + 1) % 7];
        TextView around = Ui.text(a, "Yesterday was " + y[0] + " · " + y[1] + " · " + y[3] + "\nTomorrow will be " + t[0] + " · " + t[1] + " · " + t[3],
                17, Color.WHITE, true);
        around.setPadding(0, Ui.dp(a, 16), 0, 0);
        box.addView(around);
        TextView go = Ui.button(a, "⭐ Today's practice", 0xFFFFD54F, Ui.INK, practice(a));
        LinearLayout.LayoutParams glp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
        glp.topMargin = Ui.dp(a, 18);
        box.addView(go, glp);
        ScrollView sv = new ScrollView(a);
        sv.addView(box);
        page.addView(sv, Ui.lp(Ui.MATCH, 0, 1));
        page.post(() -> a.speaker.say(lines[0]));
        return page;
    }

    // ---- learn table ----

    private static View table(final MainActivity a, String title, final String[][] rows, final String[][] extra, final int kind) {
        LinearLayout page = WordPlay.page(a, title, COLOR);
        page.addView(Ui.text(a, "Tap a word to hear it", 15, Color.WHITE, true));
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(a, 10);
        box.setPadding(p, Ui.dp(a, 4), p, p);
        LinearLayout read = new LinearLayout(a);
        for (int i = 0; i < 3; i++) {
            final int k = i;
            final List<String> all = new ArrayList<>();
            for (String[] r : rows) all.add(word(r, k));
            TextView b = Ui.text(a, "▶ " + LANG_NAME[i], 15, Ui.INK, true);
            b.setBackground(Ui.round(0xFFFFE082, Ui.dp(a, 14)));
            b.setPadding(Ui.dp(a, 6), Ui.dp(a, 8), Ui.dp(a, 6), Ui.dp(a, 8));
            Ui.click(b, () -> a.speaker.sayLines(all, LANG[k], 350));
            read.addView(b, Ui.lp(a, 0, Ui.WRAP, 1, 3));
        }
        box.addView(read);
        addRows(a, box, rows, kind);
        if (extra != null) {
            TextView h = Ui.text(a, "🪔 Indian months · ಭಾರತೀಯ ಮಾಸಗಳು · भारतीय महीने", 18, Color.WHITE, true);
            h.setPadding(0, Ui.dp(a, 18), 0, Ui.dp(a, 6));
            box.addView(h);
            addRows(a, box, extra, -1);
        }
        ScrollView sv = new ScrollView(a);
        sv.addView(box);
        page.addView(sv, Ui.lp(Ui.MATCH, 0, 1));
        return page;
    }

    private static String word(String[] r, int lang) {
        return lang == 0 ? r[0] : lang == 1 ? r[1] : r[3];
    }

    private static void addRows(final MainActivity a, LinearLayout box, String[][] rows, int kind) {
        for (int i = 0; i < rows.length; i++) {
            final String[] r = rows[i];
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 14)));
            row.setPadding(Ui.dp(a, 6), Ui.dp(a, 6), Ui.dp(a, 6), Ui.dp(a, 6));
            int nn = num(r, i);
            String num = kind == 2 ? nn + "\n" + Data.digits(nn, "kn") + " " + Data.digits(nn, "hi") : String.valueOf(i + 1);
            row.addView(Ui.text(a, num, kind == 2 ? 15 : 14, 0xFF00796B, true), new LinearLayout.LayoutParams(Ui.dp(a, 40), Ui.WRAP));
            String[][] cells = {{r[0], ""}, {r[1], r[2]}, {r[3], r[4]}};
            for (int k = 0; k < 3; k++) {
                final String lang = LANG[k], w = cells[k][0];
                LinearLayout c = new LinearLayout(a);
                c.setOrientation(LinearLayout.VERTICAL);
                c.setGravity(Gravity.CENTER);
                c.setBackground(Ui.round(k == 0 ? 0xFFE3F2FD : k == 1 ? 0xFFFCE4EC : 0xFFFFF3E0, Ui.dp(a, 10)));
                c.setPadding(Ui.dp(a, 2), Ui.dp(a, 6), Ui.dp(a, 2), Ui.dp(a, 6));
                c.addView(Ui.text(a, w, k == 0 ? 15 : 17, Ui.INK, true));
                if (!cells[k][1].isEmpty()) c.addView(Ui.text(a, cells[k][1], 11, 0xFF78909C, false));
                Ui.click(c, () -> a.speaker.say(w, lang));
                row.addView(c, Ui.lp(a, 0, Ui.WRAP, 1, 2));
            }
            LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
            lp.topMargin = Ui.dp(a, 6);
            box.addView(row, lp);
        }
    }

    // ---- questions ----

    /** A word with its English letters, for answer buttons: "ಸೋಮವಾರ (somavaara)". */
    private static String shown(String[] r, int lang) {
        return lang == 0 ? r[0] : lang == 1 ? r[1] + " (" + r[2] + ")" : r[3] + " (" + r[4] + ")";
    }

    private static WordPlay.Q question(Random rnd, int kind, String[][] rows) {
        int n = rows.length, i = rnd.nextInt(n), type = rnd.nextInt(4), lang = 1 + rnd.nextInt(2);
        String what = kind == 0 ? "day" : kind == 1 ? "month" : "number";
        WordPlay.Q q = new WordPlay.Q();
        List<Integer> pick = new ArrayList<>();
        int answer;
        switch (type) {
            case 0: { // English → Kannada / Hindi
                answer = i;
                q.prompt = "What is " + (kind == 2 ? num(rows[i], i) + " (" + rows[i][0].toLowerCase() + ")" : rows[i][0]) + " in " + (lang == 1 ? "Kannada" : "Hindi") + "?";
                q.say = q.prompt;
                options(rnd, n, answer, pick);
                q.options = new String[pick.size()];
                for (int k = 0; k < pick.size(); k++) q.options[k] = shown(rows[pick.get(k)], lang);
                q.answer = shown(rows[answer], lang);
                q.why = rows[i][0] + " is " + rows[i][lang == 1 ? 1 : 3] + ".";
                return q;
            }
            case 1: { // Kannada / Hindi → English
                answer = i;
                q.visual = null;
                q.prompt = shown(rows[i], lang) + " means…";
                q.say = "What does this " + (lang == 1 ? "Kannada" : "Hindi") + " word mean?";
                options(rnd, n, answer, pick);
                q.options = new String[pick.size()];
                for (int k = 0; k < pick.size(); k++) q.options[k] = kind == 2 ? String.valueOf(num(rows[pick.get(k)], pick.get(k))) : rows[pick.get(k)][0];
                q.answer = kind == 2 ? String.valueOf(num(rows[i], i)) : rows[i][0];
                q.why = rows[i][lang == 1 ? 1 : 3] + " is " + rows[i][0] + ".";
                return q;
            }
            default: { // what comes after / before (wraps round for days and months)
                boolean after = type == 2;
                if (kind == 2) i = after ? rnd.nextInt(n - 1) : 1 + rnd.nextInt(n - 1);
                answer = kind == 2 ? (after ? i + 1 : i - 1) : (after ? (i + 1) % n : (i - 1 + n) % n);
                int l = rnd.nextInt(3);
                q.prompt = "Which " + what + " comes " + (after ? "after " : "before ") + shown(rows[i], l) + "?";
                q.say = "Which " + what + " comes " + (after ? "after " : "before ") + rows[i][0] + "?";
                options(rnd, n, answer, pick);
                q.options = new String[pick.size()];
                for (int k = 0; k < pick.size(); k++) q.options[k] = shown(rows[pick.get(k)], l);
                q.answer = shown(rows[answer], l);
                q.why = (after ? "After " : "Before ") + rows[i][0] + " comes " + rows[answer][0] + ".";
                return q;
            }
        }
    }

    /** The answer and two other different rows, shuffled. */
    private static void options(Random rnd, int n, int answer, List<Integer> out) {
        out.add(answer);
        while (out.size() < 3) {
            int k = rnd.nextInt(n);
            if (!out.contains(k)) out.add(k);
        }
        Collections.shuffle(out, rnd);
    }

    /** Today's mixed practice: the same 8 questions all day, new ones tomorrow. */
    private static WordPlay.Maker mixedMaker(final int day) {
        final Random r = new Random(day * 7919L + 17);
        final String[][] nums = numbers();
        return (rnd, n) -> {
            int kind = n % 3;
            return question(r, kind, kind == 0 ? DAYS : kind == 1 ? MONTHS : nums);
        };
    }
}
