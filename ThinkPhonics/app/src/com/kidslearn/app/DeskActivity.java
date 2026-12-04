package com.kidslearn.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.text.Html;
import android.text.InputType;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Interview Desk on the phone (the mobile version of the Windows app): a candidate fills in their details and
 * takes a timed multiple-choice test whose difficulty matches their experience; the hiring team opens the admin
 * panel (its own password) to see results, read every answer, add notes and mark Selected or Rejected.
 * A phone number cannot take the test again while an earlier attempt is waiting for a decision (retake rule).
 * Data stays on this phone (CSV files in the app's storage) and can be exported as CSV.
 */
public class DeskActivity extends Activity {
    private static final int ACCENT = 0xFF283593, BG = 0xFFF4F6F8, INK = 0xFF1B2430, DIM = 0xFF667085, GOOD = 0xFF2E7D32, BAD = 0xFFC62828;
    private static final String[] TOPICS = {"Computers", "Mathematics", "Science and Nature", "Gadgets", "General Knowledge"};
    private static final int[] TOPIC_ID = {18, 19, 17, 30, 9};
    private static final int REQ_EXPORT = 7;

    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private SharedPreferences prefs;
    private File dir;
    private boolean inQuiz;
    private CountDownTimer timer;
    private String exportText;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("desk", MODE_PRIVATE);
        dir = new File(getFilesDir(), "interview");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        getWindow().setStatusBarColor(0xFF1A237E);
        home();
    }

    @Override
    protected void onDestroy() {
        if (timer != null) timer.cancel();
        io.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (inQuiz) {
            new AlertDialog.Builder(this).setTitle("Leave the interview?")
                    .setMessage("The interview is not finished. Answers given so far are saved and the attempt counts.")
                    .setPositiveButton("Keep going", null)
                    .setNegativeButton("Leave", (d, w) -> {
                        if (quiz != null) quiz.finish();
                    }).show();
            return;
        }
        if (onHome) super.onBackPressed();
        else home();
    }

    // ---- small UI helpers ----

    private boolean onHome;

    private LinearLayout screen(String title, boolean isHome) {
        onHome = isHome;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        TextView bar = text(title, 20, Color.WHITE, true);
        bar.setBackgroundColor(ACCENT);
        bar.setPadding(dp(18), dp(16), dp(18), dp(16));
        root.addView(bar);
        ScrollView sv = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18), dp(14), dp(18), dp(24));
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        return body;
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private TextView text(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private TextView button(LinearLayout parent, String label, boolean primary, Runnable r) {
        TextView b = text(label, 16, primary ? Color.WHITE : ACCENT, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(12), dp(13), dp(12), dp(13));
        b.setBackground(Ui.round(primary ? ACCENT : Color.WHITE, dp(12)));
        b.setOnClickListener(v -> r.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(10);
        if (parent != null) parent.addView(b, lp);
        return b;
    }

    private EditText field(LinearLayout parent, String label, int type) {
        TextView l = text(label, 13, DIM, false);
        l.setPadding(0, dp(12), 0, dp(4));
        parent.addView(l);
        EditText e = new EditText(this);
        e.setInputType(type);
        e.setSingleLine(true);
        e.setBackground(Ui.round(Color.WHITE, dp(10)));
        e.setPadding(dp(12), dp(10), dp(12), dp(10));
        parent.addView(e, new LinearLayout.LayoutParams(-1, -2));
        return e;
    }

    private LinearLayout card(LinearLayout parent) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(Ui.round(Color.WHITE, dp(14)));
        c.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(10);
        parent.addView(c, lp);
        return c;
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }

    private void info(String title, String msg) {
        new AlertDialog.Builder(this).setTitle(title).setMessage(msg).setPositiveButton("OK", null).show();
    }

    // ---- settings ----

    private int setting(String k, int def) {
        return prefs.getInt(k, def);
    }

    private String topic() {
        return prefs.getString("topic", "Computers");
    }

    // ---- candidate home ----

    private void home() {
        inQuiz = false;
        LinearLayout b = screen("🧑‍💼 Interview Desk", true);
        b.addView(text("Fill in your details to begin. Questions are chosen to match your experience.", 15, DIM, false));
        final EditText name = field(b, "Full name", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        final EditText phone = field(b, "Phone number", InputType.TYPE_CLASS_PHONE);
        final EditText email = field(b, "Email", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        final EditText years = field(b, "Total experience (years)", InputType.TYPE_CLASS_NUMBER);
        final TextView status = text("", 14, DIM, false);
        final TextView[] startRef = new TextView[1];
        startRef[0] = button(b, "Start interview", true, () -> {
            String n = name.getText().toString().trim(), p = phone.getText().toString().trim(), em = email.getText().toString().trim();
            int digits = p.replaceAll("\\D", "").length();
            int y;
            try {
                y = Math.max(0, Math.min(50, Integer.parseInt(years.getText().toString().trim())));
            } catch (NumberFormatException e) {
                y = 0;
            }
            if (n.length() < 2) {
                info("Interview Desk", "Please enter your full name.");
                return;
            }
            if (digits < 7 || digits > 15 || !p.matches("[0-9+\\-() ]+")) {
                info("Interview Desk", "Please enter a valid phone number.");
                return;
            }
            if (!em.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
                info("Interview Desk", "Please enter a valid email address.");
                return;
            }
            final int yrs = y;
            startRef[0].setEnabled(false);
            status.setText("Getting questions…");
            io.execute(() -> {
                String key = phoneKey(p);
                String blocked = blocked(readCandidates(), key);
                if (blocked != null) {
                    main.post(() -> {
                        startRef[0].setEnabled(true);
                        status.setText("");
                        info("Interview Desk", blocked);
                    });
                    return;
                }
                final String[] level = new String[1];
                final List<String[]> qs = questionSet(yrs, level);
                main.post(() -> {
                    startRef[0].setEnabled(true);
                    status.setText("");
                    if (qs.size() < 3) {
                        info("Interview Desk", "No questions are available for " + topic() + " yet. Connect to the internet once, or choose another topic in Settings.");
                        return;
                    }
                    String[] c = new String[CAND_COLS];
                    for (int i = 0; i < c.length; i++) c[i] = "";
                    c[0] = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
                    c[1] = n;
                    c[2] = p;
                    c[3] = key;
                    c[4] = em;
                    c[5] = String.valueOf(yrs);
                    c[6] = level[0];
                    c[7] = String.valueOf(System.currentTimeMillis());
                    c[10] = String.valueOf(qs.size());
                    c[12] = "Pending";
                    io.execute(() -> {
                        List<String[]> all = readCandidates();
                        all.add(c);
                        writeCandidates(all);
                    });
                    quiz = new Quiz(c, qs);
                    quiz.show();
                });
            });
        });
        b.addView(status);
        TextView note = text("\nYour answers are saved on this phone for the hiring team. You cannot go back to a question once you move on.", 13, DIM, false);
        b.addView(note);
        LinearLayout row = new LinearLayout(this);
        row.setPadding(0, dp(30), 0, 0);
        b.addView(row);
        TextView admin = button(null, "🔐 Admin panel", false, this::adminLogin);
        row.addView(admin, new LinearLayout.LayoutParams(-1, -2));
    }

    // ---- the test ----

    private Quiz quiz;

    private final class Quiz {
        final String[] cand;
        final List<String[]> qs;
        final List<String[]> answers = new ArrayList<>();
        int index, chosen = -1;
        List<String> choices;

        Quiz(String[] cand, List<String[]> qs) {
            this.cand = cand;
            this.qs = qs;
        }

        void show() {
            inQuiz = true;
            index = 0;
            next();
        }

        void next() {
            if (timer != null) timer.cancel();
            if (index >= qs.size()) {
                finish();
                return;
            }
            final String[] q = qs.get(index);
            choices = new ArrayList<>();
            for (int i = 4; i <= 6; i++) if (!q[i].isEmpty()) choices.add(q[i]);
            choices.add(q[3]);
            Collections.shuffle(choices);
            chosen = -1;
            LinearLayout b = screen("Question " + (index + 1) + " of " + qs.size(), false);
            final TextView clock = text("", 15, DIM, true);
            clock.setGravity(Gravity.END);
            b.addView(clock);
            TextView level = text(cap(q[1]), 13, DIM, false);
            b.addView(level);
            TextView qt = text(q[2], 20, INK, true);
            qt.setPadding(0, dp(8), 0, dp(10));
            b.addView(qt);
            final List<TextView> opts = new ArrayList<>();
            for (int i = 0; i < choices.size(); i++) {
                final int k = i;
                TextView o = text((i + 1) + ".  " + choices.get(i), 17, INK, false);
                o.setPadding(dp(14), dp(14), dp(14), dp(14));
                o.setBackground(Ui.round(Color.WHITE, dp(12)));
                o.setOnClickListener(v -> {
                    chosen = k;
                    for (int j = 0; j < opts.size(); j++)
                        opts.get(j).setBackground(Ui.round(j == k ? 0xFFC5CAE9 : Color.WHITE, dp(12)));
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.topMargin = dp(8);
                b.addView(o, lp);
                opts.add(o);
            }
            button(b, index == qs.size() - 1 ? "Finish" : "Next", true, this::record);
            b.addView(text("Choose an answer, then Next. You cannot go back.", 13, DIM, false));
            int secs = setting("seconds", 60);
            if (secs > 0) {
                timer = new CountDownTimer(secs * 1000L, 1000) {
                    @Override
                    public void onTick(long left) {
                        long s = left / 1000;
                        clock.setText("Time left: " + s + " s");
                        clock.setTextColor(s <= 10 ? BAD : DIM);
                    }

                    @Override
                    public void onFinish() {
                        record();
                    }
                };
                timer.start();
            }
        }

        void record() {
            if (index >= qs.size()) return;
            String[] q = qs.get(index);
            String pick = chosen >= 0 ? choices.get(chosen) : "";
            answers.add(new String[]{cand[0], String.valueOf(index + 1), q[1], q[2], pick, q[3], pick.equals(q[3]) ? "Yes" : "No"});
            index++;
            next();
        }

        void finish() {
            if (timer != null) timer.cancel();
            inQuiz = false;
            int score = 0;
            for (String[] a : answers) if (a[6].equals("Yes")) score++;
            final int sc = score, total = qs.size();
            final List<String[]> ans = new ArrayList<>(answers);
            io.execute(() -> {
                appendAnswers(ans);
                List<String[]> all = readCandidates();
                for (String[] c : all)
                    if (c[0].equals(cand[0])) {
                        c[9] = String.valueOf(sc);
                        c[10] = String.valueOf(total);
                        c[11] = String.valueOf(total == 0 ? 0 : Math.round(sc * 100f / total));
                        c[8] = String.valueOf(System.currentTimeMillis());
                    }
                writeCandidates(all);
            });
            quiz = null;
            int pct = total == 0 ? 0 : Math.round(sc * 100f / total);
            boolean pass = pct >= setting("pass", 60);
            LinearLayout b = screen("Interview complete", false);
            b.addView(text("Thank you, " + cand[1], 22, INK, true));
            b.addView(text("Level: " + cand[6], 14, DIM, false));
            TextView big = text(sc + " / " + total, 46, pass ? GOOD : BAD, true);
            big.setGravity(Gravity.CENTER);
            big.setPadding(0, dp(18), 0, 0);
            b.addView(big);
            TextView p = text(pct + "% correct   (pass mark " + setting("pass", 60) + "%)", 16, INK, false);
            p.setGravity(Gravity.CENTER);
            b.addView(p);
            TextView v = text(pass ? "You reached the pass mark." : "You did not reach the pass mark this time.", 16, pass ? GOOD : BAD, true);
            v.setGravity(Gravity.CENTER);
            v.setPadding(0, dp(8), 0, dp(8));
            b.addView(v);
            b.addView(text("Your result has been saved. The hiring team will review it and make the final decision.", 14, DIM, false));
            button(b, "Done", true, DeskActivity.this::home);
        }
    }

    // ---- admin ----

    private void adminLogin() {
        String hash = prefs.getString("adminHash", "");
        final EditText pw = new EditText(this);
        pw.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        LinearLayout box = new LinearLayout(this);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        box.addView(pw, new LinearLayout.LayoutParams(-1, -2));
        if (hash.isEmpty()) {
            pw.setHint("New admin password (6+ characters)");
            new AlertDialog.Builder(this).setTitle("Create the admin password")
                    .setMessage("The admin panel shows every candidate's answers. Choose a password for the hiring team.")
                    .setView(box).setNegativeButton("Cancel", null)
                    .setPositiveButton("Save", (d, w) -> {
                        String s = pw.getText().toString();
                        if (s.length() < 6) {
                            toast("Use at least 6 characters");
                            return;
                        }
                        setPassword(s);
                        admin("");
                    }).show();
            return;
        }
        pw.setHint("Admin password");
        new AlertDialog.Builder(this).setTitle("Admin panel").setView(box).setNegativeButton("Cancel", null)
                .setPositiveButton("Open", (d, w) -> {
                    if (verify(pw.getText().toString())) admin("");
                    else toast("Wrong password");
                }).show();
    }

    private void setPassword(String pw) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        prefs.edit().putString("adminSalt", Base64.encodeToString(salt, Base64.NO_WRAP))
                .putString("adminHash", Base64.encodeToString(derive(pw, salt), Base64.NO_WRAP)).apply();
    }

    private boolean verify(String pw) {
        try {
            byte[] salt = Base64.decode(prefs.getString("adminSalt", ""), Base64.NO_WRAP);
            byte[] want = Base64.decode(prefs.getString("adminHash", ""), Base64.NO_WRAP);
            return java.security.MessageDigest.isEqual(derive(pw, salt), want);
        } catch (Exception e) {
            return false;
        }
    }

    private static byte[] derive(String pw, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(pw.toCharArray(), salt, 60000, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private void admin(String filter) {
        final LinearLayout b = screen("🔐 Admin · candidates", false);
        final EditText search = field(b, "Search: name, phone or email", InputType.TYPE_CLASS_TEXT);
        search.setText(filter);
        LinearLayout row = new LinearLayout(this);
        b.addView(row);
        TextView go = button(null, "Search", true, () -> admin(search.getText().toString().trim()));
        TextView set = button(null, "Settings", false, this::settings);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMargins(0, dp(10), dp(6), 0);
        row.addView(go, lp);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, -2, 1);
        lp2.setMargins(dp(6), dp(10), 0, 0);
        row.addView(set, lp2);
        final TextView summary = text("Loading…", 14, DIM, false);
        summary.setPadding(0, dp(10), 0, 0);
        b.addView(summary);
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        b.addView(list);
        io.execute(() -> {
            final List<String[]> all = readCandidates();
            main.post(() -> {
                int waiting = 0, selected = 0, rejected = 0;
                for (String[] c : all) {
                    if (c[12].equals("Selected")) selected++;
                    else if (c[12].equals("Rejected")) rejected++;
                    if (!decided(c)) waiting++;
                }
                summary.setText(all.size() + " candidates  ·  " + waiting + " waiting  ·  " + selected + " selected  ·  " + rejected + " rejected");
                String f = filter.toLowerCase(Locale.ROOT);
                for (int i = all.size() - 1; i >= 0; i--) {
                    final String[] c = all.get(i);
                    if (!f.isEmpty() && !(c[1] + " " + c[2] + " " + c[4]).toLowerCase(Locale.ROOT).contains(f)) continue;
                    LinearLayout cd = card(list);
                    cd.addView(text(c[1] + (c[13].isEmpty() ? "  🆕" : ""), 17, INK, true));
                    cd.addView(text(c[2] + "  ·  " + c[4], 13, DIM, false));
                    String done = c[8].isEmpty() ? "not finished" : c[9] + "/" + c[10] + " (" + c[11] + "%)";
                    cd.addView(text(date(c[7]) + "  ·  " + c[6] + "  ·  " + done, 13, DIM, false));
                    TextView st = text(c[12], 14, c[12].equals("Selected") ? GOOD : c[12].equals("Rejected") ? BAD : 0xFFEF6C00, true);
                    cd.addView(st);
                    cd.setOnClickListener(v -> detail(c[0], filter));
                }
                if (list.getChildCount() == 0) list.addView(text("\nNo candidates yet.", 15, DIM, false));
            });
        });
    }

    private void detail(final String id, final String filter) {
        final LinearLayout b = screen("Result", false);
        io.execute(() -> {
            List<String[]> all = readCandidates();
            String[] found = null;
            for (String[] c : all) if (c[0].equals(id)) found = c;
            if (found == null) return;
            if (found[13].isEmpty()) {
                found[13] = String.valueOf(System.currentTimeMillis()); // opened by the hiring team
                writeCandidates(all);
            }
            final String[] c = found;
            final List<String[]> ans = new ArrayList<>();
            for (String[] r : readCsv("answers.csv")) if (r.length >= 7 && r[0].equals(id)) ans.add(r);
            main.post(() -> {
                LinearLayout top = card(b);
                top.addView(text(c[1], 20, INK, true));
                top.addView(text("📞 " + c[2] + "\n✉️ " + c[4] + "\nExperience: " + c[5] + " years  ·  " + c[6] + "\nStarted: " + date(c[7])
                        + (c[8].isEmpty() ? "\nNot finished" : "\nScore: " + c[9] + " / " + c[10] + "  (" + c[11] + "%, pass mark " + setting("pass", 60) + "%)"), 14, DIM, false));
                final TextView status = text("Decision: " + c[12], 16, c[12].equals("Selected") ? GOOD : c[12].equals("Rejected") ? BAD : 0xFFEF6C00, true);
                status.setPadding(0, dp(8), 0, 0);
                top.addView(status);
                final EditText notes = field(b, "Notes for the team", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
                notes.setSingleLine(false);
                notes.setMinLines(2);
                notes.setText(c[15]);
                LinearLayout row = new LinearLayout(this);
                b.addView(row);
                String[] labels = {"✅ Selected", "❌ Rejected", "⏳ Pending"};
                String[] vals = {"Selected", "Rejected", "Pending"};
                for (int i = 0; i < 3; i++) {
                    final String v = vals[i];
                    TextView bt = button(null, labels[i], i == 0, () -> io.execute(() -> {
                        List<String[]> list = readCandidates();
                        for (String[] x : list)
                            if (x[0].equals(id)) {
                                x[12] = v;
                                x[14] = v.equals("Pending") ? "" : String.valueOf(System.currentTimeMillis());
                                x[15] = notes.getText().toString().replace('\n', ' ');
                            }
                        writeCandidates(list);
                        main.post(() -> {
                            toast("Saved: " + v);
                            admin(filter);
                        });
                    }));
                    bt.setTextSize(13);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
                    lp.setMargins(dp(3), dp(10), dp(3), 0);
                    row.addView(bt, lp);
                }
                TextView h = text("\nAnswers", 17, INK, true);
                b.addView(h);
                for (String[] r : ans) {
                    LinearLayout cd = card(b);
                    boolean ok = r[6].equals("Yes");
                    cd.addView(text(r[1] + ". " + r[3], 15, INK, true));
                    cd.addView(text((ok ? "✅ " : "❌ ") + (r[4].isEmpty() ? "(no answer)" : r[4]) + (ok ? "" : "\nCorrect: " + r[5]) + "\n" + cap(r[2]), 14, ok ? GOOD : BAD, false));
                }
                if (ans.isEmpty()) b.addView(text("No answers saved.", 14, DIM, false));
            });
        });
    }

    private void settings() {
        LinearLayout b = screen("⚙️ Settings", false);
        final EditText count = field(b, "Questions per interview (3–30)", InputType.TYPE_CLASS_NUMBER);
        count.setText(String.valueOf(setting("count", 10)));
        final EditText secs = field(b, "Seconds per question (0 = no limit)", InputType.TYPE_CLASS_NUMBER);
        secs.setText(String.valueOf(setting("seconds", 60)));
        final EditText retake = field(b, "Months before the same phone can retake (0–60)", InputType.TYPE_CLASS_NUMBER);
        retake.setText(String.valueOf(setting("retake", 6)));
        final EditText pass = field(b, "Pass mark %", InputType.TYPE_CLASS_NUMBER);
        pass.setText(String.valueOf(setting("pass", 60)));
        TextView tl = text("Topic", 13, DIM, false);
        tl.setPadding(0, dp(12), 0, dp(4));
        b.addView(tl);
        final Spinner topic = new Spinner(this);
        topic.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, TOPICS));
        for (int i = 0; i < TOPICS.length; i++) if (TOPICS[i].equals(topic())) topic.setSelection(i);
        topic.setBackground(Ui.round(Color.WHITE, dp(10)));
        b.addView(topic, new LinearLayout.LayoutParams(-1, dp(48)));
        button(b, "Save settings", true, () -> {
            prefs.edit().putInt("count", clampInt(count, 3, 30, 10)).putInt("seconds", clampInt(secs, 0, 600, 60))
                    .putInt("retake", clampInt(retake, 0, 60, 6)).putInt("pass", clampInt(pass, 0, 100, 60))
                    .putString("topic", TOPICS[topic.getSelectedItemPosition()]).apply();
            toast("Settings saved");
            admin("");
        });
        final TextView bank = text("", 14, DIM, false);
        bank.setPadding(0, dp(16), 0, 0);
        b.addView(bank);
        io.execute(() -> {
            int n = readCsv("questions.csv").size();
            main.post(() -> bank.setText("Saved questions downloaded: " + n + "  ·  built-in questions: " + BUILT_IN.length));
        });
        button(b, "⬇️ Get new questions from the internet", false, () -> {
            bank.setText("Downloading…");
            io.execute(() -> {
                int added = download(TOPICS[topic.getSelectedItemPosition()]);
                main.post(() -> bank.setText(added < 0 ? "Could not reach opentdb.com. Check the internet." : "Added " + added + " new questions."));
            });
        });
        button(b, "📤 Export results (CSV)", false, this::export);
        button(b, "🔑 Change admin password", false, () -> {
            prefs.edit().remove("adminHash").remove("adminSalt").apply();
            adminLogin();
        });
        b.addView(text("\nQuestions from the internet come from the Open Trivia Database (opentdb.com) and are saved on this phone, so later interviews also work offline. Built-in questions are used when nothing is saved for a topic.", 13, DIM, false));
    }

    private static int clampInt(EditText e, int lo, int hi, int def) {
        try {
            return Math.max(lo, Math.min(hi, Integer.parseInt(e.getText().toString().trim())));
        } catch (NumberFormatException x) {
            return def;
        }
    }

    private void export() {
        io.execute(() -> {
            StringBuilder s = new StringBuilder();
            s.append(line(CAND_HEADER)).append("\r\n");
            for (String[] c : readCandidates()) {
                String[] out = c.clone();
                out[7] = iso(c[7]);
                out[8] = iso(c[8]);
                out[13] = iso(c[13]);
                out[14] = iso(c[14]);
                s.append(line(out)).append("\r\n");
            }
            s.append("\r\n").append(line(ANS_HEADER)).append("\r\n");
            for (String[] r : readCsv("answers.csv")) s.append(line(r)).append("\r\n");
            exportText = s.toString();
            main.post(() -> {
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("text/csv");
                i.putExtra(Intent.EXTRA_TITLE, "interview-results-" + new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date()) + ".csv");
                try {
                    startActivityForResult(i, REQ_EXPORT);
                } catch (Exception e) {
                    toast("No app to save files was found");
                }
            });
        });
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_EXPORT || res != RESULT_OK || data == null || data.getData() == null || exportText == null) return;
        final Uri uri = data.getData();
        final String text = exportText;
        io.execute(() -> {
            try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                os.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF}); // so Excel reads the UTF-8 names correctly
                os.write(text.getBytes(StandardCharsets.UTF_8));
                main.post(() -> toast("Results exported"));
            } catch (Exception e) {
                main.post(() -> toast("Could not save the file"));
            }
        });
    }

    // ---- data: candidates.csv, answers.csv, questions.csv ----

    private static final int CAND_COLS = 16;
    private static final String[] CAND_HEADER = {"Id", "Name", "Phone", "PhoneKey", "Email", "ExperienceYears", "Level", "Started", "Completed",
            "Score", "Total", "Percent", "Status", "Viewed", "Decision", "Notes"};
    private static final String[] ANS_HEADER = {"CandidateId", "No", "Difficulty", "Question", "ChosenAnswer", "CorrectAnswer", "IsCorrect"};
    private static final String[] Q_HEADER = {"Topic", "Difficulty", "Question", "CorrectAnswer", "Wrong1", "Wrong2", "Wrong3", "Source"};

    private static boolean decided(String[] c) {
        return !c[13].isEmpty() && !c[12].equals("Pending");
    }

    private static String phoneKey(String p) {
        String d = p.replaceAll("\\D", "");
        return d.length() > 10 ? d.substring(d.length() - 10) : d;
    }

    /** The retake rule: a phone is blocked while an attempt from the last N months is waiting for a decision. */
    private String blocked(List<String[]> all, String key) {
        int months = setting("retake", 6);
        Calendar cut = Calendar.getInstance();
        cut.add(Calendar.MONTH, -months);
        String[] prior = null;
        for (String[] c : all) {
            long started = parseLong(c[7]);
            if (c[3].equals(key) && started > cut.getTimeInMillis() && !decided(c) && (prior == null || started > parseLong(prior[7]))) prior = c;
        }
        if (prior == null) return null;
        Calendar again = Calendar.getInstance();
        again.setTimeInMillis(parseLong(prior[7]));
        again.add(Calendar.MONTH, months);
        return "This phone number already took the interview on " + date(prior[7]) + ".\n\nThat result is still waiting for the hiring team's decision, so a new interview is not allowed yet.\n"
                + "You can try again after a decision has been made, or after " + new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(again.getTime()) + ".";
    }

    private synchronized List<String[]> readCandidates() {
        List<String[]> out = new ArrayList<>();
        for (String[] r : readCsv("candidates.csv")) {
            String[] c = new String[CAND_COLS];
            for (int i = 0; i < CAND_COLS; i++) c[i] = i < r.length ? r[i] : "";
            if (!c[12].equals("Selected") && !c[12].equals("Rejected")) c[12] = "Pending";
            out.add(c);
        }
        return out;
    }

    private synchronized void writeCandidates(List<String[]> list) {
        writeCsv("candidates.csv", CAND_HEADER, list, false);
    }

    private synchronized void appendAnswers(List<String[]> rows) {
        writeCsv("answers.csv", ANS_HEADER, rows, true);
    }

    /** Picks questions for the experience band: freshers get mostly easy ones, seniors mostly hard ones. */
    private List<String[]> questionSet(int years, String[] levelOut) {
        String t = topic();
        List<String[]> pool = new ArrayList<>();
        for (String[] q : readCsv("questions.csv")) if (q.length >= 5 && q[0].equalsIgnoreCase(t)) pool.add(pad(q));
        if (pool.size() < 20) {
            int got = download(t); // top up when online; fine to fail
            if (got > 0) {
                pool.clear();
                for (String[] q : readCsv("questions.csv")) if (q.length >= 5 && q[0].equalsIgnoreCase(t)) pool.add(pad(q));
            }
        }
        for (String[] q : BUILT_IN) if (q[0].equalsIgnoreCase(t) || (pool.size() < 10 && q[0].equals("General Knowledge"))) pool.add(pad(q));
        Collections.shuffle(pool);
        int easy, medium, hard;
        if (years <= 1) { levelOut[0] = "Fresher (0-1 yrs)"; easy = 80; medium = 20; hard = 0; }
        else if (years <= 4) { levelOut[0] = "Junior (2-4 yrs)"; easy = 40; medium = 50; hard = 10; }
        else if (years <= 8) { levelOut[0] = "Mid-level (5-8 yrs)"; easy = 10; medium = 50; hard = 40; }
        else { levelOut[0] = "Senior (9+ yrs)"; easy = 0; medium = 30; hard = 70; }
        int n = setting("count", 10);
        int nHard = Math.round(n * hard / 100f), nMed = Math.round(n * medium / 100f);
        if (nHard + nMed > n) nMed = n - nHard;
        int nEasy = n - nHard - nMed;
        List<String[]> picked = new ArrayList<>();
        take(pool, picked, "easy", nEasy);
        take(pool, picked, "medium", nMed);
        take(pool, picked, "hard", nHard);
        for (String[] q : pool) {
            if (picked.size() >= n) break;
            if (!picked.contains(q)) picked.add(q);
        }
        final List<String> order = java.util.Arrays.asList("easy", "medium", "hard");
        Collections.sort(picked, (x, y) -> order.indexOf(x[1]) - order.indexOf(y[1]));
        return picked;
    }

    private static String[] pad(String[] q) {
        String[] out = new String[8];
        for (int i = 0; i < 8; i++) out[i] = i < q.length ? q[i] : "";
        out[1] = out[1].toLowerCase(Locale.ROOT);
        return out;
    }

    private static void take(List<String[]> pool, List<String[]> out, String diff, int count) {
        for (String[] q : pool) {
            if (count <= 0) return;
            if (q[1].equals(diff) && !out.contains(q)) {
                out.add(q);
                count--;
            }
        }
    }

    /** Downloads 50 questions for the topic and adds the new ones to questions.csv. Returns how many were added, -1 if offline. */
    private synchronized int download(String topic) {
        int id = 18;
        for (int i = 0; i < TOPICS.length; i++) if (TOPICS[i].equals(topic)) id = TOPIC_ID[i];
        try {
            HttpURLConnection con = (HttpURLConnection) new URL("https://opentdb.com/api.php?amount=50&category=" + id + "&type=multiple").openConnection();
            con.setConnectTimeout(10000);
            con.setReadTimeout(15000);
            con.setRequestProperty("User-Agent", "InterviewDesk/1.0");
            String json;
            try (InputStream in = con.getInputStream()) {
                json = new String(readAll(in), StandardCharsets.UTF_8);
            }
            JSONArray res = new JSONObject(json).optJSONArray("results");
            if (res == null) return 0;
            List<String[]> have = readCsv("questions.csv");
            java.util.Set<String> seen = new java.util.HashSet<>();
            for (String[] q : have) if (q.length > 2) seen.add(q[2]);
            List<String[]> add = new ArrayList<>();
            for (int i = 0; i < res.length(); i++) {
                JSONObject o = res.getJSONObject(i);
                String text = decode(o.optString("question"));
                if (text.isEmpty() || seen.contains(text)) continue;
                JSONArray wrong = o.optJSONArray("incorrect_answers");
                String[] q = {topic, o.optString("difficulty").toLowerCase(Locale.ROOT), text, decode(o.optString("correct_answer")), "", "", "", "opentdb.com"};
                for (int k = 0; wrong != null && k < Math.min(3, wrong.length()); k++) q[4 + k] = decode(wrong.optString(k));
                if (q[4].isEmpty()) continue;
                add.add(q);
                seen.add(text);
            }
            if (!add.isEmpty()) writeCsv("questions.csv", Q_HEADER, add, true);
            return add.size();
        } catch (Exception e) {
            return -1;
        }
    }

    private static String decode(String s) {
        return Html.fromHtml(s, Html.FROM_HTML_MODE_LEGACY).toString().trim();
    }

    private static byte[] readAll(InputStream in) throws java.io.IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        return bo.toByteArray();
    }

    // ---- CSV ----

    private static String guard(String s) {
        return !s.isEmpty() && "=+-@\t".indexOf(s.charAt(0)) >= 0 ? "'" + s : s;
    }

    private static String unguard(String s) {
        return s.length() > 1 && s.charAt(0) == '\'' && "=+-@\t".indexOf(s.charAt(1)) >= 0 ? s.substring(1) : s;
    }

    private static String line(String[] fields) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) b.append(',');
            String f = guard(fields[i] == null ? "" : fields[i]);
            if (f.indexOf(',') >= 0 || f.indexOf('"') >= 0 || f.indexOf('\n') >= 0 || f.indexOf('\r') >= 0)
                b.append('"').append(f.replace("\"", "\"\"")).append('"');
            else b.append(f);
        }
        return b.toString();
    }

    /** Data rows of a CSV file (the header is skipped). */
    private List<String[]> readCsv(String name) {
        List<String[]> rows = new ArrayList<>();
        File f = new File(dir, name);
        if (!f.exists()) return rows;
        String text;
        try (FileInputStream in = new FileInputStream(f)) {
            text = new String(readAll(in), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return rows;
        }
        List<String> row = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false, any = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        cur.append('"');
                        i++;
                    } else quoted = false;
                } else cur.append(c);
                continue;
            }
            if (c == '"') {
                quoted = true;
                any = true;
            } else if (c == ',') {
                row.add(unguard(cur.toString()));
                cur.setLength(0);
                any = true;
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') i++;
                if (any || cur.length() > 0) {
                    row.add(unguard(cur.toString()));
                    rows.add(row.toArray(new String[0]));
                }
                row.clear();
                cur.setLength(0);
                any = false;
            } else {
                cur.append(c);
                any = true;
            }
        }
        if (any || cur.length() > 0) {
            row.add(unguard(cur.toString()));
            rows.add(row.toArray(new String[0]));
        }
        if (!rows.isEmpty()) rows.remove(0);
        return rows;
    }

    private void writeCsv(String name, String[] header, List<String[]> rows, boolean append) {
        File f = new File(dir, name);
        boolean fresh = !append || !f.exists();
        StringBuilder s = new StringBuilder();
        if (fresh) s.append(line(header)).append("\r\n");
        for (String[] r : rows) s.append(line(r)).append("\r\n");
        try {
            if (append) {
                try (FileOutputStream out = new FileOutputStream(f, true)) {
                    out.write(s.toString().getBytes(StandardCharsets.UTF_8));
                }
            } else {
                File tmp = new File(dir, name + ".tmp");
                try (FileOutputStream out = new FileOutputStream(tmp)) {
                    out.write(s.toString().getBytes(StandardCharsets.UTF_8));
                }
                //noinspection ResultOfMethodCallIgnored
                tmp.renameTo(f);
            }
        } catch (Exception e) {
            main.post(() -> toast("Could not save: " + e.getMessage()));
        }
    }

    private static long parseLong(String s) {
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String date(String ms) {
        long t = parseLong(ms);
        return t == 0 ? "" : new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(new Date(t));
    }

    private static String iso(String ms) {
        long t = parseLong(ms);
        return t == 0 ? "" : new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT).format(new Date(t));
    }

    private static String cap(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    // ---- built-in questions, so the desk works before it has ever been online: topic, difficulty, question, right, 3 wrong ----

    private static final String[][] BUILT_IN = {
            {"Computers", "easy", "What does CPU stand for?", "Central Processing Unit", "Computer Personal Unit", "Central Program Utility", "Control Processing Unit"},
            {"Computers", "easy", "Which of these is an input device?", "Keyboard", "Monitor", "Printer", "Speaker"},
            {"Computers", "easy", "What does RAM stand for?", "Random Access Memory", "Read Access Memory", "Rapid Action Memory", "Run All Memory"},
            {"Computers", "easy", "Which company makes the Windows operating system?", "Microsoft", "Apple", "Google", "IBM"},
            {"Computers", "easy", "How many bits are in one byte?", "8", "4", "16", "10"},
            {"Computers", "easy", "What does \"www\" stand for in a website address?", "World Wide Web", "Wide World Web", "Web World Wide", "World Web Window"},
            {"Computers", "easy", "Which key combination usually copies selected text?", "Ctrl + C", "Ctrl + V", "Ctrl + X", "Ctrl + Z"},
            {"Computers", "easy", "What is the main circuit board of a computer called?", "Motherboard", "Keyboard", "Dashboard", "Switchboard"},
            {"Computers", "easy", "Which file extension is usually used for a picture?", ".jpg", ".exe", ".mp3", ".docx"},
            {"Computers", "easy", "What does USB stand for?", "Universal Serial Bus", "United System Board", "Universal Storage Bank", "Unified Serial Board"},
            {"Computers", "medium", "Which number system uses only 0 and 1?", "Binary", "Decimal", "Hexadecimal", "Octal"},
            {"Computers", "medium", "What does HTTP stand for?", "HyperText Transfer Protocol", "High Transfer Text Process", "HyperText Transit Program", "Host Text Transfer Protocol"},
            {"Computers", "medium", "Which language is mainly used to style web pages?", "CSS", "SQL", "C", "Python"},
            {"Computers", "medium", "What is 1024 kilobytes equal to?", "1 megabyte", "1 gigabyte", "1 terabyte", "100 kilobytes"},
            {"Computers", "medium", "Which of these is NOT an operating system?", "Oracle", "Linux", "Android", "macOS"},
            {"Computers", "medium", "What does SQL stand for?", "Structured Query Language", "Simple Question Language", "Sequential Query Logic", "System Quality Language"},
            {"Computers", "medium", "What is the hexadecimal number FF in decimal?", "255", "256", "15", "100"},
            {"Computers", "medium", "Which device forwards data packets between networks?", "Router", "Monitor", "Scanner", "Projector"},
            {"Computers", "medium", "What does \"IP\" in IP address stand for?", "Internet Protocol", "Internal Program", "Internet Provider", "Input Port"},
            {"Computers", "medium", "Which data structure works as first in, first out?", "Queue", "Stack", "Tree", "Graph"},
            {"Computers", "hard", "Which sorting algorithm has an average time of O(n log n) and works by divide and conquer with a pivot?", "Quicksort", "Bubble sort", "Insertion sort", "Selection sort"},
            {"Computers", "hard", "In networking, which port does HTTPS use by default?", "443", "80", "21", "25"},
            {"Computers", "hard", "What is the time complexity of binary search on a sorted array?", "O(log n)", "O(n)", "O(n log n)", "O(1)"},
            {"Computers", "hard", "Which layer of the OSI model handles routing?", "Network layer", "Transport layer", "Data link layer", "Session layer"},
            {"Computers", "hard", "Which of these is a NoSQL database?", "MongoDB", "PostgreSQL", "MySQL", "Oracle Database"},
            {"Computers", "hard", "What does ACID stand for in databases?", "Atomicity, Consistency, Isolation, Durability", "Access, Control, Integrity, Data", "Accuracy, Consistency, Integrity, Durability", "Atomicity, Control, Isolation, Data"},
            {"Computers", "hard", "Which HTTP status code means \"Not Found\"?", "404", "200", "500", "301"},
            {"Computers", "hard", "What is the main purpose of a hash function in a hash table?", "To map keys to bucket positions", "To encrypt the table", "To sort the keys", "To compress the values"},
            {"Mathematics", "easy", "What is 15% of 200?", "30", "15", "20", "35"},
            {"Mathematics", "easy", "What is the square root of 144?", "12", "14", "11", "16"},
            {"Mathematics", "medium", "If a train travels 180 km in 3 hours, what is its average speed?", "60 km/h", "50 km/h", "90 km/h", "45 km/h"},
            {"Mathematics", "medium", "What is the next prime number after 29?", "31", "33", "37", "30"},
            {"Mathematics", "hard", "What is the sum of the interior angles of a hexagon?", "720°", "540°", "360°", "900°"},
            {"Mathematics", "hard", "What is the derivative of x²?", "2x", "x", "x²/2", "2"},
            {"General Knowledge", "easy", "What is the capital of India?", "New Delhi", "Mumbai", "Kolkata", "Chennai"},
            {"General Knowledge", "easy", "How many days are there in a leap year?", "366", "365", "364", "360"},
            {"General Knowledge", "easy", "Which planet is known as the Red Planet?", "Mars", "Venus", "Jupiter", "Mercury"},
            {"General Knowledge", "easy", "What is the national animal of India?", "Tiger", "Lion", "Elephant", "Peacock"},
            {"General Knowledge", "medium", "Who wrote India's national anthem?", "Rabindranath Tagore", "Bankim Chandra Chatterjee", "Sarojini Naidu", "Mahatma Gandhi"},
            {"General Knowledge", "medium", "Which gas do plants absorb from the air?", "Carbon dioxide", "Oxygen", "Nitrogen", "Hydrogen"},
            {"General Knowledge", "medium", "In which year did India become independent?", "1947", "1950", "1942", "1857"},
            {"General Knowledge", "hard", "Which Indian mission landed near the Moon's south pole in 2023?", "Chandrayaan-3", "Mangalyaan", "Chandrayaan-1", "Aditya-L1"},
            {"General Knowledge", "hard", "What is the chemical symbol for gold?", "Au", "Ag", "Gd", "Go"},
            {"Science and Nature", "easy", "What is H2O commonly called?", "Water", "Salt", "Hydrogen", "Oxygen"},
            {"Science and Nature", "medium", "What part of the cell contains genetic material?", "Nucleus", "Cell wall", "Cytoplasm", "Membrane"},
            {"Science and Nature", "hard", "What is the speed of light in a vacuum, approximately?", "300,000 km/s", "30,000 km/s", "3,000 km/s", "3,000,000 km/s"},
            {"Gadgets", "easy", "Which company makes the iPhone?", "Apple", "Samsung", "Nokia", "Sony"},
            {"Gadgets", "medium", "What does GPS stand for?", "Global Positioning System", "General Phone Service", "Global Power Supply", "Ground Position Sensor"},
            {"Gadgets", "hard", "What does the \"5G\" in phone networks refer to?", "Fifth generation of mobile networks", "Five gigabytes of data", "Five gigahertz Wi-Fi", "Fifth version of GPS"},
    };
}
