package com.kidslearn.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Kids' yoga: story adventures told pose by pose, songs to move to (with a kids' Surya Namaskar), animal yoga at three
 * levels, "Yoga power" workouts, a library of 40 poses rated 1–5 stars that unlocks as children try more, partner poses,
 * six yoga games and badges. Background music is made in code (calm flute, bells or a drum beat).
 */
final class Yoga {
    static final int COLOR = 0xFF558B2F;

    /** picture, name, Sanskrit name, difficulty 1–5, seconds to hold, kind, how to do it */
    static final String[][] POSES = {
            {"🏔️", "Mountain", "Tadasana", "1", "20", "balance", "Stand tall with your feet together and arms by your sides. Breathe and grow tall like a mountain."},
            {"🌳", "Tree", "Vrikshasana", "2", "20", "balance", "Stand on one leg. Put the other foot on your ankle or calf, never on the knee. Hands together, or up like branches."},
            {"🦋", "Butterfly", "Baddha Konasana", "1", "30", "stretch", "Sit tall. Put the soles of your feet together and hold your toes. Flap your knees gently like wings."},
            {"🐱", "Cat", "Marjaryasana", "1", "15", "stretch", "On hands and knees, round your back up high like a stretching cat. Tuck your chin in."},
            {"🐄", "Cow", "Bitilasana", "1", "15", "stretch", "On hands and knees, let your tummy drop and look up. Say moo!"},
            {"🐕", "Downward dog", "Adho Mukha Svanasana", "2", "20", "strength", "Hands and feet on the floor, lift your hips high to make an upside-down V. Let your head hang."},
            {"🐍", "Cobra", "Bhujangasana", "2", "15", "stretch", "Lie on your tummy, hands under your shoulders. Gently lift your chest and hiss. Keep your hips down."},
            {"🧒", "Child's pose", "Balasana", "1", "30", "calm", "Kneel, sit back on your heels and fold forward. Rest your forehead on the floor."},
            {"🐸", "Frog", "Malasana", "2", "20", "strength", "Feet wide, squat down low with knees apart. Hands together in front of your chest. Ribbit!"},
            {"🦩", "Flamingo", "Eka Padasana", "2", "15", "balance", "Stand on one leg and lift the other knee up high. Spread your arms like wings. Then swap legs."},
            {"⭐", "Star", "Utthita Tadasana", "1", "15", "strength", "Jump your feet wide and stretch your arms out wide. Shine like a star!"},
            {"🪑", "Chair", "Utkatasana", "2", "15", "strength", "Feet together, bend your knees as if sitting on an invisible chair. Reach your arms up."},
            {"⛵", "Boat", "Navasana", "3", "15", "strength", "Sit, lean back a little and lift your feet off the floor. Arms forward. Balance like a boat."},
            {"🌉", "Bridge", "Setu Bandhasana", "2", "15", "strength", "Lie on your back, knees bent, feet flat. Press your feet down and lift your hips."},
            {"🦁", "Lion breath", "Simhasana", "1", "10", "calm", "Kneel with hands on knees. Breathe in, then open your mouth wide, stick out your tongue and ROAR the air out."},
            {"🐢", "Turtle", "Kurmasana", "3", "20", "stretch", "Sit with legs wide, knees bent. Fold forward and slide your arms under your knees, like a turtle in its shell."},
            {"🐪", "Camel", "Ustrasana", "3", "10", "stretch", "Kneel tall, hands on your lower back. Gently lean back and lift your chest. Keep your neck long."},
            {"🛡️", "Warrior 1", "Virabhadrasana I", "2", "15", "strength", "Step one foot far back. Bend your front knee and reach both arms up high. Be strong and brave."},
            {"🏹", "Warrior 2", "Virabhadrasana II", "2", "15", "strength", "Feet wide, bend your front knee. Arms out straight, look over your front hand like an archer."},
            {"✈️", "Aeroplane", "Virabhadrasana III", "4", "10", "balance", "Stand on one leg, lean forward and lift the other leg behind you. Arms out like wings. Fly!"},
            {"🔺", "Triangle", "Trikonasana", "2", "15", "stretch", "Feet wide. Reach one hand down to your shin and the other up to the sky."},
            {"🌙", "Crescent moon", "Urdhva Hastasana side bend", "1", "10", "stretch", "Stand tall with hands together above your head. Bend gently to one side like a moon, then the other."},
            {"🪵", "Plank", "Phalakasana", "2", "15", "strength", "Hands under shoulders, legs straight behind you. Keep your body flat and strong like a plank."},
            {"🌈", "Side plank", "Vasisthasana", "4", "10", "strength", "From plank, turn onto one hand and the sides of your feet. Lift your top arm like a rainbow."},
            {"🐦", "Crow", "Bakasana", "5", "5", "balance", "Squat with hands flat on the floor. Rest your knees on your arms and lean forward to lift your feet. Put a pillow in front!"},
            {"🎀", "Bow", "Dhanurasana", "3", "10", "stretch", "Lie on your tummy, bend your knees and hold your ankles. Lift your chest and legs like a bow."},
            {"🐟", "Fish", "Matsyasana", "3", "15", "stretch", "Lie on your back with hands under your bottom. Press your elbows down and gently lift your chest."},
            {"👶", "Happy baby", "Ananda Balasana", "1", "20", "calm", "Lie on your back, hold your feet with knees wide and rock gently side to side."},
            {"🪷", "Easy lotus", "Sukhasana", "1", "30", "calm", "Sit cross-legged with a tall back, hands on your knees. Close your eyes and breathe slowly."},
            {"☸️", "Wheel", "Chakrasana", "5", "5", "strength", "Only with a grown-up. Lie on your back, hands by your ears, and push up into a big arch."},
            {"💃", "Dancer", "Natarajasana", "4", "10", "balance", "Stand on one leg, hold the other foot behind you and lean forward, reaching your free arm ahead."},
            {"🦅", "Eagle", "Garudasana", "4", "10", "balance", "Bend your knees, wrap one leg over the other and cross your arms. Hold steady like an eagle."},
            {"🦍", "Gorilla", "Padahastasana", "2", "15", "stretch", "Fold forward with knees a little bent. Slide your hands under your feet, palms up."},
            {"🦎", "Lizard", "Utthan Pristhasana", "3", "15", "stretch", "From a lunge, put both hands inside your front foot and sink down low like a lizard."},
            {"🌾", "Rag doll", "Uttanasana", "1", "20", "calm", "Stand, bend your knees softly and fold forward. Let your arms and head hang loose and floppy."},
            {"🦸", "Superhero", "Shalabhasana", "2", "10", "strength", "Lie on your tummy, stretch your arms forward and lift your arms, chest and legs. Fly!"},
            {"🐌", "Snail", "Halasana", "4", "10", "stretch", "Only with a grown-up. Lie on your back and slowly bring your legs over your head towards the floor."},
            {"🕯️", "Candle", "Sarvangasana", "4", "10", "balance", "Only with a grown-up. Lie on your back, lift your legs to the sky and hold your back with your hands."},
            {"🕊️", "Pigeon", "Kapotasana (easy)", "3", "20", "stretch", "From downward dog, bring one knee forward behind your wrist and stretch the other leg back. Rest down."},
            {"😴", "Sleeping pose", "Shavasana", "1", "30", "calm", "Lie on your back, arms and legs relaxed. Close your eyes and let your whole body rest."}};

    /** picture, name, how to do it */
    static final String[][] PARTNER = {
            {"🌳🌳", "Double tree", "Stand side by side with arms around each other's waists. Both lift your outside foot into tree pose."},
            {"⛵⛵", "Partner boat", "Sit facing each other, hold hands, put the soles of your feet together and lift your legs into a V."},
            {"🪚", "Seesaw", "Sit facing each other with legs wide and feet touching. Hold hands; one leans back while the other leans forward."},
            {"🫂", "Back-to-back breathing", "Sit back to back. Breathe slowly together and feel your partner breathe."},
            {"🪑🪑", "Partner chair", "Stand back to back, link arms and slowly walk your feet out and bend your knees together."},
            {"🪞", "Mirror me", "Stand face to face. One makes slow shapes, the other copies like a mirror. Then swap."}};

    /** first row: picture, title; then: what happens, which pose */
    static final String[][][] STORIES = {
            {{"🌴", "Jungle adventure"}, {"Let's go on a jungle adventure! Stand tall like a mountain at the jungle gate.", "Mountain"},
                    {"We find a giant tree. Grow your branches!", "Tree"}, {"A snake slides past. Hiss like a cobra!", "Cobra"},
                    {"A lion wakes up and gives a big roar!", "Lion breath"}, {"Butterflies flutter over the flowers.", "Butterfly"},
                    {"Frogs hop by the pond.", "Frog"}, {"Time to rest in our hammock. Sleep softly.", "Sleeping pose"}},
            {{"🌊", "Under the sea"}, {"Stand tall on the beach and look at the sea.", "Mountain"},
                    {"Sail out in a little boat.", "Boat"}, {"Dive in and swim like a fish.", "Fish"}, {"A turtle swims by. Tuck into your shell.", "Turtle"},
                    {"The waves go up and down. Be a cat…", "Cat"}, {"…and a cow!", "Cow"}, {"Back on the warm sand, rest.", "Sleeping pose"}},
            {{"🚀", "Trip to the stars"}, {"Stand tall like a rocket on the launch pad.", "Mountain"},
                    {"Three, two, one, blast off! Reach up high.", "Crescent moon"}, {"Fly between the planets.", "Aeroplane"},
                    {"Shine bright like a star.", "Star"}, {"Zoom through space like a superhero.", "Superhero"},
                    {"Land softly and rest under the stars.", "Sleeping pose"}},
            {{"🐄", "Morning on the farm"}, {"The rooster crows. Wake up and stretch up tall.", "Mountain"},
                    {"The farm cat stretches.", "Cat"}, {"The cow says moo.", "Cow"}, {"The dog runs to say hello.", "Downward dog"},
                    {"A frog jumps into the pond.", "Frog"}, {"Sit on the farm gate.", "Chair"}, {"The sun sets. Curl up like a child.", "Child's pose"}},
            {{"🏔️", "Himalaya trek"}, {"We stand at the foot of the great mountains.", "Mountain"},
                    {"Be a brave warrior and start climbing.", "Warrior 1"}, {"Cross a bridge over a rushing river.", "Bridge"},
                    {"A camel carries our bags.", "Camel"}, {"Look far away like an archer.", "Warrior 2"},
                    {"We reach the top! Sit like a lotus and breathe the fresh air.", "Easy lotus"}},
            {{"🌸", "Garden of calm"}, {"Plant a tiny seed. Curl up small.", "Child's pose"},
                    {"The seed grows up towards the sun.", "Mountain"}, {"It becomes a tall tree.", "Tree"},
                    {"Butterflies come to visit.", "Butterfly"}, {"Soft rain falls. Hang loose like a rag doll.", "Rag doll"},
                    {"Rest in the warm sunshine.", "Sleeping pose"}}};

    /** first row: picture, title; then: words to sing, picture, pose (or ""), seconds */
    static final String[][][] SONGS = {
            {{"🙆", "Stretch up high"}, {"Stretch up high, touch the sky!", "🙆", "Crescent moon", "8"},
                    {"Bend down low, touch your toes!", "🌾", "Rag doll", "8"}, {"Arms out wide, shine like a star!", "⭐", "Star", "8"},
                    {"Sit on a chair that isn't there!", "🪑", "Chair", "8"}},
            {{"🌳", "I'm a tree"}, {"I'm a tree, I'm a tree, standing tall, look at me!", "🌳", "Tree", "10"},
                    {"The wind is blowing, sway, sway, sway.", "🍃", "Tree", "8"}, {"Swap my leg and grow the other way!", "🌳", "Tree", "10"}},
            {{"🐾", "Animal parade"}, {"Hop like a frog, hop hop hop!", "🐸", "Frog", "8"}, {"Stretch like a cat, up up up!", "🐱", "Cat", "8"},
                    {"Moo like a cow, down down down!", "🐄", "Cow", "8"}, {"Roar like a lion, all around!", "🦁", "Lion breath", "8"}},
            {{"🌬️", "Breathing song"}, {"Smell the flower, breathe in slow.", "🌸", "Easy lotus", "8"},
                    {"Blow the candle, breathe out, blow.", "🕯️", "Easy lotus", "8"}, {"Fill your tummy like a big balloon.", "🎈", "Easy lotus", "8"},
                    {"Let it out slowly, like a quiet tune.", "🎶", "Easy lotus", "8"}},
            {{"☀️", "Sun salutation"}, {"Hands together at your heart. Pranamasana.", "🙏", "", "6"},
                    {"Stretch up and lean back a little. Hasta Uttanasana.", "🙌", "", "6"}, {"Fold forward, hands to the floor. Padahastasana.", "🌾", "", "6"},
                    {"Step one leg back and look up. Ashwa Sanchalanasana.", "🐎", "", "6"}, {"Make a mountain with your body. Parvatasana.", "🐕", "", "6"},
                    {"Knees, chest and chin to the floor. Ashtanga Namaskara.", "🙇", "", "6"}, {"Lift your chest like a cobra. Bhujangasana.", "🐍", "", "6"},
                    {"Back to the mountain. Parvatasana.", "🐕", "", "6"}, {"Step the same leg forward. Ashwa Sanchalanasana.", "🐎", "", "6"},
                    {"Fold forward. Padahastasana.", "🌾", "", "6"}, {"Stretch up high. Hasta Uttanasana.", "🙌", "", "6"},
                    {"Hands to your heart. Pranamasana.", "🙏", "", "6"}},
            {{"🫨", "Shake it out"}, {"Shake your hands, shake shake shake!", "👐", "", "6"}, {"Shake one leg, now the other leg!", "🦵", "", "6"},
                    {"Wiggle your whole body, wiggle wiggle!", "🕺", "", "6"}, {"Now freeze like a mountain. Still, still, still.", "🏔️", "Mountain", "8"}}};

    static final String[][] BADGES = {{"first", "🌱", "First yoga session"}, {"story3", "📚", "Finished 3 yoga stories"},
            {"poses10", "🧘", "Tried 10 different poses"}, {"poses40", "🏆", "Tried all 40 poses"}, {"balance", "⚖️", "Held 10 balance poses"},
            {"streak3", "🔥", "Yoga 3 days in a row"}, {"sun", "☀️", "Did a sun salutation"}, {"partner", "🤝", "Did a partner pose"},
            {"hard", "💪", "Finished a hard workout"}, {"breath", "🌬️", "Breathing buddy 3 times"}, {"balancer", "🦩", "Balanced for 30 seconds"},
            {"music", "🎧", "Finished a playlist"}};

    private Yoga() {
    }

    static int pose(String name) {
        for (int i = 0; i < POSES.length; i++) if (POSES[i][1].equals(name)) return i;
        return -1;
    }

    static int stars(int p) {
        return Integer.parseInt(POSES[p][3]);
    }

    static String starText(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 5; i++) sb.append(i < n ? "★" : "☆");
        return sb.toString();
    }

    static int tried(MainActivity a) {
        int n = 0;
        for (int i = 0; i < POSES.length; i++) if (a.prefs.getBoolean("yoga_done_" + i, false)) n++;
        return n;
    }

    /** Harder poses open as children try more poses (or straight away for older classes). */
    static int maxStars(MainActivity a) {
        int t = tried(a);
        if (t >= 16 || a.grade() >= 4) return 5;
        if (t >= 8 || a.grade() >= 3) return 3;
        return 2;
    }

    // ---- steps for the session player ----

    static final class Step {
        String emoji, title, sanskrit = "", story = "", info = "", say;
        int seconds, pose = -1;
        boolean partner;
    }

    static Step poseStep(int p, String story, float holdScale) {
        String[] r = POSES[p];
        Step s = new Step();
        s.pose = p;
        s.emoji = r[0];
        s.title = r[1];
        s.sanskrit = r[2] + "   " + starText(Integer.parseInt(r[3]));
        s.story = story;
        s.info = r[6];
        s.seconds = Math.round(Integer.parseInt(r[4]) * holdScale);
        s.say = (story.isEmpty() ? "" : story + " ") + r[1] + " pose. " + r[6];
        return s;
    }

    // ---- menus ----

    static Runnable stories(final MainActivity a) {
        String[] labels = new String[STORIES.length];
        Runnable[] go = new Runnable[STORIES.length];
        for (int i = 0; i < STORIES.length; i++) {
            final int k = i;
            labels[i] = STORIES[i][0][0] + "  " + STORIES[i][0][1] + "  ·  " + (STORIES[i].length - 1) + " poses";
            go[i] = () -> {
                List<Step> steps = new ArrayList<>();
                for (int j = 1; j < STORIES[k].length; j++) {
                    int p = pose(STORIES[k][j][1]);
                    steps.add(poseStep(p, STORIES[k][j][0], 1f));
                }
                Session s = new Session(a, STORIES[k][0][0] + " " + STORIES[k][0][1], steps, 1);
                s.onDone = () -> {
                    int n = a.prefs.getInt("yoga_stories", 0) + 1;
                    a.prefs.edit().putInt("yoga_stories", n).apply();
                    if (n >= 3) award(a, "story3");
                };
                a.show(s.make(), false, COLOR, MainActivity.LEARN);
            };
        }
        return HomeScreen.menu(a, "📚 Yoga stories", COLOR, labels, go);
    }

    private static List<Step> songSteps(int k) {
        List<Step> out = new ArrayList<>();
        String[][] song = SONGS[k];
        for (int j = 1; j < song.length; j++) {
            String[] l = song[j];
            Step s = new Step();
            s.emoji = l[1];
            s.title = song[0][1];
            s.story = l[0];
            s.say = l[0];
            s.seconds = Integer.parseInt(l[3]);
            if (!l[2].isEmpty()) {
                s.pose = pose(l[2]);
                s.sanskrit = POSES[s.pose][1] + " · " + POSES[s.pose][2];
                s.info = POSES[s.pose][6];
            }
            out.add(s);
        }
        return out;
    }

    static Runnable sing(final MainActivity a) {
        int n = SONGS.length;
        String[] labels = new String[n + 3];
        Runnable[] go = new Runnable[n + 3];
        for (int i = 0; i < n; i++) {
            final int k = i;
            labels[i] = SONGS[i][0][0] + "  " + SONGS[i][0][1];
            go[i] = () -> {
                Session s = new Session(a, SONGS[k][0][0] + " " + SONGS[k][0][1], songSteps(k), 3);
                if (k == 4) s.onDone = () -> award(a, "sun");
                a.show(s.make(), false, COLOR, MainActivity.LEARN);
            };
        }
        int[] mins = {5, 10, 15};
        for (int m = 0; m < 3; m++) {
            final int minutes = mins[m];
            labels[n + m] = "🎧  Playlist  ·  " + minutes + " minutes";
            go[n + m] = () -> {
                // songs in a shuffled order, with story poses in between, until the time is filled
                List<Step> steps = new ArrayList<>();
                List<Integer> order = new ArrayList<>();
                for (int i = 0; i < SONGS.length; i++) order.add(i);
                Collections.shuffle(order, a.rnd);
                int total = 0, si = 0;
                while (total < minutes * 60 && si < 40) {
                    for (Step st : songSteps(order.get(si % order.size()))) {
                        steps.add(st);
                        total += st.seconds + 4;
                    }
                    int p = randomPose(a, maxStars(a), null);
                    steps.add(poseStep(p, "", 1f));
                    total += Integer.parseInt(POSES[p][4]) + 6;
                    si++;
                }
                Session s = new Session(a, "🎧 " + minutes + "-minute playlist", steps, 3);
                s.onDone = () -> award(a, "music");
                a.show(s.make(), false, COLOR, MainActivity.LEARN);
            };
        }
        return HomeScreen.menu(a, "🎵 Sing & move", COLOR, labels, go);
    }

    private static int randomPose(MainActivity a, int max, String kind) {
        List<Integer> pool = new ArrayList<>();
        for (int i = 0; i < POSES.length; i++)
            if (stars(i) <= max && !POSES[i][6].startsWith("Only") && (kind == null || kind.contains(POSES[i][5]))) pool.add(i);
        return pool.get(a.rnd.nextInt(pool.size()));
    }

    private static final String[] ANIMALS = {"Cat", "Cow", "Downward dog", "Cobra", "Frog", "Flamingo", "Butterfly", "Lion breath", "Turtle",
            "Camel", "Crow", "Fish", "Eagle", "Gorilla", "Lizard", "Pigeon"};

    static Runnable animals(final MainActivity a) {
        final String[] levels = {"🐣  Easy", "🐯  Medium", "🦅  Hard"};
        final int[] max = {2, 3, 5};
        Runnable[] go = new Runnable[3];
        for (int l = 0; l < 3; l++) {
            final int lv = l;
            go[l] = () -> {
                List<Integer> pool = new ArrayList<>();
                for (String n : ANIMALS) {
                    int p = pose(n);
                    if (stars(p) <= max[lv]) pool.add(p);
                }
                Collections.shuffle(pool, a.rnd);
                List<Step> steps = new ArrayList<>();
                for (int i = 0; i < Math.min(6, pool.size()); i++) {
                    int p = pool.get(i);
                    steps.add(poseStep(p, "Be a " + POSES[p][1].toLowerCase().replace(" breath", "") + "!", 1f + 0.25f * lv));
                }
                Session s = new Session(a, "🐾 Animal yoga · " + levels[lv].substring(4), steps, 1);
                if (lv == 2) s.onDone = () -> award(a, "hard");
                a.show(s.make(), false, COLOR, MainActivity.LEARN);
            };
        }
        return HomeScreen.menu(a, "🐾 Animal yoga", COLOR, levels, go);
    }

    static Runnable power(final MainActivity a) {
        final String[] levels = {"🙂  Easy  ·  6 poses", "😤  Medium  ·  8 poses", "🔥  Hard  ·  10 poses"};
        Runnable[] go = new Runnable[3];
        for (int l = 0; l < 3; l++) {
            final int lv = l;
            go[l] = () -> {
                List<Step> steps = new ArrayList<>();
                int count = 6 + 2 * lv, max = Math.min(maxStars(a), 2 + lv);
                List<Integer> used = new ArrayList<>();
                while (steps.size() < count) {
                    int p = randomPose(a, max, "strength balance");
                    if (used.contains(p) && used.size() < 12) continue;
                    used.add(p);
                    steps.add(poseStep(p, "Power pose " + (steps.size() + 1) + "!", 1f + 0.25f * lv));
                }
                Session s = new Session(a, "💪 Yoga power", steps, 3);
                if (lv == 2) s.onDone = () -> award(a, "hard");
                a.show(s.make(), false, COLOR, MainActivity.LEARN);
            };
        }
        return HomeScreen.menu(a, "💪 Yoga power", COLOR, levels, go);
    }

    static Runnable library(final MainActivity a) {
        return () -> a.show(libraryView(a, 0), false, COLOR, MainActivity.LEARN);
    }

    static Runnable games(final MainActivity a) {
        return HomeScreen.menu(a, "🎲 Yoga games", COLOR,
                new String[]{"🎲  Yoga dice", "🧊  Pose freeze", "🗣️  Simon says yoga", "🦩  Balance timer", "🌬️  Breathing buddy", "❓  Guess the pose"},
                new Runnable[]{() -> a.show(new Dice(a).make(), false, COLOR, MainActivity.LEARN),
                        () -> a.show(new Freeze(a).make(), false, COLOR, MainActivity.LEARN),
                        () -> a.show(new WordPlay.Choice(a, "Simon says yoga", COLOR, 10, Yoga::simonQ).make(), false, COLOR, MainActivity.QUIZ),
                        () -> a.show(new Balance(a).make(), false, COLOR, MainActivity.LEARN),
                        () -> a.show(new Breath(a).make(), false, COLOR, MainActivity.LEARN),
                        () -> a.show(new WordPlay.Choice(a, "Guess the pose", COLOR, 8, Yoga::guessQ).make(), false, COLOR, MainActivity.QUIZ)});
    }

    static Runnable badges(final MainActivity a) {
        return () -> a.show(badgesView(a), false, COLOR, MainActivity.LEARN);
    }

    // ---- badges ----

    static boolean has(MainActivity a, String id) {
        return a.prefs.getBoolean("yoga_badge_" + id, false);
    }

    static void award(MainActivity a, String id) {
        if (has(a, id)) return;
        for (String[] b : BADGES)
            if (b[0].equals(id)) {
                a.prefs.edit().putBoolean("yoga_badge_" + id, true).apply();
                a.addStars(2);
                a.confetti();
                Toast.makeText(a, b[1] + " New badge: " + b[2], Toast.LENGTH_LONG).show();
                a.later(1800, () -> a.speaker.say("New badge! " + b[2] + "!"));
            }
    }

    /** After any session: count poses, update the streak, give the badges that are now earned. */
    static void record(MainActivity a, List<Step> done) {
        android.content.SharedPreferences.Editor ed = a.prefs.edit();
        int balance = a.prefs.getInt("yoga_balance", 0);
        boolean partner = false;
        for (Step s : done) {
            if (s.pose >= 0) {
                ed.putBoolean("yoga_done_" + s.pose, true);
                if ("balance".equals(POSES[s.pose][5])) balance++;
            }
            if (s.partner) partner = true;
        }
        int day = MainActivity.today(), last = a.prefs.getInt("yoga_last", -9), streak = a.prefs.getInt("yoga_streak", 0);
        if (last != day) streak = last == day - 1 ? streak + 1 : 1;
        ed.putInt("yoga_balance", balance).putInt("yoga_last", day).putInt("yoga_streak", streak).apply();
        award(a, "first");
        int t = tried(a);
        if (t >= 10) award(a, "poses10");
        if (t >= POSES.length) award(a, "poses40");
        if (balance >= 10) award(a, "balance");
        if (streak >= 3) award(a, "streak3");
        if (partner) award(a, "partner");
    }

    private static View badgesView(MainActivity a) {
        LinearLayout page = WordPlay.page(a, "🏅 Yoga badges", COLOR);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(a, 14);
        box.setPadding(p, 0, p, p);
        int got = 0;
        for (String[] b : BADGES) if (has(a, b[0])) got++;
        box.addView(Ui.text(a, got + " of " + BADGES.length + " badges  ·  🧘 " + tried(a) + " of 40 poses tried  ·  🔥 "
                + a.prefs.getInt("yoga_streak", 0) + "-day streak", 16, Color.WHITE, true));
        LinearLayout row = null;
        for (int i = 0; i < BADGES.length; i++) {
            if (i % 3 == 0) {
                row = new LinearLayout(a);
                box.addView(row);
            }
            boolean on = has(a, BADGES[i][0]);
            TextView t = Ui.text(a, BADGES[i][1] + "\n" + BADGES[i][2], 14, on ? Ui.INK : 0xFF90A4AE, true);
            t.setBackground(Ui.round(on ? 0xFFFFF59D : 0x33FFFFFF, Ui.dp(a, 16)));
            t.setPadding(Ui.dp(a, 6), Ui.dp(a, 12), Ui.dp(a, 6), Ui.dp(a, 12));
            t.setAlpha(on ? 1f : 0.6f);
            row.addView(t, Ui.lp(a, 0, Ui.WRAP, 1, 4));
        }
        ScrollView sv = new ScrollView(a);
        sv.addView(box);
        page.addView(sv, Ui.lp(Ui.MATCH, 0, 1));
        return page;
    }

    // ---- pose library ----

    private static View libraryView(final MainActivity a, final int filter) {
        LinearLayout page = WordPlay.page(a, "🧘 Pose library", COLOR);
        final int max = maxStars(a), t = tried(a);
        TextView info = Ui.text(a, "🧘 " + t + " of 40 tried  ·  " + (max >= 5 ? "all stars open" : max >= 3 ? "★4–5 open after 16 poses" : "★3 opens after 8 poses"),
                15, Color.WHITE, true);
        page.addView(info);
        LinearLayout chips = new LinearLayout(a);
        chips.setPadding(Ui.dp(a, 8), Ui.dp(a, 6), Ui.dp(a, 8), Ui.dp(a, 6));
        String[] names = {"All", "★1–2", "★3", "★4–5", "🤝 Partner"};
        for (int i = 0; i < names.length; i++) {
            final int k = i;
            TextView c = Ui.text(a, names[i], 15, Ui.INK, true);
            c.setBackground(Ui.round(k == filter ? 0xFFFFD54F : Color.WHITE, Ui.dp(a, 14)));
            c.setPadding(Ui.dp(a, 12), Ui.dp(a, 6), Ui.dp(a, 12), Ui.dp(a, 6));
            Ui.click(c, () -> a.show(libraryView(a, k), false, COLOR, MainActivity.LEARN));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.WRAP, Ui.WRAP);
            lp.setMargins(Ui.dp(a, 3), 0, Ui.dp(a, 3), 0);
            chips.addView(c, lp);
        }
        HorizontalScrollView hs = new HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(chips);
        page.addView(hs);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(a, 12);
        box.setPadding(p, 0, p, p);
        TextView safe = Ui.text(a, "Use a mat or soft floor. Move slowly and stop if anything hurts. Poses marked “Only with a grown-up” need a helper.",
                14, Ui.INK, false);
        safe.setBackground(Ui.round(0xFFFFF59D, Ui.dp(a, 12)));
        safe.setPadding(p, Ui.dp(a, 8), p, Ui.dp(a, 8));
        box.addView(safe);
        if (filter == 4) {
            for (final String[] pp : PARTNER) {
                View card = card(a, pp[0], pp[1], "with a partner", pp[2], false, true);
                Ui.click(card, () -> {
                    Step s = new Step();
                    s.emoji = pp[0];
                    s.title = pp[1];
                    s.sanskrit = "Partner pose";
                    s.info = pp[2];
                    s.say = pp[1] + ". " + pp[2];
                    s.seconds = 20;
                    s.partner = true;
                    List<Step> one = new ArrayList<>();
                    one.add(s);
                    a.show(new Session(a, "🤝 " + pp[1], one, 0).make(), false, COLOR, MainActivity.LEARN);
                });
                box.addView(card);
            }
        } else {
            List<Integer> order = new ArrayList<>();
            for (int i = 0; i < POSES.length; i++) order.add(i);
            Collections.sort(order, (x, y) -> stars(x) - stars(y));
            for (final int i : order) {
                int st = stars(i);
                if (filter == 1 && st > 2 || filter == 2 && st != 3 || filter == 3 && st < 4) continue;
                final boolean open = st <= max;
                View card = card(a, POSES[i][0], POSES[i][1], POSES[i][2] + "   " + starText(st), POSES[i][6],
                        a.prefs.getBoolean("yoga_done_" + i, false), open);
                Ui.click(card, () -> {
                    if (!open) {
                        a.speaker.say("Try more poses to open this one!");
                        Toast.makeText(a, "Try " + (st == 3 ? 8 : 16) + " poses to open " + starText(st), Toast.LENGTH_LONG).show();
                        return;
                    }
                    List<Step> one = new ArrayList<>();
                    one.add(poseStep(i, "", 1f));
                    a.show(new Session(a, POSES[i][0] + " " + POSES[i][1], one, 0).make(), false, COLOR, MainActivity.LEARN);
                });
                box.addView(card);
            }
        }
        ScrollView sv = new ScrollView(a);
        sv.addView(box);
        page.addView(sv, Ui.lp(Ui.MATCH, 0, 1));
        return page;
    }

    private static View card(MainActivity a, String emoji, String name, String sub, String how, boolean done, boolean open) {
        LinearLayout c = new LinearLayout(a);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setBackground(Ui.round(open ? Color.WHITE : 0xFFCFD8DC, Ui.dp(a, 16)));
        c.setPadding(Ui.dp(a, 10), Ui.dp(a, 8), Ui.dp(a, 10), Ui.dp(a, 8));
        c.addView(Ui.text(a, open ? emoji : "🔒", 38, Ui.INK, false), new LinearLayout.LayoutParams(Ui.dp(a, 64), Ui.WRAP));
        LinearLayout t = new LinearLayout(a);
        t.setOrientation(LinearLayout.VERTICAL);
        TextView n = Ui.text(a, name + (done ? "  ✅" : ""), 18, Ui.INK, true);
        n.setGravity(Gravity.START);
        t.addView(n);
        TextView s = Ui.text(a, sub, 13, 0xFF558B2F, true);
        s.setGravity(Gravity.START);
        t.addView(s);
        TextView h = Ui.text(a, how, 13, 0xFF607D8B, false);
        h.setGravity(Gravity.START);
        h.setMaxLines(2);
        t.addView(h);
        c.addView(t, Ui.lp(0, Ui.WRAP, 1));
        LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
        lp.topMargin = Ui.dp(a, 8);
        c.setLayoutParams(lp);
        return c;
    }

    // ---- the session player: one pose (or song line) after another, each held for a count ----

    static final class Session {
        private final MainActivity a;
        private final String title;
        private final List<Step> steps;
        private final List<Step> done = new ArrayList<>();
        private final MusicLoop music;
        Runnable onDone;
        private int idx, left, run;
        private boolean paused, finished;
        private TextView prog, emoji, name, sanskrit, story, info, play, mus;
        private Ring ring;

        /** defaultMusic: 0 off, 1 calm flute, 2 bells, 3 drum beat (used when the child hasn't chosen one) */
        Session(MainActivity a, String title, List<Step> steps, int defaultMusic) {
            this.a = a;
            this.title = title;
            this.steps = steps;
            this.music = new MusicLoop(a, a.prefs.getInt("yoga_music", defaultMusic));
        }

        View make() {
            LinearLayout page = WordPlay.page(a, title, COLOR);
            prog = Ui.text(a, "", 15, Color.WHITE, true);
            page.addView(prog);
            LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 24)));
            int p = Ui.dp(a, 14);
            card.setPadding(p, p, p, p);
            story = Ui.text(a, "", 18, 0xFF33691E, true);
            card.addView(story);
            emoji = Ui.text(a, "", 92, Ui.INK, false);
            card.addView(emoji);
            name = Ui.text(a, "", 28, Ui.INK, true);
            card.addView(name);
            sanskrit = Ui.text(a, "", 14, 0xFF78909C, false);
            card.addView(sanskrit);
            info = Ui.text(a, "", 16, Ui.INK, false);
            info.setPadding(0, Ui.dp(a, 6), 0, 0);
            card.addView(info);
            ScrollView sv = new ScrollView(a);
            sv.addView(card);
            LinearLayout.LayoutParams clp = Ui.lp(Ui.MATCH, 0, 1);
            clp.setMargins(Ui.dp(a, 12), Ui.dp(a, 6), Ui.dp(a, 12), Ui.dp(a, 6));
            page.addView(sv, clp);
            LinearLayout bottom = new LinearLayout(a);
            bottom.setGravity(Gravity.CENTER_VERTICAL);
            bottom.setPadding(Ui.dp(a, 10), 0, Ui.dp(a, 10), Ui.dp(a, 12));
            ring = new Ring(a);
            ring.setOnClickListener(v -> togglePause());
            bottom.addView(ring, new LinearLayout.LayoutParams(Ui.dp(a, 96), Ui.dp(a, 96)));
            LinearLayout btns = new LinearLayout(a);
            btns.setOrientation(LinearLayout.VERTICAL);
            LinearLayout r1 = new LinearLayout(a);
            r1.addView(PhonicsCourse.tool(a, "⏮", () -> go(Math.max(0, idx - 1))), Ui.lp(a, 0, Ui.dp(a, 48), 1, 3));
            play = PhonicsCourse.tool(a, "⏸ Pause", this::togglePause);
            r1.addView(play, Ui.lp(a, 0, Ui.dp(a, 48), 1.6f, 3));
            r1.addView(PhonicsCourse.tool(a, "⏭", () -> next(false)), Ui.lp(a, 0, Ui.dp(a, 48), 1, 3));
            btns.addView(r1);
            mus = PhonicsCourse.tool(a, "", this::nextMusic);
            btns.addView(mus, Ui.lp(a, Ui.MATCH, Ui.dp(a, 44), 0, 3));
            bottom.addView(btns, Ui.lp(0, Ui.WRAP, 1));
            page.addView(bottom);
            a.onLeave(() -> {
                paused = true;
                music.stop();
                a.speaker.stop();
            });
            page.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override
                public void onViewAttachedToWindow(View v) {
                }

                @Override
                public void onViewDetachedFromWindow(View v) {
                    run++;
                    music.release();
                }
            });
            page.post(() -> {
                mus.setText(MusicLoop.NAMES[music.mode]);
                music.start();
                go(0);
            });
            return page;
        }

        private void nextMusic() {
            music.set((music.mode + 1) % MusicLoop.NAMES.length);
            a.prefs.edit().putInt("yoga_music", music.mode).apply();
            mus.setText(MusicLoop.NAMES[music.mode]);
        }

        private void togglePause() {
            if (finished) return;
            paused = !paused;
            play.setText(paused ? "▶ Go" : "⏸ Pause");
            if (paused) {
                music.stop();
                a.speaker.say("Paused");
            } else music.start();
        }

        private void go(int i) {
            if (finished) return;
            idx = i;
            final int r = ++run;
            Step s = steps.get(i);
            prog.setText((i + 1) + " of " + steps.size() + "   ·   tap the circle to pause");
            story.setText(s.story);
            story.setVisibility(s.story.isEmpty() ? View.GONE : View.VISIBLE);
            emoji.setText(s.emoji);
            Ui.popIn(emoji, 0);
            name.setText(s.title);
            sanskrit.setText(s.sanskrit);
            sanskrit.setVisibility(s.sanskrit.isEmpty() ? View.GONE : View.VISIBLE);
            info.setText(s.info);
            info.setVisibility(s.info.isEmpty() ? View.GONE : View.VISIBLE);
            left = s.seconds;
            ring.set(left, s.seconds);
            a.speaker.say(s.say);
            // let the voice finish explaining before the count starts
            long wait = Math.max(1800, Math.min(7000, s.say.length() * 55L));
            a.later(wait, () -> tick(r));
        }

        private void tick(final int r) {
            if (r != run || finished) return;
            if (paused) {
                a.later(300, () -> tick(r));
                return;
            }
            left--;
            ring.set(left, steps.get(idx).seconds);
            if (left > 0 && left <= 3) a.speaker.say(String.valueOf(left));
            if (left <= 0) {
                a.speaker.good();
                next(true);
                return;
            }
            a.later(1000, () -> tick(r));
        }

        private void next(boolean held) {
            if (finished) return;
            if (held) done.add(steps.get(idx));
            if (idx + 1 < steps.size()) {
                final int r = ++run;
                a.later(held ? 900 : 100, () -> {
                    if (r == run) go(idx + 1);
                });
            } else finish();
        }

        private void finish() {
            finished = true;
            run++;
            music.stop();
            record(a, done);
            if (onDone != null && !done.isEmpty()) onDone.run();
            int stars = Math.max(1, done.size() / 3);
            a.addStars(stars);
            a.confetti();
            emoji.setText("🌟");
            name.setText("Well done!");
            story.setVisibility(View.GONE);
            sanskrit.setVisibility(View.GONE);
            info.setVisibility(View.VISIBLE);
            info.setText("You held " + done.size() + (done.size() == 1 ? " pose" : " poses") + " and won " + stars + (stars == 1 ? " star" : " stars") + ".\n🧘 "
                    + tried(a) + " of 40 poses tried.");
            prog.setText("Finished");
            play.setText("✔ Done");
            ring.set(0, 1);
            a.speaker.say("Well done! Namaste.");
        }
    }

    /** The count-down circle. */
    private static final class Ring extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private int left, total = 1;

        Ring(Context c) {
            super(c);
            p.setTextAlign(Paint.Align.CENTER);
            p.setFakeBoldText(true);
            setContentDescription("Timer. Tap to pause.");
        }

        void set(int left, int total) {
            this.left = Math.max(0, left);
            this.total = Math.max(1, total);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            float s = Math.min(getWidth(), getHeight()), w = s * 0.1f;
            r.set(w, w, s - w, s - w);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.WHITE);
            c.drawOval(r, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(w);
            p.setColor(0x33558B2F);
            c.drawOval(r, p);
            p.setColor(0xFFFFB300);
            c.drawArc(r, -90, 360f * left / total, false, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Ui.INK);
            p.setTextSize(s * 0.32f);
            c.drawText(String.valueOf(left), s / 2, s / 2 + s * 0.11f, p);
        }

        @Override
        public boolean performClick() {
            return super.performClick();
        }
    }

    /** Background music made from the music studio's sounds: calm flute, bells or a drum beat. */
    static final class MusicLoop {
        static final String[] NAMES = {"🔇 No music", "🎶 Calm flute", "🔔 Bells", "🥁 Drum beat"};
        private static final int[] TUNE = {0, 2, 4, 7, 5, 4, 2, 1, 0, 4, 5, 7, 4, 2, 1, 2};
        private final MusicStudio.Bank bank;
        private final Handler h = new Handler(Looper.getMainLooper());
        private final boolean sound;
        int mode;
        private int beat;
        private boolean on;
        private final Runnable loop = new Runnable() {
            @Override
            public void run() {
                if (!on || mode == 0) return;
                switch (mode) {
                    case 1:
                        if (beat % 2 == 0) bank.note(2, TUNE[(beat / 2) % TUNE.length], 0.22f);
                        break;
                    case 2:
                        bank.note(1, TUNE[beat % TUNE.length], 0.18f);
                        break;
                    default:
                        if (beat % 4 == 0) bank.drum(0, 0.55f);
                        if (beat % 4 == 2) bank.drum(1, 0.3f);
                        bank.drum(2, 0.15f);
                }
                beat++;
                h.postDelayed(this, mode == 3 ? 420 : 560);
            }
        };

        MusicLoop(MainActivity a, int mode) {
            this.bank = new MusicStudio.Bank(a);
            this.mode = Math.max(0, Math.min(NAMES.length - 1, mode));
            this.sound = a.speaker.on;
        }

        void set(int m) {
            mode = m;
            stop();
            start();
        }

        void start() {
            if (!sound || mode == 0) return;
            on = true;
            h.removeCallbacks(loop);
            h.postDelayed(loop, 300);
        }

        void stop() {
            on = false;
            h.removeCallbacks(loop);
        }

        void release() {
            stop();
            bank.release();
        }
    }

    // ---- games ----

    /** Roll the yoga dice for a surprise pose, then hold it. */
    private static final class Dice {
        private final MainActivity a;
        private TextView face, label;
        private int pose = -1;
        private boolean rolling;

        Dice(MainActivity a) {
            this.a = a;
        }

        View make() {
            LinearLayout page = WordPlay.page(a, "🎲 Yoga dice", COLOR);
            page.setGravity(Gravity.CENTER_HORIZONTAL);
            face = Ui.text(a, "🎲", 120, Ui.INK, false);
            face.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 36)));
            face.setPadding(Ui.dp(a, 30), Ui.dp(a, 20), Ui.dp(a, 30), Ui.dp(a, 20));
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(Ui.WRAP, Ui.WRAP);
            flp.topMargin = Ui.dp(a, 30);
            page.addView(face, flp);
            label = Ui.text(a, "Roll the dice for a surprise pose!", 24, Color.WHITE, true);
            label.setPadding(Ui.dp(a, 16), Ui.dp(a, 16), Ui.dp(a, 16), Ui.dp(a, 16));
            page.addView(label);
            page.addView(new View(a), Ui.lp(1, 0, 1));
            TextView roll = Ui.button(a, "🎲 Roll", 0xFFFFD54F, Ui.INK, this::roll);
            page.addView(roll, margins(a));
            TextView hold = Ui.button(a, "▶ Hold the pose", Color.WHITE, Ui.INK, () -> {
                if (pose < 0 || rolling) return;
                List<Step> one = new ArrayList<>();
                one.add(poseStep(pose, "", 1f));
                a.show(new Session(a, "🎲 " + POSES[pose][1], one, 1).make(), false, COLOR, MainActivity.LEARN);
            });
            LinearLayout.LayoutParams hlp = margins(a);
            hlp.bottomMargin = Ui.dp(a, 20);
            page.addView(hold, hlp);
            return page;
        }

        private void roll() {
            if (rolling) return;
            rolling = true;
            final int target = randomPose(a, Math.min(3, maxStars(a)), null);
            for (int k = 0; k < 10; k++) {
                final int kk = k;
                a.later(90L * k, () -> {
                    int p = kk == 9 ? target : a.rnd.nextInt(POSES.length);
                    face.setText(POSES[p][0]);
                    Ui.bounce(face);
                    if (kk == 9) {
                        pose = target;
                        rolling = false;
                        label.setText(POSES[target][1] + "\n" + starText(stars(target)));
                        a.speaker.say(POSES[target][1] + "!");
                    }
                });
            }
        }
    }

    private static LinearLayout.LayoutParams margins(MainActivity a) {
        LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
        lp.setMargins(Ui.dp(a, 20), Ui.dp(a, 8), Ui.dp(a, 20), 0);
        return lp;
    }

    /** Dance while the music plays; when it stops, freeze in the pose shown. */
    private static final class Freeze {
        private static final int ROUNDS = 6;
        private final MainActivity a;
        private final MusicLoop music;
        private int round, left, run;
        private TextView big, label;

        Freeze(MainActivity a) {
            this.a = a;
            this.music = new MusicLoop(a, 3);
        }

        View make() {
            LinearLayout page = WordPlay.page(a, "🧊 Pose freeze", COLOR);
            page.setGravity(Gravity.CENTER_HORIZONTAL);
            big = Ui.text(a, "💃", 120, Ui.INK, false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.WRAP, Ui.WRAP);
            lp.topMargin = Ui.dp(a, 40);
            page.addView(big, lp);
            label = Ui.text(a, "", 26, Color.WHITE, true);
            label.setPadding(Ui.dp(a, 16), Ui.dp(a, 20), Ui.dp(a, 16), 0);
            page.addView(label);
            a.onLeave(music::stop);
            page.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override
                public void onViewAttachedToWindow(View v) {
                }

                @Override
                public void onViewDetachedFromWindow(View v) {
                    run++;
                    music.release();
                }
            });
            page.post(this::dance);
            return page;
        }

        private void dance() {
            if (round >= ROUNDS) {
                music.stop();
                big.setText("🌟");
                label.setText("Great freezing!");
                a.speaker.say("Great freezing! You are a yoga star.");
                a.addStars(2);
                a.confetti();
                return;
            }
            final int r = ++run;
            big.setText(new String[]{"💃", "🕺", "🎶"}[round % 3]);
            label.setText("Dance! Wiggle! 🎵\nRound " + (round + 1) + " of " + ROUNDS);
            a.speaker.say("Dance!");
            music.start();
            a.later(4000 + a.rnd.nextInt(4000), () -> {
                if (r != run) return;
                music.stop();
                int p = randomPose(a, Math.min(3, maxStars(a)), null);
                big.setText(POSES[p][0]);
                Ui.bounce(big);
                label.setText("FREEZE!\n" + POSES[p][1]);
                a.speaker.say("Freeze! Be a " + POSES[p][1] + "!");
                left = 8;
                hold(r);
            });
        }

        private void hold(final int r) {
            a.later(1000, () -> {
                if (r != run) return;
                left--;
                if (left > 0 && left <= 3) a.speaker.say(String.valueOf(left));
                if (left <= 0) {
                    round++;
                    a.speaker.good();
                    dance();
                } else hold(r);
            });
        }
    }

    /** Simon says yoga: do the pose only when Simon says so. */
    private static WordPlay.Q simonQ(Random r, int n) {
        int p;
        do p = r.nextInt(POSES.length); while (stars(p) > 2);
        boolean simon = r.nextInt(3) != 0;
        WordPlay.Q q = new WordPlay.Q();
        q.visual = POSES[p][0];
        q.prompt = (simon ? "🗣️ Simon says: be a " : "Be a ") + POSES[p][1] + "!";
        q.say = (simon ? "Simon says, be a " : "Be a ") + POSES[p][1] + "!";
        String did = "✅ I did the pose", still = "✋ I stayed still";
        q.options = new String[]{did, still};
        q.answer = simon ? did : still;
        q.why = simon ? "Simon said it, so we do it!" : "Simon didn't say it, so we stay still!";
        return q;
    }

    /** Guess the pose from how it is done. */
    private static WordPlay.Q guessQ(Random r, int n) {
        List<Integer> pick = new ArrayList<>();
        while (pick.size() < 3) {
            int k = r.nextInt(POSES.length);
            if (!pick.contains(k)) pick.add(k);
        }
        int p = pick.get(0);
        WordPlay.Q q = new WordPlay.Q();
        q.prompt = POSES[p][6];
        q.say = "Which pose is this? " + POSES[p][6];
        q.answer = POSES[p][0] + " " + POSES[p][1];
        q.options = new String[]{q.answer, POSES[pick.get(1)][0] + " " + POSES[pick.get(1)][1], POSES[pick.get(2)][0] + " " + POSES[pick.get(2)][1]};
        q.why = "It's the " + POSES[p][1] + " pose, " + POSES[p][2] + ".";
        return q;
    }

    /** How long can you balance? Start, and tap when you wobble. */
    private static final class Balance {
        private static final String[] CHOICE = {"Tree", "Flamingo", "Aeroplane", "Dancer", "Eagle"};
        private final MainActivity a;
        private int pick;
        private long start;
        private boolean timing;
        private TextView time, best, go, poseText;
        private final Handler h = new Handler(Looper.getMainLooper());
        private final Runnable tick = new Runnable() {
            @Override
            public void run() {
                if (!timing) return;
                time.setText(String.format(java.util.Locale.ROOT, "%.1f s", (android.os.SystemClock.uptimeMillis() - start) / 1000f));
                h.postDelayed(this, 100);
            }
        };

        Balance(MainActivity a) {
            this.a = a;
        }

        View make() {
            LinearLayout page = WordPlay.page(a, "🦩 Balance timer", COLOR);
            LinearLayout chips = new LinearLayout(a);
            chips.setPadding(Ui.dp(a, 8), Ui.dp(a, 6), Ui.dp(a, 8), Ui.dp(a, 6));
            final List<TextView> cs = new ArrayList<>();
            for (int i = 0; i < CHOICE.length; i++) {
                final int k = i;
                int p = pose(CHOICE[i]);
                TextView c = Ui.text(a, POSES[p][0] + " " + CHOICE[i], 15, Ui.INK, true);
                c.setPadding(Ui.dp(a, 12), Ui.dp(a, 6), Ui.dp(a, 12), Ui.dp(a, 6));
                Ui.click(c, () -> {
                    if (timing) return;
                    pick = k;
                    for (int j = 0; j < cs.size(); j++) cs.get(j).setBackground(Ui.round(j == k ? 0xFFFFD54F : Color.WHITE, Ui.dp(a, 14)));
                    show();
                });
                c.setBackground(Ui.round(i == 0 ? 0xFFFFD54F : Color.WHITE, Ui.dp(a, 14)));
                cs.add(c);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.WRAP, Ui.WRAP);
                lp.setMargins(Ui.dp(a, 3), 0, Ui.dp(a, 3), 0);
                chips.addView(c, lp);
            }
            HorizontalScrollView hs = new HorizontalScrollView(a);
            hs.setHorizontalScrollBarEnabled(false);
            hs.addView(chips);
            page.addView(hs);
            poseText = Ui.text(a, "", 18, Color.WHITE, false);
            poseText.setPadding(Ui.dp(a, 16), Ui.dp(a, 10), Ui.dp(a, 16), 0);
            page.addView(poseText);
            time = Ui.text(a, "0.0 s", 64, Color.WHITE, true);
            page.addView(time, Ui.lp(Ui.MATCH, 0, 1));
            best = Ui.text(a, "", 18, 0xFFFFF59D, true);
            page.addView(best);
            go = Ui.button(a, "▶ Start", 0xFFFFD54F, Ui.INK, this::press);
            LinearLayout.LayoutParams glp = margins(a);
            glp.bottomMargin = Ui.dp(a, 20);
            page.addView(go, glp);
            a.onLeave(() -> {
                timing = false;
                h.removeCallbacks(tick);
            });
            page.post(this::show);
            return page;
        }

        private void show() {
            int p = pose(CHOICE[pick]);
            poseText.setText(POSES[p][0] + " " + POSES[p][1] + ": " + POSES[p][6]);
            float b = a.prefs.getFloat("yoga_best_" + p, 0);
            best.setText(b > 0 ? String.format(java.util.Locale.ROOT, "🏆 Best: %.1f s", b) : "No best time yet");
        }

        private void press() {
            int p = pose(CHOICE[pick]);
            if (!timing) {
                timing = true;
                start = android.os.SystemClock.uptimeMillis();
                go.setText("😵 I wobbled!");
                a.speaker.say("Go! Balance in " + POSES[p][1] + " pose.");
                h.post(tick);
            } else {
                timing = false;
                h.removeCallbacks(tick);
                float t = (android.os.SystemClock.uptimeMillis() - start) / 1000f;
                time.setText(String.format(java.util.Locale.ROOT, "%.1f s", t));
                go.setText("▶ Try again");
                float b = a.prefs.getFloat("yoga_best_" + p, 0);
                if (t > b) {
                    a.prefs.edit().putFloat("yoga_best_" + p, t).apply();
                    a.speaker.say("New best! " + Math.round(t) + " seconds!");
                    a.confetti();
                } else a.speaker.say(Math.round(t) + " seconds. Well balanced!");
                if (t >= 30) award(a, "balancer");
                List<Step> one = new ArrayList<>();
                one.add(poseStep(p, "", 1f));
                record(a, one);
                show();
            }
        }
    }

    /** Breathe in as the picture grows, out as it shrinks. */
    private static final class Breath {
        private static final String[][] SHAPES = {{"🎈", "Fill your balloon", "Let the air out"}, {"🌸", "Smell the flower", "Blow out softly"},
                {"⭐", "Breathe in, star grows", "Breathe out, star twinkles"}, {"🫧", "Blow up a bubble", "Let it float away"}};
        private static final int CYCLES = 6;
        private final MainActivity a;
        private int shape, cycle, run;
        private TextView pic, say, count;

        Breath(MainActivity a) {
            this.a = a;
        }

        View make() {
            LinearLayout page = WordPlay.page(a, "🌬️ Breathing buddy", COLOR);
            LinearLayout chips = new LinearLayout(a);
            chips.setGravity(Gravity.CENTER);
            chips.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 6));
            for (int i = 0; i < SHAPES.length; i++) {
                final int k = i;
                TextView c = Ui.circleButton(a, SHAPES[i][0], 26, () -> {
                    shape = k;
                    pic.setText(SHAPES[k][0]);
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(a, 56), Ui.dp(a, 56));
                lp.setMargins(Ui.dp(a, 6), 0, Ui.dp(a, 6), 0);
                chips.addView(c, lp);
            }
            page.addView(chips);
            pic = Ui.text(a, SHAPES[0][0], 110, Ui.INK, false);
            page.addView(pic, Ui.lp(Ui.MATCH, 0, 1));
            say = Ui.text(a, "Sit tall and get comfy.", 26, Color.WHITE, true);
            page.addView(say);
            count = Ui.text(a, "", 16, 0xFFDCEDC8, false);
            page.addView(count);
            TextView start = Ui.button(a, "▶ Start breathing", 0xFFFFD54F, Ui.INK, () -> {
                cycle = 0;
                breathe(++run);
            });
            LinearLayout.LayoutParams slp = margins(a);
            slp.bottomMargin = Ui.dp(a, 20);
            page.addView(start, slp);
            return page;
        }

        private void breathe(final int r) {
            if (r != run) return;
            if (cycle >= CYCLES) {
                say.setText("Lovely calm breathing! 🌟");
                a.speaker.say("Lovely calm breathing.");
                int n = a.prefs.getInt("yoga_breath", 0) + 1;
                a.prefs.edit().putInt("yoga_breath", n).apply();
                a.addStars(1);
                if (n >= 3) award(a, "breath");
                return;
            }
            count.setText("Breath " + (cycle + 1) + " of " + CYCLES);
            say.setText(SHAPES[shape][1] + "…\nbreathe in");
            a.speaker.say("Breathe in");
            pic.animate().scaleX(1.6f).scaleY(1.6f).setDuration(4000).start();
            a.later(4500, () -> {
                if (r != run) return;
                say.setText(SHAPES[shape][2] + "…\nbreathe out");
                a.speaker.say("Breathe out");
                pic.animate().scaleX(0.8f).scaleY(0.8f).setDuration(4000).start();
                a.later(4800, () -> {
                    cycle++;
                    breathe(r);
                });
            });
        }
    }
}
