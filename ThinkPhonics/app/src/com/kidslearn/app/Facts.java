package com.kidslearn.app;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Fact explorer: a small knowledge base of true, simple facts (animals, space, the body, plants, India, Earth & weather),
 * read as cards and tested with a quiz. Each fact: picture, title, fact, question, right answer, two wrong answers.
 */
final class Facts {
    static final int COLOR = 0xFF2E7D32;

    static final String[] TOPICS = {"🐾 Animals", "🌌 Space", "🫀 My body", "🌱 Plants", "🇮🇳 India", "🌦️ Earth & weather"};

    static final String[][][] FACTS = {
            {
                    {"🐘", "Elephants", "An elephant's trunk is its nose and top lip together. It can pick up a peanut or spray water.",
                            "What does an elephant use to smell and drink?", "its trunk", "its tail", "its ears"},
                    {"🦒", "Giraffes", "The giraffe is the tallest animal. Its long neck helps it eat leaves high up in trees.",
                            "Which is the tallest animal?", "giraffe", "horse", "dog"},
                    {"🐙", "Octopus", "An octopus has eight arms and three hearts.", "How many arms does an octopus have?", "8", "6", "10"},
                    {"🐝", "Bees", "Bees make honey from the nectar of flowers. They also help plants make fruit.",
                            "What do bees make?", "honey", "milk", "paper"},
                    {"🐪", "Camels", "Camels live in deserts. A camel's hump stores fat, which gives it energy when food is hard to find.",
                            "What is stored in a camel's hump?", "fat", "sand", "stones"},
                    {"🐆", "Cheetahs", "The cheetah is the fastest runner on land.", "Which animal is the fastest runner on land?",
                            "cheetah", "tortoise", "cow"},
                    {"🦉", "Owls", "Most owls hunt at night. They can turn their heads very far to look behind them.",
                            "When do most owls hunt?", "at night", "at lunch time", "only on Sunday"},
                    {"🐋", "Blue whales", "The blue whale is the biggest animal that has ever lived, bigger than any dinosaur.",
                            "Which is the biggest animal that ever lived?", "blue whale", "elephant", "giraffe"},
                    {"🐧", "Penguins", "Penguins are birds that cannot fly, but they are very good swimmers.",
                            "What are penguins good at?", "swimming", "flying high", "climbing trees"}},
            {
                    {"☀️", "The Sun", "The Sun is a star. It is so far away that its light takes about 8 minutes to reach us.",
                            "What is the Sun?", "a star", "a planet", "a moon"},
                    {"🌍", "Earth", "Earth is the planet we live on. It goes around the Sun once every year.",
                            "How long does Earth take to go around the Sun?", "one year", "one day", "one hour"},
                    {"🌙", "The Moon", "The Moon goes around the Earth. It shines because sunlight bounces off it.",
                            "Why does the Moon shine?", "sunlight bounces off it", "it is on fire", "it has lamps"},
                    {"🪐", "Saturn", "Saturn has beautiful rings made of ice and rock.", "Which planet has big rings?", "Saturn", "Mars", "Earth"},
                    {"🔴", "Mars", "Mars is called the red planet because its dust is red.", "Which planet is called the red planet?",
                            "Mars", "Venus", "Neptune"},
                    {"🪐", "Eight planets", "Eight planets go around the Sun. Mercury is the closest to the Sun.",
                            "Which planet is closest to the Sun?", "Mercury", "Earth", "Saturn"},
                    {"🧑‍🚀", "Astronauts", "There is no air to breathe in space, so astronauts wear space suits.",
                            "Why do astronauts wear space suits?", "there is no air in space", "it is raining", "to look smart"},
                    {"🚀", "Chandrayaan-3", "In 2023, India's Chandrayaan-3 landed near the Moon's south pole. It was the first mission to land there.",
                            "Which country first landed near the Moon's south pole?", "India", "France", "Brazil"}},
            {
                    {"🫀", "Heart", "Your heart is a muscle about the size of your fist. It pumps blood all around your body.",
                            "What does your heart pump?", "blood", "air", "food"},
                    {"🫁", "Lungs", "Your lungs fill with air when you breathe in. They take in the oxygen your body needs.",
                            "What do your lungs fill with?", "air", "water", "sand"},
                    {"🦴", "Bones", "A grown-up has 206 bones. Babies have more, and some join together as they grow.",
                            "How many bones does a grown-up have?", "206", "20", "1,000"},
                    {"🧠", "Brain", "Your brain is the boss of your body. It helps you think, move and remember.",
                            "Which part of your body helps you think?", "brain", "knee", "elbow"},
                    {"🦷", "Teeth", "Children have 20 milk teeth. They fall out and grown-up teeth grow in their place.",
                            "How many milk teeth do children have?", "20", "5", "100"},
                    {"👅", "Tongue", "Your tongue helps you taste sweet, salty, sour and bitter food.", "What helps you taste food?",
                            "tongue", "hair", "nails"},
                    {"🧼", "Clean hands", "Washing your hands with soap for 20 seconds washes away germs that can make you ill.",
                            "How long should you wash your hands with soap?", "20 seconds", "1 second", "1 hour"},
                    {"😴", "Sleep", "Children need about 9 to 12 hours of sleep every night to grow and learn.",
                            "How much sleep do children need?", "9 to 12 hours", "2 hours", "20 hours"}},
            {
                    {"🌱", "Seeds", "A seed needs water, air and warmth to start growing.", "What does a seed need to grow?",
                            "water, air and warmth", "only sand", "ice and darkness"},
                    {"🍃", "Leaves make food", "Leaves use sunlight, water and air to make food for the plant.",
                            "What do leaves use to make food?", "sunlight", "moonlight", "music"},
                    {"🌳", "Roots", "Roots hold the plant in the soil and drink up water.", "Which part of a plant drinks water from the soil?",
                            "roots", "flowers", "fruit"},
                    {"🌸", "Flowers", "Flowers make seeds. Bees and butterflies carry pollen from flower to flower.",
                            "Who carries pollen from flower to flower?", "bees and butterflies", "fish", "stones"},
                    {"🌲", "Trees give oxygen", "Trees give out oxygen, the gas we breathe in.", "Which gas do trees give out?",
                            "oxygen", "smoke", "steam"},
                    {"🎋", "Bamboo", "Bamboo is a kind of grass. Some bamboo can grow almost a metre in one day.",
                            "Bamboo is a kind of…", "grass", "rock", "fish"},
                    {"🌵", "Cactus", "A cactus stores water in its thick stem, so it can live in dry deserts.",
                            "Where does a cactus keep water?", "in its thick stem", "in its flowers", "under a stone"},
                    {"🪷", "Lotus", "The lotus is India's national flower. It grows in ponds.", "What is India's national flower?",
                            "lotus", "rose", "sunflower"}},
            {
                    {"🇮🇳", "Our flag", "India's flag has saffron, white and green stripes. In the middle is a blue wheel with 24 spokes, the Ashoka Chakra.",
                            "What is in the middle of India's flag?", "a blue wheel", "a star", "a moon"},
                    {"🐯", "National animal", "The tiger is India's national animal.", "What is India's national animal?", "tiger", "lion", "camel"},
                    {"🦚", "National bird", "The peacock is India's national bird.", "What is India's national bird?", "peacock", "crow", "parrot"},
                    {"🏔️", "Himalayas", "The highest mountain in the world, Mount Everest, is in the Himalayas.",
                            "Where is Mount Everest?", "in the Himalayas", "in the sea", "in a desert"},
                    {"🏞️", "River Ganga", "The Ganga is one of India's longest rivers. It starts high up in the Himalayas.",
                            "Where does the Ganga start?", "in the Himalayas", "in a well", "in the sea"},
                    {"🗺️", "Karnataka", "India has 28 states. Karnataka is one of them, and its capital is Bengaluru.",
                            "What is the capital of Karnataka?", "Bengaluru", "Mumbai", "Kolkata"},
                    {"🏛️", "New Delhi", "New Delhi is the capital city of India.", "What is the capital of India?", "New Delhi", "Goa", "Mysuru"},
                    {"🕌", "Taj Mahal", "The Taj Mahal in Agra is made of white marble. Emperor Shah Jahan built it.",
                            "What is the Taj Mahal made of?", "white marble", "wood", "ice"},
                    {"🗣️", "Many languages", "People in India speak many languages, like Kannada, Hindi, Tamil, Telugu, Marathi and Bengali.",
                            "Which of these is a language of India?", "Kannada", "Spanish", "French"}},
            {
                    {"🌈", "Rainbows", "A rainbow appears when sunlight shines through raindrops. It has seven colours.",
                            "What makes a rainbow?", "sunlight and raindrops", "smoke", "sand"},
                    {"☁️", "Clouds", "Clouds are made of tiny drops of water or bits of ice floating in the air.",
                            "What are clouds made of?", "tiny drops of water", "cotton", "smoke"},
                    {"🌧️", "Rain", "The Sun warms water so it rises into the air, makes clouds, and falls again as rain.",
                            "What falls from rain clouds?", "water", "sand", "leaves"},
                    {"⚡", "Lightning", "Lightning is a giant spark of electricity. Thunder is the sound it makes.",
                            "What is thunder?", "the sound of lightning", "a giant drum", "an animal"},
                    {"🌋", "Volcanoes", "A volcano is a mountain that can let out hot melted rock called lava.",
                            "What comes out of a volcano?", "lava", "ice cream", "snow"},
                    {"🌊", "Oceans", "Oceans cover most of the Earth. Sea water is salty.", "What does sea water taste like?",
                            "salty", "sweet", "like milk"},
                    {"🌅", "Sunrise", "The Sun rises in the east and sets in the west.", "Where does the Sun rise?", "in the east", "in the west",
                            "in the north"},
                    {"🧊", "Ice", "Water turns into ice when it gets very cold, at 0 degrees Celsius.",
                            "What does water turn into when it is very cold?", "ice", "steam", "sand"}}};

    private Facts() {
    }

    static Runnable open(final MainActivity a) {
        String[] labels = new String[TOPICS.length + 2];
        Runnable[] go = new Runnable[TOPICS.length + 2];
        labels[0] = "🎲  Fact of the day";
        go[0] = () -> {
            int day = MainActivity.today();
            List<String[]> all = new ArrayList<>();
            for (String[][] t : FACTS) for (String[] f : t) all.add(f);
            String[] f = all.get(Math.abs(day) % all.size());
            List<Item> one = new ArrayList<>();
            one.add(card(f, 0));
            CardScreen.open(a, one, "Fact of the day", COLOR).run();
        };
        for (int i = 0; i < TOPICS.length; i++) {
            final int t = i;
            labels[i + 1] = TOPICS[i];
            go[i + 1] = HomeScreen.menu(a, TOPICS[i], COLOR,
                    new String[]{"📖  Read the facts", "🏆  Fact quiz"},
                    new Runnable[]{CardScreen.open(a, cards(t), name(t), COLOR), quiz(a, t)});
        }
        labels[TOPICS.length + 1] = "🏆  Big quiz · all topics";
        go[TOPICS.length + 1] = quiz(a, -1);
        return HomeScreen.menu(a, "🌍 Fact explorer", COLOR, labels, go);
    }

    private static String name(int t) {
        return TOPICS[t].substring(TOPICS[t].indexOf(' ') + 1);
    }

    private static Item card(String[] f, int i) {
        Item it = new Item(null, f[0], f[1], f[2], f[1] + ". " + f[2], Data.BRIGHT[i % Data.BRIGHT.length]);
        it.note = "did you know?";
        return it;
    }

    private static List<Item> cards(int t) {
        List<Item> out = new ArrayList<>();
        for (int i = 0; i < FACTS[t].length; i++) out.add(card(FACTS[t][i], i));
        return out;
    }

    private static Runnable quiz(final MainActivity a, final int topic) {
        final String title = topic < 0 ? "Big fact quiz" : name(topic) + " quiz";
        return () -> {
            final List<String[]> pool = new ArrayList<>();
            if (topic < 0) for (String[][] t : FACTS) for (String[] f : t) pool.add(f);
            else for (String[] f : FACTS[topic]) pool.add(f);
            java.util.Collections.shuffle(pool, a.rnd);
            final int rounds = Math.min(topic < 0 ? 10 : 8, pool.size());
            WordPlay.Maker maker = (Random rnd, int n) -> {
                String[] f = pool.get(n % pool.size());
                WordPlay.Q q = new WordPlay.Q();
                q.visual = f[0];
                q.prompt = f[3];
                q.say = f[3];
                q.answer = f[4];
                q.options = new String[]{f[4], f[5], f[6]};
                q.why = f[2];
                return q;
            };
            a.show(new WordPlay.Choice(a, title, COLOR, rounds, maker).make(), false, COLOR, MainActivity.QUIZ);
        };
    }
}
