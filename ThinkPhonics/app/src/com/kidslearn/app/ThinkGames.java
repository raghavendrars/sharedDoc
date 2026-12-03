package com.kidslearn.app;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Think & reason: games for logic and critical thinking. Connections, Guess my rule, Twenty questions, Detective,
 * Hidden ships, Mini Sudoku, Peg solitaire, Fact or opinion, What if?, Twist tic-tac-toe (a rule changes mid-game),
 * 2048, Flags and Mix & make.
 */
final class ThinkGames {
    static final int COLOR = 0xFF4527A0;

    private ThinkGames() {
    }

    static Runnable open(final MainActivity a) {
        return HomeScreen.menu(a, "🧠 Think & reason", COLOR,
                new String[]{"🔗  Connections  ·  find the link", "🕵️  Guess my rule", "❓  Twenty questions", "🔍  Detective  ·  who took the cake?",
                        "🚢  Hidden ships", "🔢  Mini Sudoku", "⚪  Peg solitaire (Brainvita)", "📰  Fact or opinion?",
                        "📖  What if?  ·  change the story", "❌⭕  Twist tic-tac-toe", "🧩  2048", "🏳️  Flags of the world", "🧪  Mix & make"},
                new Runnable[]{choice(a, "Connections", 8, ThinkGames::connectionQ), choice(a, "Guess my rule", 8, ThinkGames::ruleQ),
                        () -> a.show(new Twenty(a).make(), false, COLOR, MainActivity.QUIZ),
                        () -> a.show(new Detective(a).make(), false, COLOR, MainActivity.QUIZ),
                        () -> a.show(new Ships(a).make(), false, COLOR, MainActivity.LEARN),
                        () -> a.show(new Sudoku(a).make(), false, COLOR, MainActivity.LEARN),
                        () -> a.show(new Pegs(a).make(), false, COLOR, MainActivity.LEARN),
                        () -> a.show(new WordPlay.Sort(a, "Fact or opinion?", COLOR, new String[]{"✅ Fact", "💭 Opinion", "🔍 Check it"},
                                factItems(), "Fact = can be proved · Opinion = what someone thinks · Check it = a big claim to test").make(),
                                false, COLOR, MainActivity.QUIZ),
                        choice(a, "What if?", 6, ThinkGames::whatIfQ),
                        () -> a.show(new Ttt(a).make(), false, COLOR, MainActivity.LEARN),
                        () -> a.show(new Game2048(a).make(), false, COLOR, MainActivity.LEARN),
                        choice(a, "Flags of the world", 10, ThinkGames::flagQ),
                        () -> a.show(new Mix(a).make(), false, COLOR, MainActivity.LEARN)},
                new int[]{0, 1, 0, 0, 1, 0, 1, 2, 1, 0, 2, 1, 0});
    }

    private static Runnable choice(final MainActivity a, final String title, final int rounds, final WordPlay.Maker m) {
        return () -> a.show(new WordPlay.Choice(a, title, COLOR, rounds, m).make(), false, COLOR, MainActivity.QUIZ);
    }

    private static TextView cell(Context c, String s, float sp, int bg) {
        TextView t = Ui.text(c, s, sp, Ui.INK, true);
        t.setBackground(Ui.round(bg, Ui.dp(c, 10)));
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private static void win(MainActivity a, int stars, String say) {
        a.speaker.good();
        a.speaker.say(say);
        if (stars > 0) a.addStars(stars);
        a.confetti();
    }

    // ================= Connections =================

    /** four things, the link, two wrong links. Easy first, trickier later. */
    private static final String[][] CONNECT = {
            {"🍌 banana · ☀️ sun · 🦆 rubber duck · 🚌 school bus", "They are all yellow", "They can all fly", "You can eat them all"},
            {"🍎 apple · 🍓 strawberry · 🚒 fire engine · 🌹 rose", "They are all red", "They are all fruits", "They all have wheels"},
            {"🚗 car · 🚲 bicycle · 🛵 scooter · 🚌 bus", "They all have wheels", "They all fly", "They are all animals"},
            {"⚽ ball · 🍊 orange · 🌍 Earth · 🍩 doughnut", "They are all round", "You can eat them all", "They are all blue"},
            {"🐟 fish · 🦆 duck · 🐸 frog · 🚢 ship", "They can all be found in water", "They can all fly", "They are all green"},
            {"🐝 bee · 🦇 bat · 🦅 eagle · ✈️ aeroplane", "They can all fly", "They are all birds", "They all have wheels"},
            {"🧊 ice · ❄️ snow · 🍦 ice cream · 🐧 penguin's home", "They are all cold", "They are all sweet", "They are all hot"},
            {"🥛 milk · 🧀 cheese · 🧈 butter · 🍦 ice cream", "They are all made from milk", "They all grow on trees", "They are all fruits"},
            {"🐄 cow · 🐐 goat · 🐃 buffalo · 🐪 camel", "They all give us milk", "They can all fly", "They all live in the sea"},
            {"🦁 lion · 🐯 tiger · 🐆 cheetah · 🐱 cat", "They are all in the cat family", "They are all pets", "They are all birds"},
            {"🌧️ rain · 🌊 sea · 🧊 ice · ☁️ cloud", "They are all made of water", "They are all hot", "They are all animals"},
            {"✂️ scissors · 🔪 knife · 🪚 saw · 🪓 axe", "They can all cut", "They are all toys", "They can all fly"},
            {"🎹 piano · ⌨️ keyboard · 🗺️ map · 🔐 lock", "They all have keys", "They all make music", "They are all made of paper"},
            {"📖 book · 🌳 tree · 🥬 cabbage · 🪴 plant", "They all have leaves", "They are all green", "You can read them all"},
            {"🕷️ spider · 🐙 octopus · 8️⃣ the number 8 · 🎱 the 8-ball", "They all go with eight", "They all live in the sea", "They are all black"},
            {"🍅 tomato · 🥒 cucumber · 🎃 pumpkin · 🌶️ chilli", "They are all fruits with seeds inside", "They are all sweet", "They all grow underground"},
            {"🪁 kite · 🎈 balloon · 🦋 butterfly · 🍂 falling leaf", "They all float or fly in the air", "They are all toys", "They are all insects"},
            {"🕰️ clock · ⌚ watch · ⏳ hourglass · 📅 calendar", "They all help us know the time", "They all ring", "They all need batteries"}};

    private static WordPlay.Q connectionQ(Random r, int n) {
        // easier ones first, then trickier ones
        int half = CONNECT.length / 2;
        String[] c = CONNECT[n < 4 ? r.nextInt(half) : half / 2 + r.nextInt(CONNECT.length - half / 2)];
        WordPlay.Q q = new WordPlay.Q();
        q.prompt = c[0].replace(" · ", "\n");
        q.say = "What do these have in common? " + c[0].replaceAll("[^A-Za-z0-9' ·-]", "").replace("·", ",");
        q.answer = c[1];
        q.options = new String[]{c[1], c[2], c[3]};
        q.why = c[1] + ".";
        return q;
    }

    // ================= Guess my rule =================

    /** yes pile, no pile, the secret rule, two wrong rules */
    private static final String[][] RULES = {
            {"2  4  8  10", "3  5  7  9", "Even numbers", "Numbers bigger than 5", "Numbers with a 0"},
            {"12  15  20  18", "3  7  9  1", "Numbers bigger than 10", "Even numbers", "Numbers in the 3 times table"},
            {"⚽ ball · 🛞 wheel · 🍊 orange · 🪙 coin", "📦 box · 📕 book · 🧱 brick", "Things that can roll", "Things that are red", "Things you can eat"},
            {"🐦 bird · 🦋 butterfly · 🐝 bee", "🐶 dog · 🐟 fish · 🐘 elephant", "Animals that can fly", "Animals that live in water", "Big animals"},
            {"🔥 fire · ☀️ sun · ☕ tea", "🧊 ice · ❄️ snow · 🍦 ice cream", "Hot things", "Things you can eat", "White things"},
            {"🎈 balloon · 🍌 banana · 🐻 bear · 🚌 bus", "🍎 apple · 🐱 cat · 🚗 car", "Words that start with b", "Yellow things", "Things with wheels"},
            {"🔺 triangle · 🟥 square · ⭐ star", "⚪ circle · 🥚 oval · 🍩 ring", "Shapes with corners", "Red shapes", "Shapes you can eat"},
            {"🌳 tree · 🐟 fish · 🌸 flower · 👦 boy", "🪨 rock · 🚗 car · 📕 book", "Living things", "Things that move", "Green things"},
            {"5  10  15  25", "6  12  7  13", "Numbers in the 5 times table", "Odd numbers", "Numbers smaller than 20"},
            {"🍎 apple · 🍞 bread · 🥕 carrot", "🪑 chair · ✏️ pencil · 👟 shoe", "Things you can eat", "Things that are red", "Things that grow"},
            {"cat  dog  sun  hat", "apple  banana  tiger", "Words with 3 letters", "Animal words", "Words with a"},
            {"🌙 moon · ⭐ star · 🦉 owl", "☀️ sun · 🌈 rainbow · 🐓 rooster", "Things we see at night", "Things in the sky", "Birds"}};

    private static WordPlay.Q ruleQ(Random r, int n) {
        String[] g = RULES[r.nextInt(RULES.length)];
        WordPlay.Q q = new WordPlay.Q();
        q.prompt = "✅ YES pile:  " + g[0] + "\n❌ NO pile:  " + g[1] + "\n\nWhat is my secret rule?";
        q.say = "Look at my yes pile and my no pile. What is my secret rule?";
        q.answer = g[2];
        q.options = new String[]{g[2], g[3], g[4]};
        q.why = "The rule was: " + g[2].toLowerCase() + ".";
        return q;
    }

    // ================= Fact or opinion =================

    private static List<String[]> factItems() {
        String[][] facts = {{"The sun rises in the east.", "0"}, {"A week has seven days.", "0"}, {"Water turns to ice when it is very cold.", "0"},
                {"Cows give milk.", "0"}, {"Bengaluru is in Karnataka.", "0"}, {"A triangle has three sides.", "0"}, {"Plants need water to grow.", "0"},
                {"The Taj Mahal is in Agra.", "0"}, {"Mango is the tastiest fruit.", "1"}, {"Cats are better than dogs.", "1"},
                {"Blue is the prettiest colour.", "1"}, {"Maths is the most fun subject.", "1"}, {"Rainy days are boring.", "1"},
                {"Cricket is the best game.", "1"}, {"This cereal is yummy!", "1"}, {"Cartoons are better than books.", "1"},
                {"This cereal makes you run twice as fast!", "2"}, {"Our toothpaste kills all germs.", "2"}, {"9 out of 10 kids love this toy!", "2"},
                {"These shoes make you jump higher.", "2"}, {"Eat this snack and you will never get sick.", "2"}, {"This is the biggest shop in the world!", "2"}};
        List<String[]> out = new ArrayList<>();
        for (String[] f : facts) out.add(new String[]{f[0], f[0], f[1]});
        return out;
    }

    // ================= What if? =================

    private static final String[][] WHAT_IF = {
            {"🐷", "The three little pigs: what if the third pig built his house of straw, not bricks?", "The wolf could blow that house down too",
                    "The wolf would be scared of straw", "The house would grow bigger"},
            {"🐦", "The thirsty crow: what if there were no pebbles near the pot?", "The crow would need a new idea, like finding another pot",
                    "The water would rise by itself", "The crow would turn into a fish"},
            {"🐢", "The hare and the tortoise: what if the hare did not stop to sleep?", "The hare would probably win the race",
                    "The tortoise would grow wings", "The race would never start"},
            {"🦁", "The lion and the mouse: what if the mouse ran away instead of helping?", "The lion would stay stuck in the net",
                    "The net would untie itself", "The lion would become a mouse"},
            {"🐜", "The ant and the grasshopper: what if the grasshopper also saved food in summer?", "He would have food to eat in winter",
                    "Winter would never come", "The ants would give him all their food"},
            {"🦊", "The fox and the grapes: what if the grapes were hanging low?", "The fox could reach them and eat them",
                    "The grapes would turn into apples", "The fox would still say they were sour"},
            {"🐒", "The monkey and the crocodile: what if the monkey believed the crocodile and rode on his back?",
                    "The crocodile would try to take the monkey's heart", "They would fly to the moon", "The river would dry up"},
            {"🧺", "You planned a picnic. What if it starts to rain?", "Have the picnic indoors or on another day", "Sit in the rain and get wet",
                    "Never have a picnic again"},
            {"🚌", "You missed the school bus. What if you could not walk to school either?", "Ask a grown-up for help to get there",
                    "Stay at the bus stop all day", "Go back to bed"},
            {"🌱", "A seed is planted. What if it never gets any water?", "It will not grow", "It will grow faster", "It will turn into a tree tomorrow"}};

    private static WordPlay.Q whatIfQ(Random r, int n) {
        String[] w = WHAT_IF[r.nextInt(WHAT_IF.length)];
        WordPlay.Q q = new WordPlay.Q();
        q.visual = w[0];
        q.prompt = w[1] + "\nWhat would most likely happen?";
        q.say = w[1] + " What would most likely happen?";
        q.answer = w[2];
        q.options = new String[]{w[2], w[3], w[4]};
        q.why = w[2] + ". Changing one thing changes the whole story!";
        return q;
    }

    // ================= Flags =================

    private static final String[][] FLAGS = {{"🇮🇳", "India"}, {"🇯🇵", "Japan"}, {"🇺🇸", "USA"}, {"🇬🇧", "United Kingdom"}, {"🇫🇷", "France"},
            {"🇩🇪", "Germany"}, {"🇮🇹", "Italy"}, {"🇧🇷", "Brazil"}, {"🇨🇦", "Canada"}, {"🇨🇳", "China"}, {"🇦🇺", "Australia"}, {"🇱🇰", "Sri Lanka"},
            {"🇳🇵", "Nepal"}, {"🇧🇩", "Bangladesh"}, {"🇿🇦", "South Africa"}, {"🇷🇺", "Russia"}, {"🇪🇸", "Spain"}, {"🇰🇪", "Kenya"},
            {"🇲🇽", "Mexico"}, {"🇪🇬", "Egypt"}, {"🇧🇹", "Bhutan"}, {"🇸🇬", "Singapore"}};

    private static WordPlay.Q flagQ(Random r, int n) {
        List<Integer> pick = new ArrayList<>();
        while (pick.size() < 3) {
            int k = r.nextInt(FLAGS.length);
            if (!pick.contains(k)) pick.add(k);
        }
        String[] f = FLAGS[pick.get(0)];
        WordPlay.Q q = new WordPlay.Q();
        q.visual = f[0];
        q.prompt = "Which country's flag is this?";
        q.say = q.prompt;
        q.answer = f[1];
        q.options = new String[]{f[1], FLAGS[pick.get(1)][1], FLAGS[pick.get(2)][1]};
        q.why = "That is the flag of " + f[1] + ".";
        return q;
    }

    // ================= Twenty questions =================

    private static final String[] TQ = {"Is it an animal?", "Is it a plant or part of a plant?", "Can it fly?", "Does it live in water?",
            "Could it fit in a shoebox?", "Can you eat it?", "Does it have wheels?", "Would it survive underwater?", "Is it bigger than you?",
            "Is it made of metal?", "Can people ride in it or on it?", "Can it bounce?", "Is it soft?", "Do you use it when you eat?",
            "Is it yellow?"};
    /** picture, name, then a yes (1) / no (0) answer for each question above */
    private static final String[][] TOBJ = {
            {"🐶", "dog", "100000000000100"}, {"🐟", "fish", "100111010000000"}, {"🐦", "bird", "101010000000000"},
            {"🐘", "elephant", "100000001010000"}, {"🍎", "apple", "010011010000000"}, {"🍌", "banana", "010011010000001"},
            {"🚗", "car", "000000101110000"}, {"🚲", "bicycle", "000000110110000"}, {"✈️", "aeroplane", "001000101110000"},
            {"⚽", "ball", "000010010001000"}, {"📕", "book", "000010000000000"}, {"🥄", "spoon", "000010010100010"},
            {"🌳", "tree", "010000001000000"}, {"🌸", "flower", "010010000000000"}, {"🧸", "teddy", "000010000000100"},
            {"🔑", "key", "000010010100000"}};

    private static final class Twenty {
        private final MainActivity a;
        private int secret, asked;
        private final boolean[] out = new boolean[TOBJ.length];
        private final boolean[] used = new boolean[TQ.length];
        private final TextView[] pics = new TextView[TOBJ.length];
        private TextView info;
        private LinearLayout qs;
        private boolean over;

        Twenty(MainActivity a) {
            this.a = a;
            secret = a.rnd.nextInt(TOBJ.length);
        }

        View make() {
            LinearLayout page = WordPlay.page(a, "❓ Twenty questions", COLOR);
            info = Ui.text(a, "I'm thinking of one of these. Ask yes/no questions, then tap your guess!", 16, Color.WHITE, true);
            info.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 6));
            page.addView(info);
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            int p = Ui.dp(a, 10);
            box.setPadding(p, 0, p, p);
            for (int r = 0; r < 4; r++) {
                LinearLayout row = new LinearLayout(a);
                for (int c = 0; c < 4; c++) {
                    final int i = r * 4 + c;
                    TextView t = cell(a, TOBJ[i][0] + "\n" + TOBJ[i][1], 15, Color.WHITE);
                    t.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 6));
                    t.setOnClickListener(v -> guess(i));
                    pics[i] = t;
                    row.addView(t, Ui.lp(a, 0, Ui.WRAP, 1, 3));
                }
                box.addView(row);
            }
            TextView h = Ui.text(a, "Ask a question:", 17, Color.WHITE, true);
            h.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 4));
            box.addView(h);
            qs = new LinearLayout(a);
            qs.setOrientation(LinearLayout.VERTICAL);
            for (int i = 0; i < TQ.length; i++) {
                final int k = i;
                TextView b = cell(a, TQ[i], 16, Color.WHITE);
                b.setPadding(Ui.dp(a, 10), Ui.dp(a, 10), Ui.dp(a, 10), Ui.dp(a, 10));
                b.setOnClickListener(v -> ask(k, (TextView) v));
                LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
                lp.topMargin = Ui.dp(a, 5);
                qs.addView(b, lp);
            }
            box.addView(qs);
            ScrollView sv = new ScrollView(a);
            sv.addView(box);
            page.addView(sv, Ui.lp(Ui.MATCH, 0, 1));
            page.post(() -> a.speaker.say("I'm thinking of one of these things. Ask me questions to find it!"));
            return page;
        }

        private void ask(int k, TextView b) {
            if (over || used[k]) return;
            used[k] = true;
            asked++;
            boolean yes = TOBJ[secret][2].charAt(k) == '1';
            b.setText((yes ? "✅ YES  ·  " : "❌ NO  ·  ") + TQ[k]);
            b.setBackground(Ui.round(yes ? 0xFFC8E6C9 : 0xFFFFCDD2, Ui.dp(a, 10)));
            a.speaker.say(yes ? "Yes!" : "No!");
            int left = 0;
            for (int i = 0; i < TOBJ.length; i++) {
                if (!out[i] && (TOBJ[i][2].charAt(k) == '1') != yes) {
                    out[i] = true;
                    pics[i].setAlpha(0.25f);
                }
                if (!out[i]) left++;
            }
            info.setText(asked + " questions asked · " + left + " things left");
        }

        private void guess(int i) {
            if (over) return;
            Ui.bounce(pics[i]);
            if (i == secret) {
                over = true;
                int stars = asked <= 4 ? 3 : asked <= 7 ? 2 : 1;
                pics[i].setBackground(Ui.round(0xFFFFD54F, Ui.dp(a, 10)));
                info.setText("🎉 Yes! It was the " + TOBJ[i][1] + ". You asked " + asked + " questions.");
                win(a, stars, "Yes! It was the " + TOBJ[i][1] + "! You asked " + asked + " questions.");
                a.later(3500, () -> a.show(new Twenty(a).make(), false, COLOR, MainActivity.QUIZ));
            } else {
                out[i] = true;
                pics[i].setAlpha(0.25f);
                asked++;
                a.speaker.bad();
                a.speaker.say("Not the " + TOBJ[i][1] + ". Ask another question!");
            }
        }
    }

    // ================= Detective =================

    private static final String[][] SUSPECTS = {{"🐶", "Dog"}, {"🐱", "Cat"}, {"🐰", "Rabbit"}, {"🐻", "Bear"}, {"🐼", "Panda"}, {"🦊", "Fox"},
            {"🐵", "Monkey"}, {"🐷", "Pig"}, {"🐯", "Tiger"}, {"🐸", "Frog"}};
    private static final String[][] CLUES = {{"🎩", "a hat"}, {"👓", "glasses"}, {"🧣", "a scarf"}, {"🎒", "a bag"}, {"🌂", "an umbrella"}};

    private static final class Detective {
        private static final int CASES = 4;
        private final MainActivity a;
        private int n, won, thief, shown;
        private int[] who, has;
        private final List<String> clues = new ArrayList<>();
        private boolean[] crossed;
        private boolean first, over;
        private TextView prog, clueText;
        private LinearLayout grid;
        private final List<TextView> cards = new ArrayList<>();

        Detective(MainActivity a) {
            this.a = a;
        }

        View make() {
            LinearLayout page = WordPlay.page(a, "🔍 Detective", COLOR);
            prog = Ui.text(a, "", 16, Color.WHITE, true);
            page.addView(prog);
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            int p = Ui.dp(a, 12);
            box.setPadding(p, 0, p, p);
            box.addView(Ui.text(a, "🎂 Someone ate the cake! Read the clues. Tap a suspect to cross them out.", 16, Color.WHITE, false));
            clueText = Ui.text(a, "", 19, Ui.INK, true);
            clueText.setBackground(Ui.round(0xFFFFF8E1, Ui.dp(a, 16)));
            clueText.setPadding(p, p, p, p);
            clueText.setGravity(Gravity.START);
            LinearLayout.LayoutParams clp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
            clp.topMargin = Ui.dp(a, 8);
            box.addView(clueText, clp);
            TextView more = Ui.button(a, "🔎 Next clue", 0xFFFFD54F, Ui.INK, this::nextClue);
            LinearLayout.LayoutParams mlp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
            mlp.topMargin = Ui.dp(a, 8);
            box.addView(more, mlp);
            grid = new LinearLayout(a);
            grid.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams glp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
            glp.topMargin = Ui.dp(a, 10);
            box.addView(grid, glp);
            ScrollView sv = new ScrollView(a);
            sv.addView(box);
            page.addView(sv, Ui.lp(Ui.MATCH, 0, 1));
            page.post(this::next);
            return page;
        }

        private void next() {
            if (n >= CASES) {
                QuizScreen.result(a, "Detective", won, CASES, COLOR, () -> a.show(new Detective(a).make(), false, COLOR, MainActivity.QUIZ));
                return;
            }
            int count = a.grade() <= 1 ? 4 : 6;
            // suspects with different sets of things, so the clues can always point to one
            while (true) {
                List<Integer> pool = new ArrayList<>();
                for (int i = 0; i < SUSPECTS.length; i++) pool.add(i);
                Collections.shuffle(pool, a.rnd);
                who = new int[count];
                has = new int[count];
                Set<Integer> sets = new HashSet<>();
                for (int i = 0; i < count; i++) {
                    who[i] = pool.get(i);
                    has[i] = a.rnd.nextInt(1 << CLUES.length);
                    sets.add(has[i]);
                }
                if (sets.size() == count) break;
            }
            thief = a.rnd.nextInt(count);
            // clues that rule people out until only the thief is left
            clues.clear();
            boolean[] alive = new boolean[count];
            Arrays.fill(alive, true);
            int left = count;
            List<Integer> attrs = new ArrayList<>();
            for (int k = 0; k < CLUES.length; k++) attrs.add(k);
            Collections.shuffle(attrs, a.rnd);
            for (int k : attrs) {
                if (left <= 1) break;
                boolean t = (has[thief] >> k & 1) == 1;
                int removes = 0;
                for (int i = 0; i < count; i++) if (alive[i] && ((has[i] >> k & 1) == 1) != t) removes++;
                if (removes == 0) continue;
                clues.add(CLUES[k][0] + "  The thief " + (t ? "has " : "does NOT have ") + CLUES[k][1] + ".");
                for (int i = 0; i < count; i++)
                    if (alive[i] && ((has[i] >> k & 1) == 1) != t) {
                        alive[i] = false;
                        left--;
                    }
            }
            crossed = new boolean[count];
            shown = 0;
            first = true;
            over = false;
            prog.setText("Case " + (n + 1) + " of " + CASES);
            grid.removeAllViews();
            cards.clear();
            LinearLayout row = null;
            for (int i = 0; i < count; i++) {
                if (i % 2 == 0) {
                    row = new LinearLayout(a);
                    grid.addView(row);
                }
                final int k = i;
                StringBuilder things = new StringBuilder();
                for (int c = 0; c < CLUES.length; c++) if ((has[i] >> c & 1) == 1) things.append(CLUES[c][0]);
                TextView t = cell(a, SUSPECTS[who[i]][0] + "\n" + SUSPECTS[who[i]][1] + "\n" + (things.length() == 0 ? "—" : things), 18, Color.WHITE);
                t.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 8));
                t.setOnClickListener(v -> toggle(k));
                cards.add(t);
                row.addView(t, Ui.lp(a, 0, Ui.WRAP, 1, 4));
            }
            if (count % 2 == 1) row.addView(new View(a), Ui.lp(a, 0, Ui.WRAP, 1, 4));
            nextClue();
        }

        private void nextClue() {
            if (over || shown >= clues.size()) {
                if (!over) a.speaker.say("No more clues. Who is left?");
                return;
            }
            shown++;
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < shown; i++) s.append(i > 0 ? "\n" : "").append(clues.get(i));
            clueText.setText(s.toString());
            a.speaker.say(clues.get(shown - 1).replaceAll("^\\S+\\s+", ""));
        }

        private void toggle(int i) {
            if (over) return;
            crossed[i] = !crossed[i];
            cards.get(i).setAlpha(crossed[i] ? 0.3f : 1f);
            int left = 0, last = -1;
            for (int k = 0; k < crossed.length; k++)
                if (!crossed[k]) {
                    left++;
                    last = k;
                }
            if (left == 1) accuse(last);
        }

        private void accuse(final int i) {
            final String name = SUSPECTS[who[i]][1];
            new AlertDialog.Builder(a).setTitle("🔍 Was it the " + name + "?")
                    .setMessage("Only the " + name + " is left. Is the " + name + " the thief?")
                    .setPositiveButton("Yes, it was the " + name + "!", (d, w) -> {
                        over = true;
                        if (i == thief) {
                            if (first) won++;
                            cards.get(i).setBackground(Ui.round(0xFFFFD54F, Ui.dp(a, 10)));
                            win(a, first ? 2 : 1, "Case solved! The " + name + " ate the cake!");
                            n++;
                            a.later(2600, this::next);
                        } else {
                            first = false;
                            over = false;
                            a.speaker.bad();
                            a.speaker.say("Not the " + name + ". Read the clues again carefully.");
                            for (int k = 0; k < crossed.length; k++) {
                                crossed[k] = false;
                                cards.get(k).setAlpha(1f);
                            }
                        }
                    })
                    .setNegativeButton("Let me check", null).show();
        }
    }

    // ================= Hidden ships =================

    private static final class Ships {
        private static final int N = 6, SHOTS = 22;
        private final MainActivity a;
        private final int[][] ship = new int[N][N]; // 0 sea, else ship number
        private final boolean[][] shot = new boolean[N][N];
        private final TextView[][] cells = new TextView[N][N];
        private final int[] size = {3, 2, 2};
        private final int[] hits = new int[4];
        private int shots, sunk;
        private boolean over;
        private TextView info;

        Ships(MainActivity a) {
            this.a = a;
            for (int s = 1; s <= size.length; s++) {
                while (true) {
                    boolean across = a.rnd.nextBoolean();
                    int len = size[s - 1], r = a.rnd.nextInt(across ? N : N - len + 1), c = a.rnd.nextInt(across ? N - len + 1 : N);
                    boolean ok = true;
                    for (int k = 0; k < len; k++) if (ship[r + (across ? 0 : k)][c + (across ? k : 0)] != 0) ok = false;
                    if (!ok) continue;
                    for (int k = 0; k < len; k++) ship[r + (across ? 0 : k)][c + (across ? k : 0)] = s;
                    break;
                }
            }
        }

        View make() {
            LinearLayout page = WordPlay.page(a, "🚢 Hidden ships", COLOR);
            info = Ui.text(a, "", 17, Color.WHITE, true);
            info.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 6));
            page.addView(info);
            page.addView(Ui.text(a, "3 ships are hiding: 🚢🚢🚢 and 🚢🚢 and 🚢🚢. Tap the sea to find them. A hit? Try the squares next to it!", 15, Color.WHITE, false));
            LinearLayout grid = new LinearLayout(a);
            grid.setOrientation(LinearLayout.VERTICAL);
            grid.setPadding(Ui.dp(a, 10), Ui.dp(a, 10), Ui.dp(a, 10), Ui.dp(a, 10));
            for (int r = 0; r < N; r++) {
                LinearLayout row = new LinearLayout(a);
                for (int c = 0; c < N; c++) {
                    final int rr = r, cc = c;
                    TextView t = cell(a, "", 24, 0xFF81D4FA);
                    t.setOnClickListener(v -> fire(rr, cc));
                    cells[r][c] = t;
                    row.addView(t, Ui.lp(a, 0, Ui.MATCH, 1, 2));
                }
                grid.addView(row, Ui.lp(Ui.MATCH, 0, 1));
            }
            page.addView(grid, Ui.lp(Ui.MATCH, 0, 1));
            page.post(() -> {
                status();
                a.speaker.say("Find the three hidden ships!");
            });
            return page;
        }

        private void status() {
            info.setText("Shots left: " + (SHOTS - shots) + "   ·   Ships sunk: " + sunk + " of 3");
        }

        private void fire(int r, int c) {
            if (over || shot[r][c]) return;
            shot[r][c] = true;
            shots++;
            int s = ship[r][c];
            if (s == 0) {
                cells[r][c].setText("🌊");
                cells[r][c].setBackground(Ui.round(0xFF0288D1, Ui.dp(a, 10)));
                a.speaker.say("Splash!");
            } else {
                hits[s]++;
                cells[r][c].setText("💥");
                cells[r][c].setBackground(Ui.round(0xFFFF8A65, Ui.dp(a, 10)));
                if (hits[s] == size[s - 1]) {
                    sunk++;
                    for (int i = 0; i < N; i++)
                        for (int j = 0; j < N; j++)
                            if (ship[i][j] == s) {
                                cells[i][j].setText("🚢");
                                cells[i][j].setBackground(Ui.round(0xFFFFD54F, Ui.dp(a, 10)));
                            }
                    a.speaker.say("You sank a ship!");
                } else a.speaker.say("Hit!");
            }
            status();
            if (sunk == 3) {
                over = true;
                int stars = shots <= 14 ? 3 : shots <= 18 ? 2 : 1;
                info.setText("🎉 All ships found in " + shots + " shots!");
                win(a, stars, "You found all the ships in " + shots + " shots!");
                a.later(3500, () -> a.show(new Ships(a).make(), false, COLOR, MainActivity.LEARN));
            } else if (shots >= SHOTS) {
                over = true;
                for (int i = 0; i < N; i++)
                    for (int j = 0; j < N; j++)
                        if (ship[i][j] != 0 && !shot[i][j]) cells[i][j].setText("🚢");
                info.setText("Out of shots! Here's where they were hiding.");
                a.speaker.say("Out of shots. Look where the ships were hiding, and try again!");
                a.later(4500, () -> a.show(new Ships(a).make(), false, COLOR, MainActivity.LEARN));
            }
        }
    }

    // ================= Mini Sudoku 4×4 =================

    private static final class Sudoku {
        private final MainActivity a;
        private final String[] sym;
        private final int[][] sol = new int[4][4], val = new int[4][4];
        private final boolean[][] fixed = new boolean[4][4];
        private final TextView[][] cells = new TextView[4][4];
        private final List<TextView> chips = new ArrayList<>();
        private int pick = 1;
        private boolean over;
        private TextView info;

        Sudoku(MainActivity a) {
            this.a = a;
            sym = a.grade() <= 1 ? new String[]{"", "🍎", "🍌", "🍇", "🍊"} : new String[]{"", "1", "2", "3", "4"};
            int[][] base = {{1, 2, 3, 4}, {3, 4, 1, 2}, {2, 1, 4, 3}, {4, 3, 2, 1}};
            int[] rows = order(), cols = order();
            List<Integer> lab = new ArrayList<>(Arrays.asList(1, 2, 3, 4));
            Collections.shuffle(lab, a.rnd);
            for (int r = 0; r < 4; r++) for (int c = 0; c < 4; c++) sol[r][c] = lab.get(base[rows[r]][cols[c]] - 1);
            int blanks = a.grade() <= 1 ? 5 : a.grade() <= 3 ? 7 : 9;
            List<Integer> all = new ArrayList<>();
            for (int i = 0; i < 16; i++) all.add(i);
            Collections.shuffle(all, a.rnd);
            for (int i = 0; i < 16; i++) {
                int r = all.get(i) / 4, c = all.get(i) % 4;
                fixed[r][c] = i >= blanks;
                val[r][c] = fixed[r][c] ? sol[r][c] : 0;
            }
        }

        /** Rows (or columns) in a shuffled order that keeps the 2×2 boxes intact. */
        private int[] order() {
            int[] band = a.rnd.nextBoolean() ? new int[]{0, 2} : new int[]{2, 0};
            int[] out = new int[4];
            for (int b = 0; b < 2; b++) {
                boolean swap = a.rnd.nextBoolean();
                out[b * 2] = band[b] + (swap ? 1 : 0);
                out[b * 2 + 1] = band[b] + (swap ? 0 : 1);
            }
            return out;
        }

        View make() {
            LinearLayout page = WordPlay.page(a, "🔢 Mini Sudoku", COLOR);
            info = Ui.text(a, "Each row, column and box needs one of each. Pick one below, then tap an empty square.", 16, Color.WHITE, true);
            info.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 6));
            page.addView(info);
            LinearLayout grid = new LinearLayout(a);
            grid.setOrientation(LinearLayout.VERTICAL);
            grid.setPadding(Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 14), Ui.dp(a, 10));
            for (int r = 0; r < 4; r++) {
                LinearLayout row = new LinearLayout(a);
                for (int c = 0; c < 4; c++) {
                    final int rr = r, cc = c;
                    TextView t = cell(a, "", 32, 0xFFFFFFFF);
                    t.setOnClickListener(v -> put(rr, cc));
                    cells[r][c] = t;
                    LinearLayout.LayoutParams lp = Ui.lp(0, Ui.MATCH, 1);
                    // a wider gap between the 2×2 boxes
                    lp.setMargins(Ui.dp(a, c == 2 ? 8 : 2), Ui.dp(a, r == 2 ? 8 : 2), Ui.dp(a, 2), Ui.dp(a, 2));
                    row.addView(t, lp);
                }
                grid.addView(row, Ui.lp(Ui.MATCH, 0, 1));
            }
            page.addView(grid, Ui.lp(Ui.MATCH, 0, 1));
            LinearLayout pal = new LinearLayout(a);
            pal.setPadding(Ui.dp(a, 10), 0, Ui.dp(a, 10), Ui.dp(a, 6));
            for (int v = 0; v <= 4; v++) {
                final int k = v;
                TextView t = cell(a, v == 0 ? "⌫" : sym[v], 28, Color.WHITE);
                t.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 8));
                Ui.click(t, () -> {
                    pick = k;
                    paintChips();
                });
                chips.add(t);
                pal.addView(t, Ui.lp(a, 0, Ui.WRAP, 1, 4));
            }
            page.addView(pal);
            TextView fresh = PhonicsCourse.tool(a, "🔄 New puzzle", () -> a.show(new Sudoku(a).make(), false, COLOR, MainActivity.LEARN));
            LinearLayout.LayoutParams flp = Ui.lp(Ui.MATCH, Ui.dp(a, 48), 0);
            flp.setMargins(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 14));
            page.addView(fresh, flp);
            page.post(() -> {
                paint();
                paintChips();
                a.speaker.say("Fill the grid. Every row, column and box needs one of each.");
            });
            return page;
        }

        private void paintChips() {
            for (int i = 0; i < chips.size(); i++) chips.get(i).setBackground(Ui.round(i == pick ? 0xFFFFD54F : Color.WHITE, Ui.dp(a, 12)));
        }

        private boolean clash(int r, int c) {
            int v = val[r][c];
            if (v == 0) return false;
            for (int k = 0; k < 4; k++) {
                if (k != c && val[r][k] == v) return true;
                if (k != r && val[k][c] == v) return true;
            }
            int br = r / 2 * 2, bc = c / 2 * 2;
            for (int i = br; i < br + 2; i++) for (int j = bc; j < bc + 2; j++) if ((i != r || j != c) && val[i][j] == v) return true;
            return false;
        }

        private void paint() {
            for (int r = 0; r < 4; r++)
                for (int c = 0; c < 4; c++) {
                    TextView t = cells[r][c];
                    t.setText(sym[val[r][c]]);
                    int bg = fixed[r][c] ? 0xFFD1C4E9 : clash(r, c) ? 0xFFFFCDD2 : Color.WHITE;
                    t.setBackground(Ui.round(bg, Ui.dp(a, 10)));
                }
        }

        private void put(int r, int c) {
            if (over || fixed[r][c]) return;
            val[r][c] = pick;
            Ui.bounce(cells[r][c]);
            paint();
            for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) if (val[i][j] == 0 || clash(i, j)) return;
            over = true;
            info.setText("🎉 Solved!");
            win(a, 2, "You solved the puzzle!");
        }
    }

    // ================= Peg solitaire (Brainvita) =================

    private static final class Pegs {
        private final MainActivity a;
        private final int[][] b = new int[7][7]; // -1 no hole, 0 empty, 1 peg
        private final List<int[]> undo = new ArrayList<>();
        private int selR = -1, selC = -1;
        private Board view;
        private TextView info;

        Pegs(MainActivity a) {
            this.a = a;
            for (int r = 0; r < 7; r++) for (int c = 0; c < 7; c++) b[r][c] = (r >= 2 && r <= 4) || (c >= 2 && c <= 4) ? 1 : -1;
            b[3][3] = 0;
        }

        View make() {
            LinearLayout page = WordPlay.page(a, "⚪ Peg solitaire", COLOR);
            info = Ui.text(a, "", 16, Color.WHITE, true);
            info.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 6));
            page.addView(info);
            page.addView(Ui.text(a, "Jump a marble over its neighbour into an empty hole. The marble you jump over is taken away. Leave as few as you can!", 15, Color.WHITE, false));
            view = new Board(a);
            LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, 0, 1);
            lp.setMargins(Ui.dp(a, 10), Ui.dp(a, 8), Ui.dp(a, 10), Ui.dp(a, 8));
            page.addView(view, lp);
            LinearLayout row = new LinearLayout(a);
            row.setPadding(Ui.dp(a, 8), 0, Ui.dp(a, 8), Ui.dp(a, 14));
            row.addView(PhonicsCourse.tool(a, "↩️ Undo", this::back), Ui.lp(a, 0, Ui.dp(a, 50), 1, 3));
            row.addView(PhonicsCourse.tool(a, "🔄 Start again", () -> a.show(new Pegs(a).make(), false, COLOR, MainActivity.LEARN)),
                    Ui.lp(a, 0, Ui.dp(a, 50), 1, 3));
            page.addView(row);
            page.post(this::status);
            return page;
        }

        private int pegs() {
            int n = 0;
            for (int[] r : b) for (int v : r) if (v == 1) n++;
            return n;
        }

        private boolean anyMove() {
            int[][] d = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};
            for (int r = 0; r < 7; r++)
                for (int c = 0; c < 7; c++) {
                    if (b[r][c] != 1) continue;
                    for (int[] k : d) {
                        int mr = r + k[0], mc = c + k[1], tr = r + 2 * k[0], tc = c + 2 * k[1];
                        if (tr >= 0 && tr < 7 && tc >= 0 && tc < 7 && b[mr][mc] == 1 && b[tr][tc] == 0) return true;
                    }
                }
            return false;
        }

        private void status() {
            int n = pegs();
            if (anyMove()) {
                info.setText("Marbles left: " + n);
                return;
            }
            String msg = n == 1 ? "🏆 Genius! Only one marble left!" : n <= 3 ? "🌟 Brilliant! " + n + " marbles left." : n <= 6 ? "👍 Good! " + n + " marbles left."
                    : "No more jumps. " + n + " marbles left. Try again!";
            info.setText(msg);
            win(a, n == 1 ? 5 : n <= 3 ? 3 : n <= 6 ? 1 : 0, msg.replaceAll("[^A-Za-z0-9!.' ]", ""));
        }

        void tap(int r, int c) {
            if (r < 0 || r > 6 || c < 0 || c > 6 || b[r][c] < 0) return;
            if (b[r][c] == 1) {
                selR = r;
                selC = c;
            } else if (selR >= 0) {
                int dr = r - selR, dc = c - selC;
                if ((Math.abs(dr) == 2 && dc == 0) || (Math.abs(dc) == 2 && dr == 0)) {
                    int mr = selR + dr / 2, mc = selC + dc / 2;
                    if (b[mr][mc] == 1) {
                        b[selR][selC] = 0;
                        b[mr][mc] = 0;
                        b[r][c] = 1;
                        undo.add(new int[]{selR, selC, mr, mc, r, c});
                        selR = -1;
                        status();
                    }
                } else a.speaker.say("Jump over one marble, into an empty hole.");
            }
            view.invalidate();
        }

        private void back() {
            if (undo.isEmpty()) return;
            int[] u = undo.remove(undo.size() - 1);
            b[u[0]][u[1]] = 1;
            b[u[2]][u[3]] = 1;
            b[u[4]][u[5]] = 0;
            selR = -1;
            view.invalidate();
            status();
        }

        private final class Board extends View {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

            Board(Context c) {
                super(c);
                setContentDescription("Peg solitaire board");
            }

            private float cell() {
                return Math.min(getWidth(), getHeight()) / 7f;
            }

            private float ox() {
                return (getWidth() - cell() * 7) / 2;
            }

            private float oy() {
                return (getHeight() - cell() * 7) / 2;
            }

            @Override
            protected void onDraw(Canvas cv) {
                float s = cell(), x0 = ox(), y0 = oy();
                p.setColor(0xFF8D6E63);
                cv.drawRoundRect(new RectF(x0, y0 + 2 * s, x0 + 7 * s, y0 + 5 * s), s * 0.4f, s * 0.4f, p);
                cv.drawRoundRect(new RectF(x0 + 2 * s, y0, x0 + 5 * s, y0 + 7 * s), s * 0.4f, s * 0.4f, p);
                for (int r = 0; r < 7; r++)
                    for (int c = 0; c < 7; c++) {
                        if (b[r][c] < 0) continue;
                        float cx = x0 + (c + 0.5f) * s, cy = y0 + (r + 0.5f) * s;
                        p.setColor(0xFF5D4037);
                        cv.drawCircle(cx, cy, s * 0.3f, p);
                        if (b[r][c] == 1) {
                            boolean sel = r == selR && c == selC;
                            p.setColor(sel ? 0xFFFFD54F : 0xFF42A5F5);
                            cv.drawCircle(cx, cy, s * 0.36f, p);
                            p.setColor(0x88FFFFFF);
                            cv.drawCircle(cx - s * 0.1f, cy - s * 0.1f, s * 0.12f, p);
                        }
                    }
            }

            @Override
            public boolean onTouchEvent(MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                    float s = cell();
                    tap((int) Math.floor((e.getY() - oy()) / s), (int) Math.floor((e.getX() - ox()) / s));
                    performClick();
                }
                return true;
            }

            @Override
            public boolean performClick() {
                return super.performClick();
            }
        }
    }

    // ================= Twist tic-tac-toe: a rule changes in the middle =================

    private static final class Ttt {
        private static final int[][] LINES = {{0, 1, 2}, {3, 4, 5}, {6, 7, 8}, {0, 3, 6}, {1, 4, 7}, {2, 5, 8}, {0, 4, 8}, {2, 4, 6}};
        private final MainActivity a;
        private final int[] g = new int[9]; // 0 empty, 1 you (X), 2 computer (O)
        private final TextView[] cells = new TextView[9];
        private final int twistAt;
        private int moves;
        private boolean twisted, over;
        private TextView info, rule;

        Ttt(MainActivity a) {
            this.a = a;
            twistAt = 2 + a.rnd.nextInt(3);
        }

        View make() {
            LinearLayout page = WordPlay.page(a, "❌⭕ Twist tic-tac-toe", COLOR);
            rule = Ui.text(a, "Rule: get three in a row to WIN!", 20, Ui.INK, true);
            rule.setBackground(Ui.round(0xFFFFF8E1, Ui.dp(a, 16)));
            rule.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));
            LinearLayout.LayoutParams rlp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
            rlp.setMargins(Ui.dp(a, 14), 0, Ui.dp(a, 14), 0);
            page.addView(rule, rlp);
            info = Ui.text(a, "You are ❌. Watch out: the rule may change!", 16, Color.WHITE, true);
            info.setPadding(0, Ui.dp(a, 8), 0, 0);
            page.addView(info);
            LinearLayout grid = new LinearLayout(a);
            grid.setOrientation(LinearLayout.VERTICAL);
            grid.setPadding(Ui.dp(a, 20), Ui.dp(a, 12), Ui.dp(a, 20), Ui.dp(a, 20));
            for (int r = 0; r < 3; r++) {
                LinearLayout row = new LinearLayout(a);
                for (int c = 0; c < 3; c++) {
                    final int i = r * 3 + c;
                    TextView t = cell(a, "", 52, Color.WHITE);
                    t.setOnClickListener(v -> play(i));
                    cells[i] = t;
                    row.addView(t, Ui.lp(a, 0, Ui.MATCH, 1, 4));
                }
                grid.addView(row, Ui.lp(Ui.MATCH, 0, 1));
            }
            page.addView(grid, Ui.lp(Ui.MATCH, 0, 1));
            page.post(() -> a.speaker.say("Tic tac toe! Get three in a row. But watch out, the rule may change!"));
            return page;
        }

        private int line(int who) {
            for (int[] l : LINES) if (g[l[0]] == who && g[l[1]] == who && g[l[2]] == who) return 1;
            return 0;
        }

        private void set(int i, int who) {
            g[i] = who;
            cells[i].setText(who == 1 ? "❌" : "⭕");
            moves++;
        }

        private void play(int i) {
            if (over || g[i] != 0) return;
            set(i, 1);
            if (check(1)) return;
            boolean justNow = false;
            if (!twisted && moves >= twistAt) {
                twisted = true;
                justNow = true;
                rule.setText("🔀 NEW RULE: three in a row now LOSES!");
                rule.setBackground(Ui.round(0xFFFFCDD2, Ui.dp(a, 16)));
                Ui.shake(rule);
                a.speaker.say("Twist! New rule: three in a row now loses! How will you change your plan?");
            }
            // give the child time to read the new rule before the computer moves
            a.later(justNow ? 2600 : 600, this::computer);
        }

        private boolean check(int who) {
            if (line(who) == 1) {
                over = true;
                boolean youWin = twisted ? who == 2 : who == 1;
                end(youWin ? "🎉 You win! " + (twisted ? "The computer made three in a row." : "Three in a row!")
                        : twisted ? "Oh no, you made three in a row. Under the new rule that loses!" : "The computer got three in a row.", youWin);
                return true;
            }
            for (int v : g) if (v == 0) return false;
            over = true;
            end("It's a draw!", false);
            return true;
        }

        private void end(String msg, boolean youWin) {
            info.setText(msg);
            if (youWin) win(a, 2, msg.replaceAll("[^A-Za-z0-9!.,' ]", ""));
            else a.speaker.say(msg.replaceAll("[^A-Za-z0-9!.,' ]", ""));
            a.later(3800, () -> new AlertDialog.Builder(a).setTitle("🤔 Think about it")
                    .setMessage("When the rule changed, did your plan change? Under the new rule, it's smart to spread out and make your opponent fill the last squares.")
                    .setPositiveButton("Play again", (d, w) -> a.show(new Ttt(a).make(), false, COLOR, MainActivity.LEARN))
                    .setNegativeButton("Done", null).show());
        }

        private void computer() {
            if (over) return;
            int pick = -1;
            List<Integer> free = new ArrayList<>();
            for (int i = 0; i < 9; i++) if (g[i] == 0) free.add(i);
            if (!twisted) {
                pick = finishing(2);
                if (pick < 0) pick = finishing(1);
                if (pick < 0 && g[4] == 0) pick = 4;
            } else {
                // new rule: never complete my own line if there is another choice
                List<Integer> safe = new ArrayList<>();
                for (int i : free) {
                    g[i] = 2;
                    if (line(2) == 0) safe.add(i);
                    g[i] = 0;
                }
                if (!safe.isEmpty()) free = safe;
            }
            if (pick < 0) pick = free.get(a.rnd.nextInt(free.size()));
            set(pick, 2);
            check(2);
        }

        /** A square that would give "who" three in a row, or -1. */
        private int finishing(int who) {
            for (int i = 0; i < 9; i++) {
                if (g[i] != 0) continue;
                g[i] = who;
                int l = line(who);
                g[i] = 0;
                if (l == 1) return i;
            }
            return -1;
        }
    }

    // ================= 2048 =================

    private static final class Game2048 {
        private final MainActivity a;
        private final int[][] t = new int[4][4];
        private int score, goal;
        private boolean reached;
        private Grid view;
        private TextView info;

        Game2048(MainActivity a) {
            this.a = a;
            goal = a.grade() <= 3 ? 256 : 2048;
            add();
            add();
        }

        View make() {
            LinearLayout page = WordPlay.page(a, "🧩 2048", COLOR);
            info = Ui.text(a, "", 17, Color.WHITE, true);
            page.addView(info);
            page.addView(Ui.text(a, "Swipe to slide the tiles. Two the same join and add up!", 15, Color.WHITE, false));
            view = new Grid(a);
            LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, 0, 1);
            lp.setMargins(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));
            page.addView(view, lp);
            TextView fresh = PhonicsCourse.tool(a, "🔄 New game", () -> a.show(new Game2048(a).make(), false, COLOR, MainActivity.LEARN));
            LinearLayout.LayoutParams flp = Ui.lp(Ui.MATCH, Ui.dp(a, 48), 0);
            flp.setMargins(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 14));
            page.addView(fresh, flp);
            page.post(this::status);
            return page;
        }

        private void status() {
            info.setText("Score " + score + "   ·   Goal " + goal);
        }

        private void add() {
            List<int[]> free = new ArrayList<>();
            for (int r = 0; r < 4; r++) for (int c = 0; c < 4; c++) if (t[r][c] == 0) free.add(new int[]{r, c});
            if (free.isEmpty()) return;
            int[] f = free.get(a.rnd.nextInt(free.size()));
            t[f[0]][f[1]] = a.rnd.nextInt(10) == 0 ? 4 : 2;
        }

        /** Slides towards dir (0 left, 1 right, 2 up, 3 down); true if anything moved. */
        private boolean slide(int dir) {
            boolean moved = false;
            for (int k = 0; k < 4; k++) {
                int[] line = new int[4];
                for (int i = 0; i < 4; i++) line[i] = get(dir, k, i);
                int[] out = new int[4];
                int w = 0, last = 0;
                for (int i = 0; i < 4; i++) {
                    int v = line[i];
                    if (v == 0) continue;
                    if (last == v) {
                        out[w - 1] = v * 2;
                        score += v * 2;
                        last = 0;
                    } else {
                        out[w++] = v;
                        last = v;
                    }
                }
                for (int i = 0; i < 4; i++) {
                    if (out[i] != line[i]) moved = true;
                    put(dir, k, i, out[i]);
                }
            }
            return moved;
        }

        private int get(int dir, int k, int i) {
            switch (dir) {
                case 0: return t[k][i];
                case 1: return t[k][3 - i];
                case 2: return t[i][k];
                default: return t[3 - i][k];
            }
        }

        private void put(int dir, int k, int i, int v) {
            switch (dir) {
                case 0: t[k][i] = v; break;
                case 1: t[k][3 - i] = v; break;
                case 2: t[i][k] = v; break;
                default: t[3 - i][k] = v;
            }
        }

        private boolean canMove() {
            for (int r = 0; r < 4; r++)
                for (int c = 0; c < 4; c++) {
                    if (t[r][c] == 0) return true;
                    if (c < 3 && t[r][c] == t[r][c + 1]) return true;
                    if (r < 3 && t[r][c] == t[r + 1][c]) return true;
                }
            return false;
        }

        void swipe(int dir) {
            if (!slide(dir)) return;
            add();
            view.invalidate();
            status();
            int best = 0;
            for (int[] r : t) for (int v : r) best = Math.max(best, v);
            if (!reached && best >= goal) {
                reached = true;
                win(a, 3, "You made " + goal + "! Keep going if you like.");
            }
            if (!canMove()) {
                info.setText("No more moves! Score " + score);
                a.speaker.say("No more moves. Your score is " + score + ".");
                a.stats.addScore("2048", Math.min(10, score / 100), 10);
            }
        }

        private final class Grid extends View {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final RectF rr = new RectF();
            private float sx, sy;

            Grid(Context c) {
                super(c);
                p.setTextAlign(Paint.Align.CENTER);
                p.setFakeBoldText(true);
                setContentDescription("2048 grid. Swipe to move the tiles.");
            }

            private int color(int v) {
                switch (v) {
                    case 0: return 0xFFCDC1B4;
                    case 2: return 0xFFEEE4DA;
                    case 4: return 0xFFEDE0C8;
                    case 8: return 0xFFF2B179;
                    case 16: return 0xFFF59563;
                    case 32: return 0xFFF67C5F;
                    case 64: return 0xFFF65E3B;
                    case 128: return 0xFFEDCF72;
                    case 256: return 0xFFEDCC61;
                    case 512: return 0xFFEDC850;
                    default: return 0xFFEDC22E;
                }
            }

            @Override
            protected void onDraw(Canvas c) {
                float size = Math.min(getWidth(), getHeight()), x0 = (getWidth() - size) / 2, y0 = (getHeight() - size) / 2, cell = size / 4;
                p.setColor(0xFFBBADA0);
                rr.set(x0, y0, x0 + size, y0 + size);
                c.drawRoundRect(rr, cell * 0.12f, cell * 0.12f, p);
                for (int r = 0; r < 4; r++)
                    for (int k = 0; k < 4; k++) {
                        int v = t[r][k];
                        rr.set(x0 + k * cell + cell * 0.06f, y0 + r * cell + cell * 0.06f, x0 + (k + 1) * cell - cell * 0.06f, y0 + (r + 1) * cell - cell * 0.06f);
                        p.setColor(color(v));
                        c.drawRoundRect(rr, cell * 0.1f, cell * 0.1f, p);
                        if (v == 0) continue;
                        String s = String.valueOf(v);
                        p.setColor(v <= 4 ? 0xFF776E65 : Color.WHITE);
                        p.setTextSize(cell * (s.length() <= 2 ? 0.45f : s.length() == 3 ? 0.36f : 0.28f));
                        c.drawText(s, rr.centerX(), rr.centerY() + p.getTextSize() * 0.36f, p);
                    }
            }

            @Override
            public boolean onTouchEvent(MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        getParent().requestDisallowInterceptTouchEvent(true);
                        sx = e.getX();
                        sy = e.getY();
                        break;
                    case MotionEvent.ACTION_UP:
                        float dx = e.getX() - sx, dy = e.getY() - sy, min = getResources().getDisplayMetrics().density * 30;
                        if (Math.max(Math.abs(dx), Math.abs(dy)) > min) {
                            if (Math.abs(dx) > Math.abs(dy)) swipe(dx < 0 ? 0 : 1);
                            else swipe(dy < 0 ? 2 : 3);
                        }
                        performClick();
                        break;
                    default:
                }
                return true;
            }

            @Override
            public boolean performClick() {
                return super.performClick();
            }
        }
    }

    // ================= Mix & make =================

    /** name, picture */
    private static final String[][] ELEMENTS = {{"water", "💧"}, {"fire", "🔥"}, {"earth", "🌍"}, {"air", "💨"},
            {"steam", "♨️"}, {"mud", "🟫"}, {"energy", "⚡"}, {"lava", "🌋"}, {"rain", "🌧️"}, {"dust", "🌫️"}, {"stone", "🪨"}, {"metal", "🔩"},
            {"plant", "🌱"}, {"tree", "🌳"}, {"sea", "🌊"}, {"brick", "🧱"}, {"house", "🏠"}, {"axe", "🪓"}, {"sand", "🏖️"}, {"glass", "🪟"},
            {"wind", "🌬️"}, {"cloud", "☁️"}, {"storm", "⛈️"}, {"forest", "🌲"}, {"robot", "🤖"}, {"hourglass", "⏳"}, {"village", "🏘️"}};
    /** two things that make a third */
    private static final String[][] RECIPES = {{"water", "fire", "steam"}, {"earth", "water", "mud"}, {"fire", "air", "energy"},
            {"earth", "fire", "lava"}, {"water", "air", "rain"}, {"earth", "air", "dust"}, {"lava", "water", "stone"}, {"stone", "fire", "metal"},
            {"rain", "earth", "plant"}, {"plant", "earth", "tree"}, {"water", "water", "sea"}, {"mud", "fire", "brick"}, {"brick", "brick", "house"},
            {"tree", "metal", "axe"}, {"stone", "air", "sand"}, {"sand", "fire", "glass"}, {"air", "air", "wind"}, {"steam", "air", "cloud"},
            {"cloud", "energy", "storm"}, {"tree", "tree", "forest"}, {"metal", "energy", "robot"}, {"glass", "sand", "hourglass"},
            {"house", "house", "village"}};

    private static final class Mix {
        private final MainActivity a;
        private final Set<String> found = new HashSet<>();
        private String one, two;
        private TextView slotA, slotB, result, info;
        private FlowLayout shelf;

        Mix(MainActivity a) {
            this.a = a;
            found.addAll(Arrays.asList("water", "fire", "earth", "air"));
            for (String s : a.prefs.getString("mix_found", "").split(",")) if (!s.isEmpty()) found.add(s);
        }

        private static String pic(String name) {
            for (String[] e : ELEMENTS) if (e[0].equals(name)) return e[1];
            return "❓";
        }

        View make() {
            LinearLayout page = WordPlay.page(a, "🧪 Mix & make", COLOR);
            info = Ui.text(a, "", 16, Color.WHITE, true);
            page.addView(info);
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            int p = Ui.dp(a, 12);
            box.setPadding(p, 0, p, p);
            LinearLayout mixRow = new LinearLayout(a);
            mixRow.setGravity(Gravity.CENTER);
            slotA = cell(a, "?", 30, Color.WHITE);
            slotB = cell(a, "?", 30, Color.WHITE);
            result = cell(a, "", 30, 0xFFFFF8E1);
            Ui.click(slotA, () -> {
                one = null;
                render();
            });
            Ui.click(slotB, () -> {
                two = null;
                render();
            });
            mixRow.addView(slotA, Ui.lp(a, 0, Ui.dp(a, 96), 1, 3));
            mixRow.addView(Ui.text(a, "+", 30, Color.WHITE, true));
            mixRow.addView(slotB, Ui.lp(a, 0, Ui.dp(a, 96), 1, 3));
            mixRow.addView(Ui.text(a, "=", 30, Color.WHITE, true));
            mixRow.addView(result, Ui.lp(a, 0, Ui.dp(a, 96), 1, 3));
            box.addView(mixRow);
            TextView mix = Ui.button(a, "🧪 Mix!", 0xFFFFD54F, Ui.INK, this::mix);
            LinearLayout.LayoutParams mlp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
            mlp.topMargin = Ui.dp(a, 10);
            box.addView(mix, mlp);
            box.addView(Ui.text(a, "Tap two things to put them in the pot. You can use the same thing twice.", 15, Color.WHITE, false));
            shelf = new FlowLayout(a);
            shelf.setPadding(0, Ui.dp(a, 10), 0, 0);
            box.addView(shelf);
            ScrollView sv = new ScrollView(a);
            sv.addView(box);
            page.addView(sv, Ui.lp(Ui.MATCH, 0, 1));
            page.post(() -> {
                fill();
                render();
                a.speaker.say("Mix two things to make something new!");
            });
            return page;
        }

        private void fill() {
            shelf.removeAllViews();
            for (String[] e : ELEMENTS) {
                if (!found.contains(e[0])) continue;
                final String name = e[0];
                TextView t = cell(a, e[1] + "\n" + name, 15, Color.WHITE);
                t.setPadding(Ui.dp(a, 10), Ui.dp(a, 6), Ui.dp(a, 10), Ui.dp(a, 6));
                t.setMinWidth(Ui.dp(a, 76));
                Ui.click(t, () -> {
                    if (one == null) one = name;
                    else two = name;
                    a.speaker.say(name);
                    render();
                });
                shelf.addView(t);
            }
            info.setText("Found " + found.size() + " of " + ELEMENTS.length);
        }

        private void render() {
            slotA.setText(one == null ? "?" : pic(one) + "\n" + one);
            slotB.setText(two == null ? "?" : pic(two) + "\n" + two);
        }

        private void mix() {
            if (one == null || two == null) {
                a.speaker.say("Put two things in the pot first.");
                return;
            }
            String made = null;
            for (String[] r : RECIPES)
                if ((r[0].equals(one) && r[1].equals(two)) || (r[0].equals(two) && r[1].equals(one))) made = r[2];
            if (made == null) {
                result.setText("💨\nnothing");
                Ui.shake(result);
                a.speaker.say("Nothing happened. Try a different pair!");
            } else {
                result.setText(pic(made) + "\n" + made);
                Ui.popIn(result, 0);
                if (found.add(made)) {
                    a.prefs.edit().putString("mix_found", String.join(",", found)).apply();
                    win(a, 1, one + " and " + two + " make " + made + "! New!");
                    fill();
                    if (found.size() == ELEMENTS.length) a.later(2000, () -> a.speaker.say("Amazing! You found everything!"));
                } else a.speaker.say(one + " and " + two + " make " + made + ".");
            }
            one = null;
            two = null;
            render();
        }
    }
}
