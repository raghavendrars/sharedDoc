package com.kidslearn.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;

/**
 * Handwriting school: copy-writing with correction, in English, Kannada and Hindi.
 * <p>
 * A copy-book page: the model is printed on the top ruled line, the child writes on the big ruled line below
 * (Trace: over faint letters; Copy: on empty lines). "Check" marks the writing like a teacher: a grade, what is good,
 * what to fix (shape, size, sitting on the line, slant, spacing, the Hindi top line), the weak letters circled and
 * the correct shape drawn in red over the child's own writing.
 */
final class Handwriting {
    static final int COLOR = 0xFF3949AB;
    static final String[] LANGS = {"en", "kn", "hi"}, LANG_NAMES = {"English", "ಕನ್ನಡ Kannada", "हिंदी Hindi"};
    static final String[] KINDS = {"Letters", "Words", "Sentences"}, SHORT = {"English", "ಕನ್ನಡ", "हिंदी"};

    private static final String[] EN_WORDS = {"cat", "dog", "sun", "hat", "pen", "bus", "cup", "fish", "frog", "milk", "tree", "moon",
            "star", "ball", "book", "apple", "happy", "water", "school", "friend"};
    private static final String[] EN_SENTENCES = {"I can read.", "The cat sat on the mat.", "I love my family.", "The sun is hot.",
            "We go to school.", "Birds can fly.", "Wash your hands.", "My book is red.", "Be kind to all.", "Thank you very much."};

    private final MainActivity a;
    private final String lang;
    private final int kind;
    private final List<String> items;
    private int idx, word;
    private String[] words;
    private boolean trace;
    private HandPad pad;
    private TextView info, gradeView, tips, modeBtn;
    private LinearLayout strip;
    private HorizontalScrollView stripScroll;
    private final List<Float> lineScores = new ArrayList<>();

    private Handwriting(MainActivity a, String lang, int kind) {
        this.a = a;
        this.lang = lang;
        this.kind = kind;
        this.items = items(lang, kind);
        this.trace = kind == 0;
    }

    static List<String> items(String lang, int kind) {
        List<String> out = new ArrayList<>();
        if (lang.equals("en")) {
            if (kind == 0) for (char c = 'A'; c <= 'Z'; c++) out.add(c + "" + Character.toLowerCase(c));
            else for (String s : kind == 1 ? EN_WORDS : EN_SENTENCES) out.add(s);
            return out;
        }
        boolean kn = lang.equals("kn");
        if (kind == 0) for (String[] r : kn ? Data.join(Data.KN_V, Data.KN_C) : Data.join(Data.HI_V, Data.HI_C)) out.add(r[0]);
        else if (kind == 1) for (String[] r : Data.words(lang)) out.add(r[2]);
        else for (String[] r : kn ? IndicData.KN_SENTENCES : IndicData.HI_SENTENCES) out.add(r[0]);
        return out;
    }

    private static String key(String lang, int kind, int i) {
        return "hw_" + lang + kind + "_" + i;
    }

    /** How many items have been written at grade B or better. */
    static int done(MainActivity a, String lang, int kind) {
        int n = 0, total = items(lang, kind).size();
        for (int i = 0; i < total; i++) if (a.prefs.getInt(key(lang, kind, i), 0) >= 54) n++;
        return n;
    }

    static Runnable open(final MainActivity a, final String lang, final int kind) {
        return () -> new Handwriting(a, lang, kind).show();
    }

    static Runnable menu(final MainActivity a) {
        return () -> {
            String[] labels = new String[9];
            Runnable[] go = new Runnable[9];
            String[] icons = {"🔤", "📝", "📜"};
            for (int l = 0; l < 3; l++)
                for (int k = 0; k < 3; k++) {
                    final String lg = LANGS[l];
                    final int kk = k;
                    labels[l * 3 + k] = icons[k] + " " + SHORT[l] + " " + KINDS[k].toLowerCase() + "  ·  " + done(a, lg, k) + "/" + items(lg, k).size();
                    go[l * 3 + k] = () -> new Handwriting(a, lg, kk).show();
                }
            HomeScreen.menu(a, "🖋️ Handwriting", COLOR, labels, go).run();
        };
    }

    // ---- screen ----

    private void show() {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(COLOR);
        String ln = lang.equals("en") ? "English" : lang.equals("kn") ? "Kannada" : "Hindi";
        page.addView(Ui.topBar(a, "🖋️ " + ln + " " + KINDS[kind].toLowerCase()));

        LinearLayout top = new LinearLayout(a);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 4));
        info = Ui.text(a, "", 16, Color.WHITE, true);
        info.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        top.addView(info, Ui.lp(0, Ui.WRAP, 1));
        modeBtn = tool("", this::toggleMode);
        top.addView(modeBtn, Ui.lp(a, Ui.WRAP, Ui.dp(a, 40), 0, 3));
        TextView hear = tool("🔊", this::say);
        top.addView(hear, Ui.lp(a, Ui.dp(a, 48), Ui.dp(a, 40), 0, 3));
        page.addView(top);

        pad = new HandPad(a, lang);
        pad.onInk = () -> {
            if (gradeView.getVisibility() == View.VISIBLE) {
                gradeView.setVisibility(View.GONE);
                tips.setText(trace ? "Write over the faint letters, then press ✓ Check." : "Copy the top line onto the big line, then press ✓ Check.");
            }
        };
        LinearLayout.LayoutParams plp = Ui.lp(Ui.MATCH, 0, 1);
        plp.setMargins(Ui.dp(a, 10), 0, Ui.dp(a, 10), Ui.dp(a, 4));
        page.addView(pad, plp);

        LinearLayout fb = new LinearLayout(a);
        fb.setGravity(Gravity.CENTER_VERTICAL);
        fb.setPadding(Ui.dp(a, 12), Ui.dp(a, 2), Ui.dp(a, 12), Ui.dp(a, 2));
        gradeView = Ui.text(a, "", 22, 0xFFD32F2F, true);
        gradeView.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 28)));
        gradeView.setVisibility(View.GONE);
        fb.addView(gradeView, new LinearLayout.LayoutParams(Ui.dp(a, 56), Ui.dp(a, 56)));
        tips = Ui.text(a, "", 15, Color.WHITE, false);
        tips.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        tips.setPadding(Ui.dp(a, 10), 0, 0, 0);
        tips.setMaxLines(5);
        tips.setTextSize(14);
        fb.addView(tips, Ui.lp(0, Ui.WRAP, 1));
        page.addView(fb, Ui.lp(Ui.MATCH, Ui.dp(a, 112), 0)); // fixed height: the page must not move under the writing

        if (kind == 2) {
            stripScroll = new HorizontalScrollView(a);
            strip = new LinearLayout(a);
            strip.setGravity(Gravity.CENTER_VERTICAL);
            strip.setPadding(Ui.dp(a, 10), Ui.dp(a, 4), Ui.dp(a, 10), Ui.dp(a, 4));
            stripScroll.setBackground(Ui.round(0xFFFFFDF3, Ui.dp(a, 12)));
            stripScroll.addView(strip);
            LinearLayout.LayoutParams sl = Ui.lp(Ui.MATCH, Ui.dp(a, 58), 0);
            sl.setMargins(Ui.dp(a, 10), Ui.dp(a, 2), Ui.dp(a, 10), Ui.dp(a, 2));
            page.addView(stripScroll, sl);
        }

        LinearLayout row = new LinearLayout(a);
        row.setPadding(Ui.dp(a, 6), Ui.dp(a, 4), Ui.dp(a, 6), Ui.dp(a, 12));
        row.addView(tool("◀", () -> step(-1)), Ui.lp(a, 0, Ui.dp(a, 50), 0.7f, 3));
        row.addView(tool("Undo", () -> pad.undo()), Ui.lp(a, 0, Ui.dp(a, 50), 1f, 3));
        row.addView(tool("Clear", () -> pad.clear()), Ui.lp(a, 0, Ui.dp(a, 50), 1f, 3));
        TextView check = tool("✓ Check", this::check);
        check.setBackground(Ui.round(0xFFFFD54F, Ui.dp(a, 14)));
        row.addView(check, Ui.lp(a, 0, Ui.dp(a, 50), 1.3f, 3));
        row.addView(tool("▶", () -> step(1)), Ui.lp(a, 0, Ui.dp(a, 50), 0.7f, 3));
        page.addView(row);

        a.show(page, false, COLOR, MainActivity.LEARN);
        load(firstUndone(), 0);
    }

    private TextView tool(String label, Runnable r) {
        TextView t = Ui.text(a, label, 15, Ui.INK, true);
        t.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 14)));
        t.setPadding(Ui.dp(a, 10), 0, Ui.dp(a, 10), 0);
        Ui.click(t, r);
        return t;
    }

    private int firstUndone() {
        for (int i = 0; i < items.size(); i++) if (a.prefs.getInt(key(lang, kind, i), 0) < 54) return i;
        return 0;
    }

    private void load(int i, int w) {
        idx = (i + items.size()) % items.size();
        String it = items.get(idx);
        words = kind == 2 ? it.split(" ") : new String[]{it};
        word = Math.max(0, Math.min(w, words.length - 1));
        if (kind == 2 && w == 0) {
            strip.removeAllViews();
            lineScores.clear();
            TextView hint = Ui.text(a, "Your sentence appears here, word by word ✍️", 14, 0xFF90A4AE, false);
            strip.addView(hint);
        }
        int start = 0;
        for (int k = 0; k < word; k++) start += words[k].length() + 1;
        pad.set(it, start, start + words[word].length(), words[word], trace);
        int best = a.prefs.getInt(key(lang, kind, idx), 0);
        info.setText((idx + 1) + " / " + items.size() + (kind == 2 ? "   ·   word " + (word + 1) + " of " + words.length : "")
                + (best > 0 ? "   ·   best " + grade(best / 100f) : ""));
        modeBtn.setText(trace ? "✏️ Trace" : "📝 Copy");
        gradeView.setVisibility(View.GONE);
        tips.setText(trace ? "Write over the faint letters, then press ✓ Check." : "Copy the top line onto the big line, then press ✓ Check.");
        if (w == 0) say();
    }

    private void step(int d) {
        if (kind == 2) {
            int w = word + d;
            if (w >= 0 && w < words.length) {
                load(idx, w);
                return;
            }
            load(idx + d, 0);
            return;
        }
        load(idx + d, 0);
    }

    private void toggleMode() {
        trace = !trace;
        load(idx, word);
    }

    private void say() {
        String s = kind == 2 ? items.get(idx) : words[word];
        if (lang.equals("en")) a.speaker.say(s);
        else if (!a.speaker.say(s, lang)) tips.setText("No " + (lang.equals("kn") ? "Kannada" : "Hindi") + " voice on this phone");
    }

    static String grade(float s) {
        return s >= 0.78f ? "A+" : s >= 0.66f ? "A" : s >= 0.54f ? "B" : s >= 0.42f ? "C" : "–";
    }

    private static int tier(float s) {
        return s >= 0.78f ? 3 : s >= 0.66f ? 2 : s >= 0.54f ? 1 : 0;
    }

    private void check() {
        HandPad.Report r = pad.check();
        if (r == null) {
            tips.setText("Write first ✏️ — use the big lined row.");
            Ui.shake(pad);
            return;
        }
        String g = grade(r.score);
        gradeView.setText(g);
        gradeView.setVisibility(View.VISIBLE);
        Ui.popIn(gradeView, 0);
        StringBuilder b = new StringBuilder();
        String praise = r.score >= 0.78f ? "Beautiful writing! 🌟" : r.score >= 0.66f ? "Very good! 😀" : r.score >= 0.54f ? "Good 👍"
                : r.score >= 0.42f ? "Keep practising ✏️" : "Let's try again 🔁";
        b.append(praise);
        for (String s : r.fix) b.append("\n✗ ").append(s);
        for (String s : r.good) if (r.fix.size() + countLines(b) < 5) b.append("\n✓ ").append(s);
        tips.setText(b.toString());

        // remember the best grade; stars for reaching a better grade (tracing earns at most one)
        String k = key(lang, kind, idx);
        float score = r.score;
        int old = a.prefs.getInt(k, 0);
        int cap = trace ? 1 : 3;
        int gain = Math.min(tier(score), cap) - Math.min(tier(old / 100f), cap);
        if (kind != 2 && score * 100 > old) a.prefs.edit().putInt(k, (int) (score * 100)).apply();
        if (r.score >= 0.66f) {
            a.speaker.good();
            a.speaker.say(r.score >= 0.78f ? "Beautiful!" : "Very good!");
        } else if (r.score >= 0.42f) a.speaker.say("Good. Look at the red marks.");
        else a.speaker.bad();

        if (kind == 2) {
            if (r.score >= 0.42f) addToLine(r);
            if (word == words.length - 1 && lineScores.size() >= words.length) {
                float sum = 0;
                for (float f : lineScores) sum += f;
                float avg = sum / lineScores.size();
                if (avg * 100 > old) a.prefs.edit().putInt(k, (int) (avg * 100)).apply();
                gain = Math.min(tier(avg), cap) - Math.min(tier(old / 100f), cap);
                tips.setText(tips.getText() + "\n📜 Whole sentence: " + grade(avg));
            } else gain = 0;
        }
        if (gain > 0) {
            a.addStars(gain);
            a.confetti();
        }
    }

    private static int countLines(CharSequence s) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) == '\n') n++;
        return n;
    }

    /** Sentences: the child's own word goes onto their line. */
    private void addToLine(HandPad.Report r) {
        Bitmap bm = pad.inkPicture(Ui.dp(a, 46));
        if (bm == null) return;
        if (lineScores.isEmpty()) strip.removeAllViews();
        while (lineScores.size() > word) { // rewriting a word replaces it
            lineScores.remove(lineScores.size() - 1);
            strip.removeViewAt(strip.getChildCount() - 1);
        }
        lineScores.add(r.score);
        ImageView iv = new ImageView(a);
        iv.setImageBitmap(bm);
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(Ui.WRAP, Ui.WRAP);
        l.rightMargin = Ui.dp(a, 14);
        strip.addView(iv, l);
        stripScroll.post(() -> stripScroll.fullScroll(View.FOCUS_RIGHT));
    }
}

/**
 * A copy-book page: the model on a small ruled line at the top, a big ruled line to write on, and the teacher's
 * corrections drawn on top after a check.
 */
final class HandPad extends View {
    static final class Report {
        float score;
        final List<String> fix = new ArrayList<>(), good = new ArrayList<>();
    }

    /** Ruled lines for one row: top, middle (x-height / Hindi top line), base (where letters sit), bottom. */
    private static final class Rule {
        float top, mid, base, bottom, size, x;
    }

    private static final float SC = 0.25f;
    /** Error step for scoring, in cells of the 96-cell grid. */
    private static final float UNIT = 3f;
    private final String lang;
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG), model = new Paint(Paint.ANTI_ALIAS_FLAG),
            ghost = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG), dash = new Paint(Paint.ANTI_ALIAS_FLAG),
            margin = new Paint(Paint.ANTI_ALIAS_FLAG), mark = new Paint(Paint.ANTI_ALIAS_FLAG), red = new Paint(Paint.ANTI_ALIAS_FLAG),
            hilite = new Paint(Paint.ANTI_ALIAS_FLAG), badge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<Path> strokes = new ArrayList<>();
    private Path cur;
    private float lx, ly;
    private String line1 = "", target = "";
    private int hlStart, hlEnd;
    private boolean trace;
    private final Rule r1 = new Rule(), r2 = new Rule();
    private float asc, mid, desc; // font metrics at size 100
    private final float penW;
    // correction overlay
    private Path corr;
    private final List<RectF> weak = new ArrayList<>();
    private String badgeText;
    Runnable onInk;

    HandPad(Context c, String lang) {
        super(c);
        this.lang = lang;
        penW = Ui.dp(c, 6.5f);
        ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeCap(Paint.Cap.ROUND);
        ink.setStrokeJoin(Paint.Join.ROUND);
        ink.setStrokeWidth(penW);
        ink.setColor(0xFF1A237E);
        Typeface tf = Fonts.script(lang);
        for (Paint p : new Paint[]{model, ghost}) p.setTypeface(tf);
        model.setColor(0xFF37474F);
        ghost.setColor(0x33283593);
        line.setStrokeWidth(Ui.dp(c, 1.2f));
        dash.setStrokeWidth(Ui.dp(c, 1f));
        dash.setPathEffect(new DashPathEffect(new float[]{Ui.dp(c, 6), Ui.dp(c, 5)}, 0));
        dash.setColor(0xFF90CAF9);
        margin.setColor(0x99E57373);
        margin.setStrokeWidth(Ui.dp(c, 1.5f));
        red.setStyle(Paint.Style.STROKE);
        red.setStrokeWidth(Ui.dp(c, 2.2f));
        red.setColor(0xCCD32F2F);
        mark.setStyle(Paint.Style.STROKE);
        mark.setStrokeWidth(Ui.dp(c, 2.5f));
        mark.setColor(0xFFD32F2F);
        hilite.setColor(0x66FFEB3B);
        badge.setColor(0xFFD32F2F);
        badge.setTextAlign(Paint.Align.CENTER);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        setBackground(Ui.round(0xFFFFFDF3, Ui.dp(c, 18)));
        measure(tf);
    }

    /** Font metrics for the ruled lines: tallest parts, middle line and lowest parts of this script. */
    private void measure(Typeface tf) {
        Paint p = new Paint();
        p.setTypeface(tf);
        p.setTextSize(100);
        Rect b = new Rect();
        String up, md, down;
        if (lang.equals("hi")) {
            up = "किंकीकेकैट";
            md = "कमन";
            down = "कुकृकूरु";
        } else if (lang.equals("kn")) {
            up = "ಕಿಕೀಕೆಕ";
            md = "ಅಎ";
            down = "ಕ್ಕಕ್ರಕ್ತ";
        } else {
            up = "Hdlkb";
            md = "xvwz";
            down = "gjpqy";
        }
        p.getTextBounds(up, 0, up.length(), b);
        asc = -b.top;
        p.getTextBounds(md, 0, md.length(), b);
        mid = -b.top;
        p.getTextBounds(down, 0, down.length(), b);
        desc = Math.max(b.bottom, 8);
    }

    void set(String line1, int hlStart, int hlEnd, String target, boolean trace) {
        this.line1 = line1;
        this.hlStart = hlStart;
        this.hlEnd = hlEnd;
        this.target = target;
        this.trace = trace;
        strokes.clear();
        clearMarks();
        layoutRows();
        invalidate();
    }

    void undo() {
        if (!strokes.isEmpty()) strokes.remove(strokes.size() - 1);
        clearMarks();
        invalidate();
    }

    void clear() {
        strokes.clear();
        clearMarks();
        invalidate();
    }

    private void clearMarks() {
        corr = null;
        weak.clear();
        badgeText = null;
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        layoutRows();
    }

    private void layoutRows() {
        float w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;
        float split = h * 0.34f;
        fit(r1, line1, Ui.dp(getContext(), 8), split, w);
        fit(r2, target, split + Ui.dp(getContext(), 6), h - Ui.dp(getContext(), 6), w);
    }

    /** Size the text so its ruled band fills the row and the text fits the width; centre it. */
    private void fit(Rule r, String text, float top, float bottom, float w) {
        float rowH = bottom - top, band = asc + desc;
        float size = 100 * rowH * 0.8f / band;
        model.setTextSize(size);
        float tw = Math.max(1, model.measureText(text)), maxW = w - Ui.dp(getContext(), 84); // room for the margin line and the glyphs' own overhang
        if (tw > maxW) size *= maxW / tw;
        model.setTextSize(size);
        float k = size / 100f;
        r.size = size;
        r.base = top + (rowH - band * k) / 2 + asc * k;
        r.top = r.base - asc * k;
        r.mid = r.base - mid * k;
        r.bottom = r.base + desc * k;
        r.x = Ui.dp(getContext(), 40) + (w - Ui.dp(getContext(), 56) - model.measureText(text)) / 2;
    }

    // ---- writing ----

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = Math.max(getHeight() * 0.34f, e.getY());
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                if (corr != null) {
                    clearMarks();
                }
                cur = new Path();
                cur.moveTo(x, y);
                cur.lineTo(x + 0.1f, y + 0.1f);
                strokes.add(cur);
                lx = x;
                ly = y;
                if (onInk != null) onInk.run();
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (cur != null) {
                    for (int i = 0; i < e.getHistorySize(); i++) {
                        float hx = e.getHistoricalX(i), hy = Math.max(getHeight() * 0.34f, e.getHistoricalY(i));
                        cur.quadTo(lx, ly, (hx + lx) / 2, (hy + ly) / 2);
                        lx = hx;
                        ly = hy;
                    }
                    cur.quadTo(lx, ly, (x + lx) / 2, (y + ly) / 2);
                    lx = x;
                    ly = y;
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (cur != null) cur.lineTo(x, y);
                cur = null;
                invalidate();
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    // ---- drawing ----

    private void drawRule(Canvas c, Rule r, boolean big) {
        float l = Ui.dp(getContext(), 10), rt = getWidth() - Ui.dp(getContext(), 10);
        boolean hi = lang.equals("hi");
        line.setColor(0xFF90CAF9);
        c.drawLine(l, r.top, rt, r.top, line);
        if (hi) { // Hindi: the top line (shirorekha) is the strong one
            line.setColor(0xFF1E88E5);
            line.setStrokeWidth(Ui.dp(getContext(), big ? 2f : 1.4f));
            c.drawLine(l, r.mid, rt, r.mid, line);
        } else c.drawLine(l, r.mid, rt, r.mid, dash);
        line.setColor(0xFFE57373); // the line letters sit on
        line.setStrokeWidth(Ui.dp(getContext(), big ? 2f : 1.4f));
        c.drawLine(l, r.base, rt, r.base, line);
        line.setStrokeWidth(Ui.dp(getContext(), 1.2f));
        line.setColor(0xFF90CAF9);
        c.drawLine(l, r.bottom, rt, r.bottom, line);
    }

    @Override
    protected void onDraw(Canvas c) {
        float h = getHeight();
        c.drawLine(Ui.dp(getContext(), 34), 0, Ui.dp(getContext(), 34), h, margin);
        // row 1: the model, with the word to write now highlighted
        drawRule(c, r1, false);
        model.setTextSize(r1.size);
        if (hlEnd > hlStart && hlEnd - hlStart < line1.length()) {
            float x0 = r1.x + model.measureText(line1, 0, hlStart), x1 = r1.x + model.measureText(line1, 0, hlEnd);
            c.drawRoundRect(x0 - 4, r1.top, x1 + 4, r1.bottom, 10, 10, hilite);
        }
        c.drawText(line1, r1.x, r1.base, model);
        // row 2: where the child writes
        drawRule(c, r2, true);
        if (trace) {
            ghost.setTextSize(r2.size);
            c.drawText(target, r2.x, r2.base, ghost);
        }
        for (RectF w : weak) c.drawRoundRect(w, 24, 24, hilite);
        for (Path s : strokes) c.drawPath(s, ink);
        if (corr != null) c.drawPath(corr, red);
        for (RectF w : weak) c.drawOval(w, mark);
        if (badgeText != null) {
            float r = Ui.dp(getContext(), 22), cx = getWidth() - r - Ui.dp(getContext(), 8), cy = getHeight() * 0.34f + r + Ui.dp(getContext(), 4);
            c.drawCircle(cx, cy, r, mark);
            badge.setTextSize(r * (badgeText.length() > 1 ? 0.9f : 1.1f));
            c.drawText(badgeText, cx, cy + badge.getTextSize() * 0.36f, badge);
        }
    }

    // ---- checking ----
    // The model letters and the child's writing are both drawn into the same grid (each stretched to fill it, so
    // writing of any size or place can be compared). Then: how much of the child's line lies on the letters
    // (precision), and how much of the middle of every letter stroke the child went along (coverage).

    private static boolean[] cells(Bitmap bm, int gw, int gh) {
        int stride = bm.getRowBytes();
        byte[] px = new byte[stride * gh];
        bm.copyPixelsToBuffer(java.nio.ByteBuffer.wrap(px));
        bm.recycle();
        boolean[] out = new boolean[gw * gh];
        for (int y = 0; y < gh; y++) for (int x = 0; x < gw; x++) out[y * gw + x] = (px[y * stride + x] & 0xFF) > 100;
        return out;
    }

    /** Distance (in cells) from every cell to the nearest cell where on[i] == want; two-pass chamfer. */
    private static float[] distance(boolean[] on, boolean want, int gw, int gh) {
        float big = 1e6f, d1 = 1f, d2 = 1.4142f;
        float[] d = new float[gw * gh];
        for (int i = 0; i < d.length; i++) d[i] = on[i] == want ? 0 : big;
        for (int y = 0; y < gh; y++)
            for (int x = 0; x < gw; x++) {
                int i = y * gw + x;
                float v = d[i];
                if (x > 0) v = Math.min(v, d[i - 1] + d1);
                if (y > 0) {
                    v = Math.min(v, d[i - gw] + d1);
                    if (x > 0) v = Math.min(v, d[i - gw - 1] + d2);
                    if (x < gw - 1) v = Math.min(v, d[i - gw + 1] + d2);
                }
                d[i] = v;
            }
        for (int y = gh - 1; y >= 0; y--)
            for (int x = gw - 1; x >= 0; x--) {
                int i = y * gw + x;
                float v = d[i];
                if (x < gw - 1) v = Math.min(v, d[i + 1] + d1);
                if (y < gh - 1) {
                    v = Math.min(v, d[i + gw] + d1);
                    if (x < gw - 1) v = Math.min(v, d[i + gw + 1] + d2);
                    if (x > 0) v = Math.min(v, d[i + gw - 1] + d2);
                }
                d[i] = v;
            }
        return d;
    }

    /**
     * The average lean, in degrees, of the nearly upright parts of these lines (within 35 degrees of straight up):
     * positive when their tops lean to the right. Each piece counts by its length.
     */
    private static float verticalLean(List<Path> paths) {
        float[] p = new float[2], q = new float[2];
        double sum = 0, len = 0;
        for (Path path : paths) {
            android.graphics.PathMeasure pm = new android.graphics.PathMeasure(path, false);
            do {
                float L = pm.getLength(), step = 6;
                if (L < step) continue;
                pm.getPosTan(0, p, null);
                for (float d = step; d <= L; d += step) {
                    pm.getPosTan(d, q, null);
                    float dx = q[0] - p[0], dy = q[1] - p[1];
                    if (dy < 0) { dx = -dx; dy = -dy; } // always measure going down
                    float seg = (float) Math.hypot(dx, dy);
                    double ang = Math.toDegrees(Math.atan2(dx, dy)); // + : the bottom is to the right, so the top leans left
                    if (seg > 0 && Math.abs(ang) < 35) {
                        sum += -ang * seg;
                        len += seg;
                    }
                    p[0] = q[0];
                    p[1] = q[1];
                }
            } while (pm.nextContour());
        }
        return len == 0 ? 0 : (float) (sum / len);
    }

    /** Widest horizontal line in the top third, as a share of the width (Hindi's top line). */
    private static float topLine(boolean[] m, int gw, int gh) {
        float best = 0;
        for (int y = 0; y < Math.max(2, gh * 0.3f); y++) {
            int n = 0;
            for (int x = 0; x < gw; x++) {
                boolean on = false;
                for (int dy = -1; dy <= 1 && !on; dy++) {
                    int yy = y + dy;
                    if (yy >= 0 && yy < gh && m[yy * gw + x]) on = true;
                }
                if (on) n++;
            }
            best = Math.max(best, n / (float) gw);
        }
        return best;
    }

    private RectF inkBounds() {
        RectF all = new RectF(), b = new RectF();
        boolean first = true;
        for (Path s : strokes) {
            s.computeBounds(b, true);
            if (first) all.set(b);
            else all.union(b);
            first = false;
        }
        return all;
    }

    Report check() {
        if (strokes.isEmpty() || getWidth() == 0) return null;
        model.setTextSize(r2.size);
        Path mp = new Path();
        model.getTextPath(target, 0, target.length(), r2.x, r2.base, mp);
        RectF mb = new RectF();
        mp.computeBounds(mb, true);
        RectF kb = inkBounds();
        float minSide = Ui.dp(getContext(), 14);
        if (kb.width() < minSide && kb.height() < minSide) return null;
        // a straight line (like "l" or "-") has no width or height: give the box some room
        if (kb.width() < mb.width() * 0.12f) kb.inset(-(mb.width() * 0.12f - kb.width()) / 2, 0);
        if (kb.height() < mb.height() * 0.12f) kb.inset(0, -(mb.height() * 0.12f - kb.height()) / 2);

        float aspect = mb.width() / Math.max(1f, mb.height());
        int gw = aspect >= 1 ? 96 : Math.max(16, Math.round(96 * aspect)), gh = aspect >= 1 ? Math.max(16, Math.round(96 / aspect)) : 96;
        RectF grid = new RectF(0, 0, gw, gh);
        Matrix toM = new Matrix(), toK = new Matrix();
        toM.setRectToRect(mb, grid, Matrix.ScaleToFit.FILL);
        toK.setRectToRect(kb, grid, Matrix.ScaleToFit.FILL);

        Bitmap bm = Bitmap.createBitmap(gw, gh, Bitmap.Config.ALPHA_8);
        Canvas c = new Canvas(bm);
        Path t = new Path();
        mp.transform(toM, t);
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        c.drawPath(t, fill);
        boolean[] M = cells(bm, gw, gh);
        bm = Bitmap.createBitmap(gw, gh, Bitmap.Config.ALPHA_8);
        c = new Canvas(bm);
        Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(1.6f);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        for (Path s : strokes) {
            s.transform(toK, t);
            c.drawPath(t, line);
        }
        boolean[] K = cells(bm, gw, gh);

        float[] toModel = distance(M, true, gw, gh), toInk = distance(K, true, gw, gh), depth = distance(M, false, gw, gh);
        float half = 1;
        for (int i = 0; i < M.length; i++) if (M[i]) half = Math.max(half, depth[i]);
        boolean[] core = new boolean[M.length];
        for (int i = 0; i < M.length; i++) core[i] = M[i] && depth[i] >= 0.5f * half;

        Report rep = new Report();
        float[] f = match(K, core, toModel, toInk, half, trace, gw, 0, gw);
        float miss = f[0], extra = f[1], shape = f[2], score = shape;
        if (shape >= 0.72f) rep.good.add("Good letter shapes");
        else if (miss > extra + 0.12f) rep.fix.add("Some parts are missing — compare with the red outline");
        else if (extra > miss + 0.12f) rep.fix.add("Extra lines — write only the letters you see");
        else rep.fix.add("Shapes need care — follow the red outline");

        // weak letters (more than one letter): the same match, letter by letter
        BreakIterator bi = BreakIterator.getCharacterInstance();
        bi.setText(target);
        List<int[]> clusters = new ArrayList<>();
        for (int s = bi.first(), e = bi.next(); e != BreakIterator.DONE; s = e, e = bi.next()) {
            if (Character.isWhitespace(target.charAt(s)) || Character.getType(target.charAt(s)) == Character.OTHER_PUNCTUATION) continue;
            int[] last = clusters.isEmpty() ? null : clusters.get(clusters.size() - 1);
            // older Android splits joined letters (ನ್ನ, क्ष) after the virama; keep a joined letter whole
            if (last != null && last[1] == s && isVirama(target.charAt(s - 1))) last[1] = e;
            else clusters.add(new int[]{s, e});
        }
        List<String> weakLetters = new ArrayList<>();
        if (clusters.size() > 1) {
            for (int[] cl : clusters) {
                float x0 = r2.x + model.measureText(target, 0, cl[0]), x1 = r2.x + model.measureText(target, 0, cl[1]);
                int g0 = Math.max(0, (int) ((x0 - mb.left) / mb.width() * gw)), g1 = Math.min(gw, (int) Math.ceil((x1 - mb.left) / mb.width() * gw));
                if (g1 - g0 < 2) continue;
                float[] lf = match(K, core, toModel, toInk, half, trace, gw, g0, g1);
                if (lf[3] < 4) continue; // too little letter here to judge
                if (lf[2] < 0.6f) {
                    weakLetters.add(target.substring(cl[0], cl[1]));
                    float fx0 = g0 / (float) gw, fx1 = g1 / (float) gw;
                    weak.add(new RectF(kb.left + fx0 * kb.width() - 8, kb.top - 14, kb.left + fx1 * kb.width() + 8, kb.bottom + 14));
                }
            }
            if (!weakLetters.isEmpty()) rep.fix.add("Look again at: " + join(weakLetters));
        }

        // size and sitting on the line (the lines are the same in Trace and Copy)
        float pen = penW / 2, band = r2.bottom - r2.top;
        float kTop = kb.top - pen, kBottom = kb.bottom + pen, kh = kBottom - kTop, kw = kb.width() + penW;
        float hr = kh / mb.height(), dBase = (kBottom - mb.bottom) / band, dTop = (kTop - mb.top) / band;
        boolean sizeOk = hr <= 1.4f && hr >= 0.65f;
        if (hr > 1.4f) { rep.fix.add("Too big — keep the letters between the lines"); score -= 0.08f; }
        else if (hr < 0.65f) { rep.fix.add("Too small — make the letters reach the lines"); score -= 0.08f; }
        else rep.good.add("Good size");
        if (dBase > 0.2f && dTop > 0.08f) { rep.fix.add("Going below the line — rest the letters on the red line"); score -= 0.06f; }
        else if (dBase < -0.2f && dTop < -0.08f) { rep.fix.add("Floating up — let the letters sit on the red line"); score -= 0.06f; }
        else if (sizeOk) rep.good.add("Sitting nicely on the line");

        // slant
        // the upright strokes: their average angle, compared with the model letters' own
        List<Path> modelPaths = new ArrayList<>();
        modelPaths.add(mp);
        float lean = verticalLean(strokes) - verticalLean(modelPaths);
        if (lean > 7) { rep.fix.add("Leaning to the right — stand the letters up straight"); score -= 0.05f; }
        else if (lean < -7) { rep.fix.add("Leaning to the left — stand the letters up straight"); score -= 0.05f; }
        else rep.good.add("Upright letters");

        // spacing (words)
        if (clusters.size() >= 3) {
            float sr = (kw / mb.width()) / (kh / mb.height());
            if (sr > 1.45f) { rep.fix.add("Letters are spread out — keep them closer"); score -= 0.05f; }
            else if (sr < 0.68f) { rep.fix.add("Letters are squeezed — leave a little space"); score -= 0.05f; }
            else rep.good.add("Even spacing");
        }

        // Hindi: the top line (shirorekha) joins the letters
        if (lang.equals("hi")) {
            float want = topLine(M, gw, gh), got = topLine(K, gw, gh);
            if (want >= 0.55f && got < want * 0.72f) { rep.fix.add("Draw the top line (शिरोरेखा) across the letters"); score -= 0.08f; }
            else if (want >= 0.55f) rep.good.add("Top line (शिरोरेखा) drawn");
        }

        rep.score = Math.max(0, Math.min(1, score));

        // the correct shape in red, placed over the child's writing
        Matrix back = new Matrix();
        back.setRectToRect(mb, new RectF(kb.left - pen, kTop, kb.right + pen, kBottom), Matrix.ScaleToFit.FILL);
        Path p = new Path();
        mp.transform(back, p);
        corr = rep.score >= 0.9f ? null : p;
        badgeText = Handwriting.grade(rep.score);
        invalidate();
        return rep;
    }

    /** The Kannada or Devanagari sign that joins a letter to the next one. */
    private static boolean isVirama(char ch) {
        return ch == '್' || ch == '्';
    }

    /**
     * For the grid columns g0..g1: [0] how far, on average, the letter's strokes are from the child's line (missing
     * parts), [1] how far the child's line strays from the letter (extra lines), both in steps of UNIT grid cells beyond a
     * small allowance; [2] the score made from them (1 = perfect); [3] the amount of letter in these columns.
     */
    private static float[] match(boolean[] K, boolean[] core, float[] toModel, float[] toInk, float half, boolean trace, int gw, int g0, int g1) {
        float aP = (trace ? 0.3f : 0.45f) * half, aC = (trace ? 0.6f : 0.8f) * half;
        int cn = 0, kn = 0;
        float sumC = 0, sumP = 0;
        int gh = K.length / gw;
        for (int y = 0; y < gh; y++)
            for (int x = g0; x < g1; x++) {
                int i = y * gw + x;
                if (core[i]) { cn++; sumC += Math.max(0, toInk[i] - aC) / UNIT; }
                if (K[i]) { kn++; sumP += Math.max(0, toModel[i] - aP) / UNIT; }
            }
        float miss = cn == 0 ? 0 : sumC / cn, extra = kn == 0 ? 3 : sumP / kn;
        return new float[]{miss, extra, 1f / (1f + 1.5f * (miss + extra)), cn};
    }

    private static String join(List<String> l) {
        StringBuilder b = new StringBuilder();
        for (String s : l) b.append(b.length() == 0 ? "" : "  ").append(s);
        return b.toString();
    }

    /** The child's writing alone, cropped and scaled to the given height (for the sentence line). */
    Bitmap inkPicture(int height) {
        if (strokes.isEmpty()) return null;
        RectF all = new RectF(), b = new RectF();
        boolean first = true;
        for (Path s : strokes) {
            s.computeBounds(b, true);
            if (first) all.set(b);
            else all.union(b);
            first = false;
        }
        all.inset(-penW, -penW);
        float k = height / Math.max(1f, all.height());
        int bw = Math.max(1, (int) (all.width() * k));
        Bitmap bm = Bitmap.createBitmap(bw, height, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bm);
        c.scale(k, k);
        c.translate(-all.left, -all.top);
        Paint p = new Paint(ink);
        p.setStrokeWidth(Math.max(penW, 2.2f / k));
        for (Path s : strokes) c.drawPath(s, p);
        return bm;
    }
}
