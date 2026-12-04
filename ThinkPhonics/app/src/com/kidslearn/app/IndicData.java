package com.kidslearn.app;

import java.util.ArrayList;
import java.util.List;

/** Kannada and Hindi extras: gunitakshara / barakhadi, compound letters, vocabulary themes and everyday sentences. */
final class IndicData {
    private IndicData() {
    }

    // ---- vowel signs (matras) added to a consonant ----

    static final String[] KN_SIGNS = {"", "ಾ", "ಿ", "ೀ", "ು", "ೂ", "ೃ", "ೆ", "ೇ", "ೈ", "ೊ", "ೋ", "ೌ", "ಂ", "ಃ"};
    static final String[] KN_SOUNDS = {"a", "aa", "i", "ee", "u", "oo", "ru", "e", "ae", "ai", "o", "oa", "au", "am", "aha"};
    static final String[] HI_SIGNS = {"", "ा", "ि", "ी", "ु", "ू", "ृ", "े", "ै", "ो", "ौ", "ं", "ः"};
    static final String[] HI_SOUNDS = {"a", "aa", "i", "ee", "u", "oo", "ri", "e", "ai", "o", "au", "an", "ah"};

    static String[] signs(String lang) {
        return lang.equals("kn") ? KN_SIGNS : HI_SIGNS;
    }

    static String[] sounds(String lang) {
        return lang.equals("kn") ? KN_SOUNDS : HI_SOUNDS;
    }

    static String[][] consonants(String lang) {
        return lang.equals("kn") ? Data.KN_C : Data.HI_C;
    }

    /** "ka" → "k", "ksha" → "ksh". */
    static String base(String sound) {
        return sound.endsWith("a") ? sound.substring(0, sound.length() - 1) : sound;
    }

    /** {syllable, sound} for one consonant with every vowel sign, e.g. ಕ ಕಾ ಕಿ … */
    static String[][] row(String lang, int consonant) {
        String[] c = consonants(lang)[consonant];
        String[] sg = signs(lang), sd = sounds(lang);
        String[][] out = new String[sg.length][];
        for (int i = 0; i < sg.length; i++) out[i] = new String[]{c[0] + sg[i], base(c[1]) + sd[i]};
        return out;
    }

    // ---- compound letters: compound, example word, word in English letters, meaning, picture ----

    static final String[][] KN_COMPOUND = {
            {"ಕ್ಕ", "ಅಕ್ಕ", "akka", "elder sister", "👧"}, {"ಮ್ಮ", "ಅಮ್ಮ", "amma", "mother", "👩"},
            {"ಣ್ಣ", "ಅಣ್ಣ", "aNNa", "elder brother", "👦"}, {"ಲ್ಲ", "ಹಲ್ಲು", "hallu", "tooth", "🦷"},
            {"ತ್ತ", "ಹತ್ತು", "hattu", "ten", "🔟"}, {"ಪ್ಪ", "ಕಪ್ಪೆ", "kappe", "frog", "🐸"},
            {"ಸ್ತ", "ಪುಸ್ತಕ", "pustaka", "book", "📕"}, {"ಪ್ರ", "ಪ್ರಾಣಿ", "praaNi", "animal", "🐾"},
            {"ಗ್ರ", "ಗ್ರಾಮ", "graama", "village", "🏘️"}, {"ಕ್ಷ", "ಪಕ್ಷಿ", "pakshi", "bird", "🐦"},
            {"ಡ್ಡ", "ದೊಡ್ಡ", "dodda", "big", "🐘"}, {"ಟ್ಟ", "ತಟ್ಟೆ", "tatte", "plate", "🍽️"},
            {"ನ್ನ", "ಅನ್ನ", "anna", "cooked rice", "🍚"}, {"ಜ್ಞ", "ಜ್ಞಾನ", "jnaana", "knowledge", "🎓"}};

    static final String[][] HI_COMPOUND = {
            {"च्च", "बच्चा", "bachcha", "child", "👶"}, {"ल्ल", "बिल्ली", "billi", "cat", "🐱"},
            {"ट्ट", "मिट्टी", "mitti", "soil", "🪴"}, {"स्त", "बस्ता", "basta", "school bag", "🎒"},
            {"त्र", "पत्र", "patra", "letter", "✉️"}, {"क्ष", "कक्षा", "kaksha", "class", "🏫"},
            {"ज्ञ", "ज्ञान", "gyaan", "knowledge", "🎓"}, {"प्र", "प्रकाश", "prakaash", "light", "💡"},
            {"क्क", "पक्का", "pakka", "ripe, firm", "🥭"}, {"म्म", "अम्मा", "amma", "mother", "👩"},
            {"न्न", "गन्ना", "ganna", "sugarcane", "🎋"}, {"श्र", "श्रम", "shram", "hard work", "💪"}};

    /** "ಕ್ಕ" → "ಕ್ + ಕ": the half letter and the full letter. */
    static String breakdown(String compound) {
        char virama = compound.indexOf('್') >= 0 ? '್' : '्';
        int v = compound.indexOf(virama);
        return v < 0 ? compound : compound.substring(0, v + 1) + "  +  " + compound.substring(v + 1);
    }

    // ---- vocabulary themes: word, English letters, meaning, picture ----

    static final String[] THEMES = {"👪 Family", "🧍 Body", "🎨 Colours", "🍛 Food", "🐾 Animals", "🥭 Fruits & vegetables",
            "🏠 Home", "🌳 Nature", "🚌 Transport", "👕 Clothes", "🏃 Action words", "🏫 Places", "📅 Days of the week", "↔️ Opposites",
            "😊 Feelings", "🌦️ Weather", "🐦 Birds", "🎉 Festivals", "🍳 Kitchen"};

    static final String[][][] KN_VOCAB = {
            {{"ಅಮ್ಮ", "amma", "mother", "👩"}, {"ಅಪ್ಪ", "appa", "father", "👨"}, {"ಅಜ್ಜ", "ajja", "grandfather", "👴"},
                    {"ಅಜ್ಜಿ", "ajji", "grandmother", "👵"}, {"ಅಣ್ಣ", "aNNa", "elder brother", "👦"}, {"ಅಕ್ಕ", "akka", "elder sister", "👧"},
                    {"ತಮ್ಮ", "tamma", "younger brother", "🧒"}, {"ತಂಗಿ", "tangi", "younger sister", "👧"}},
            {{"ತಲೆ", "tale", "head", "🧑"}, {"ಕಣ್ಣು", "kaNNu", "eye", "👁️"}, {"ಕಿವಿ", "kivi", "ear", "👂"}, {"ಮೂಗು", "moogu", "nose", "👃"},
                    {"ಬಾಯಿ", "baayi", "mouth", "👄"}, {"ಕೈ", "kai", "hand", "✋"}, {"ಕಾಲು", "kaalu", "leg", "🦵"}, {"ಹಲ್ಲು", "hallu", "tooth", "🦷"}},
            {{"ಕೆಂಪು", "kempu", "red", "🔴"}, {"ಹಸಿರು", "hasiru", "green", "🟢"}, {"ನೀಲಿ", "neeli", "blue", "🔵"},
                    {"ಹಳದಿ", "haLadi", "yellow", "🟡"}, {"ಬಿಳಿ", "biLi", "white", "⚪"}, {"ಕಪ್ಪು", "kappu", "black", "⚫"},
                    {"ಕಿತ್ತಳೆ", "kittaLe", "orange", "🟠"}, {"ನೇರಳೆ", "neraLe", "purple", "🟣"}},
            {{"ಅನ್ನ", "anna", "cooked rice", "🍚"}, {"ಹಾಲು", "haalu", "milk", "🥛"}, {"ನೀರು", "neeru", "water", "💧"},
                    {"ಹಣ್ಣು", "haNNu", "fruit", "🍎"}, {"ಮೊಸರು", "mosaru", "curd", "🥣"}, {"ರೊಟ್ಟಿ", "rotti", "flatbread", "🫓"},
                    {"ದೋಸೆ", "dose", "dosa", "🥞"}, {"ಸಕ್ಕರೆ", "sakkare", "sugar", "🍬"}},
            {{"ನಾಯಿ", "naayi", "dog", "🐶"}, {"ಬೆಕ್ಕು", "bekku", "cat", "🐱"}, {"ಹಸು", "hasu", "cow", "🐄"}, {"ಆನೆ", "aane", "elephant", "🐘"},
                    {"ಕುದುರೆ", "kudure", "horse", "🐴"}, {"ಕೋತಿ", "koti", "monkey", "🐒"}, {"ಹುಲಿ", "huli", "tiger", "🐯"},
                    {"ಸಿಂಹ", "simha", "lion", "🦁"}, {"ಮೀನು", "meenu", "fish", "🐟"}, {"ಹಕ್ಕಿ", "hakki", "bird", "🐦"}},
            {{"ಮಾವಿನ ಹಣ್ಣು", "maavina haNNu", "mango", "🥭"}, {"ಬಾಳೆಹಣ್ಣು", "baaLehaNNu", "banana", "🍌"}, {"ಸೇಬು", "sebu", "apple", "🍎"},
                    {"ದ್ರಾಕ್ಷಿ", "draakshi", "grapes", "🍇"}, {"ಕಿತ್ತಳೆ ಹಣ್ಣು", "kittaLe haNNu", "orange", "🍊"}, {"ಟೊಮೆಟೊ", "Tomato", "tomato", "🍅"},
                    {"ಆಲೂಗಡ್ಡೆ", "aaloogaDDe", "potato", "🥔"}, {"ಗಜ್ಜರಿ", "gajjari", "carrot", "🥕"}, {"ಈರುಳ್ಳಿ", "eeruLLi", "onion", "🧅"},
                    {"ತೆಂಗಿನಕಾಯಿ", "tenginakaayi", "coconut", "🥥"}},
            {{"ಮನೆ", "mane", "house", "🏠"}, {"ಬಾಗಿಲು", "baagilu", "door", "🚪"}, {"ಕಿಟಕಿ", "kiTaki", "window", "🪟"},
                    {"ಕುರ್ಚಿ", "kurchi", "chair", "🪑"}, {"ಹಾಸಿಗೆ", "haasige", "bed", "🛏️"}, {"ದೀಪ", "deepa", "lamp", "🪔"},
                    {"ಗಡಿಯಾರ", "gaDiyaara", "clock", "⏰"}, {"ಪುಸ್ತಕ", "pustaka", "book", "📕"}, {"ಕನ್ನಡಿ", "kannaDi", "mirror", "🪞"},
                    {"ಚಮಚ", "chamacha", "spoon", "🥄"}},
            {{"ಸೂರ್ಯ", "soorya", "sun", "☀️"}, {"ಚಂದ್ರ", "chandra", "moon", "🌙"}, {"ನಕ್ಷತ್ರ", "nakshatra", "star", "⭐"},
                    {"ಮರ", "mara", "tree", "🌳"}, {"ಹೂವು", "hoovu", "flower", "🌸"}, {"ಮಳೆ", "maLe", "rain", "🌧️"},
                    {"ಮೋಡ", "moDa", "cloud", "☁️"}, {"ನದಿ", "nadi", "river", "🏞️"}, {"ಬೆಟ್ಟ", "beTTa", "hill", "⛰️"}, {"ಸಮುದ್ರ", "samudra", "sea", "🌊"}},
            {{"ಬಸ್ಸು", "bassu", "bus", "🚌"}, {"ರೈಲು", "railu", "train", "🚆"}, {"ವಿಮಾನ", "vimaana", "aeroplane", "✈️"},
                    {"ದೋಣಿ", "doNi", "boat", "⛵"}, {"ಕಾರು", "kaaru", "car", "🚗"}, {"ಸೈಕಲ್", "saikal", "bicycle", "🚲"},
                    {"ಆಟೋ", "aaTo", "auto-rickshaw", "🛺"}, {"ಹಡಗು", "haDagu", "ship", "🚢"}},
            {{"ಅಂಗಿ", "angi", "shirt", "👕"}, {"ಚಡ್ಡಿ", "chaDDi", "shorts", "🩳"}, {"ಸೀರೆ", "seere", "saree", "🥻"},
                    {"ಟೋಪಿ", "Topi", "cap", "🧢"}, {"ಚಪ್ಪಲಿ", "chappali", "sandals", "🩴"}, {"ಕಾಲುಚೀಲ", "kaalucheela", "socks", "🧦"},
                    {"ಕೊಡೆ", "koDe", "umbrella", "☂️"}, {"ಕನ್ನಡಕ", "kannaDaka", "spectacles", "👓"}},
            {{"ಓಡು", "ooDu", "run", "🏃"}, {"ತಿನ್ನು", "tinnu", "eat", "🍽️"}, {"ಕುಡಿ", "kuDi", "drink", "🥤"}, {"ಮಲಗು", "malagu", "sleep", "😴"},
                    {"ಓದು", "oodu", "read", "📖"}, {"ಬರೆ", "bare", "write", "✍️"}, {"ಆಡು", "aaDu", "play", "⚽"}, {"ನಗು", "nagu", "laugh", "😂"},
                    {"ಹಾಡು", "haaDu", "sing", "🎤"}, {"ಕುಣಿ", "kuNi", "dance", "💃"}},
            {{"ಶಾಲೆ", "shaale", "school", "🏫"}, {"ಆಸ್ಪತ್ರೆ", "aaspatre", "hospital", "🏥"}, {"ಅಂಗಡಿ", "angaDi", "shop", "🏪"},
                    {"ದೇವಸ್ಥಾನ", "devasthaana", "temple", "🛕"}, {"ಉದ್ಯಾನ", "udyaana", "park", "🌳"}, {"ಮಾರುಕಟ್ಟೆ", "maarukaTTe", "market", "🛒"},
                    {"ಬ್ಯಾಂಕ್", "byaank", "bank", "🏦"}, {"ಅಂಚೆ ಕಚೇರಿ", "anche kacheri", "post office", "🏤"}},
            {{"ಭಾನುವಾರ", "bhaanuvaara", "Sunday", "☀️"}, {"ಸೋಮವಾರ", "somavaara", "Monday", "🌙"}, {"ಮಂಗಳವಾರ", "mangaLavaara", "Tuesday", "🔴"},
                    {"ಬುಧವಾರ", "budhavaara", "Wednesday", "🟢"}, {"ಗುರುವಾರ", "guruvaara", "Thursday", "🟡"}, {"ಶುಕ್ರವಾರ", "shukravaara", "Friday", "⚪"},
                    {"ಶನಿವಾರ", "shanivaara", "Saturday", "🪐"}},
            {{"ದೊಡ್ಡ", "doDDa", "big", "🐘"}, {"ಸಣ್ಣ", "saNNa", "small", "🐭"}, {"ಬಿಸಿ", "bisi", "hot", "🔥"}, {"ತಣ್ಣಗೆ", "taNNage", "cold", "🧊"},
                    {"ಮೇಲೆ", "mele", "up", "⬆️"}, {"ಕೆಳಗೆ", "keLage", "down", "⬇️"}, {"ಒಳಗೆ", "oLage", "inside", "📥"}, {"ಹೊರಗೆ", "horage", "outside", "📤"},
                    {"ಹಗಲು", "hagalu", "day", "🌞"}, {"ರಾತ್ರಿ", "raatri", "night", "🌃"}},
            {{"ಸಂತೋಷ", "santosha", "happy", "😊"}, {"ದುಃಖ", "duhkha", "sad", "😢"}, {"ಕೋಪ", "kopa", "angry", "😠"}, {"ಭಯ", "bhaya", "afraid", "😨"},
                    {"ಆಶ್ಚರ್ಯ", "aashcharya", "surprised", "😮"}, {"ಪ್ರೀತಿ", "preeti", "love", "❤️"}, {"ಸುಸ್ತು", "sustu", "tired", "😩"}, {"ನಗು", "nagu", "laugh", "😂"}},
            {{"ಮಳೆ", "maLe", "rain", "🌧️"}, {"ಬಿಸಿಲು", "bisilu", "sunshine", "☀️"}, {"ಗಾಳಿ", "gaaLi", "wind", "🌬️"}, {"ಮೋಡ", "moDa", "cloud", "☁️"},
                    {"ಚಳಿ", "chaLi", "cold weather", "🥶"}, {"ಗುಡುಗು", "guDugu", "thunder", "⛈️"}, {"ಮಿಂಚು", "minchu", "lightning", "⚡"}, {"ಕಾಮನಬಿಲ್ಲು", "kaamanabillu", "rainbow", "🌈"}},
            {{"ಹಕ್ಕಿ", "hakki", "bird", "🐦"}, {"ಕಾಗೆ", "kaage", "crow", "🐦"}, {"ಗಿಳಿ", "giLi", "parrot", "🦜"}, {"ನವಿಲು", "navilu", "peacock", "🦚"},
                    {"ಪಾರಿವಾಳ", "paarivaaLa", "pigeon", "🕊️"}, {"ಗೂಬೆ", "goobe", "owl", "🦉"}, {"ಬಾತುಕೋಳಿ", "baatukoLi", "duck", "🦆"}, {"ಹದ್ದು", "haddu", "eagle", "🦅"}},
            {{"ಹಬ್ಬ", "habba", "festival", "🎉"}, {"ದೀಪಾವಳಿ", "deepaavaLi", "Diwali", "🪔"}, {"ಯುಗಾದಿ", "yugaadi", "Ugadi", "🌿"}, {"ಸಂಕ್ರಾಂತಿ", "sankraanti", "Sankranti", "🪁"},
                    {"ದಸರಾ", "dasaraa", "Dasara", "🏹"}, {"ಹುಟ್ಟುಹಬ್ಬ", "huTTuhabba", "birthday", "🎂"}, {"ಉಡುಗೊರೆ", "uDugore", "gift", "🎁"}, {"ಸಿಹಿ", "sihi", "sweet", "🍬"}},
            {{"ತಟ್ಟೆ", "taTTe", "plate", "🍽️"}, {"ಚಮಚ", "chamacha", "spoon", "🥄"}, {"ಲೋಟ", "loTa", "glass", "🥛"}, {"ಚಾಕು", "chaaku", "knife", "🔪"},
                    {"ಒಲೆ", "ole", "stove", "🔥"}, {"ಪಾತ್ರೆ", "paatre", "pot", "🍲"}, {"ಉಪ್ಪು", "uppu", "salt", "🧂"}, {"ಅಕ್ಕಿ", "akki", "rice", "🍚"}}};

    static final String[][][] HI_VOCAB = {
            {{"माँ", "maa", "mother", "👩"}, {"पिता", "pita", "father", "👨"}, {"दादा", "daada", "grandfather", "👴"},
                    {"दादी", "daadi", "grandmother", "👵"}, {"भाई", "bhai", "brother", "👦"}, {"बहन", "behen", "sister", "👧"},
                    {"चाचा", "chaacha", "uncle", "🧔"}, {"बच्चा", "bachcha", "child", "👶"}},
            {{"सिर", "sir", "head", "🧑"}, {"आँख", "aankh", "eye", "👁️"}, {"कान", "kaan", "ear", "👂"}, {"नाक", "naak", "nose", "👃"},
                    {"मुँह", "munh", "mouth", "👄"}, {"हाथ", "haath", "hand", "✋"}, {"पैर", "pair", "foot", "🦶"}, {"दाँत", "daant", "tooth", "🦷"}},
            {{"लाल", "laal", "red", "🔴"}, {"हरा", "hara", "green", "🟢"}, {"नीला", "neela", "blue", "🔵"}, {"पीला", "peela", "yellow", "🟡"},
                    {"सफ़ेद", "safed", "white", "⚪"}, {"काला", "kaala", "black", "⚫"}, {"नारंगी", "naarangi", "orange", "🟠"},
                    {"बैंगनी", "baingani", "purple", "🟣"}},
            {{"चावल", "chaawal", "rice", "🍚"}, {"दूध", "doodh", "milk", "🥛"}, {"पानी", "paani", "water", "💧"}, {"फल", "phal", "fruit", "🍎"},
                    {"दही", "dahi", "curd", "🥣"}, {"रोटी", "roti", "flatbread", "🫓"}, {"दाल", "daal", "lentils", "🍲"},
                    {"चीनी", "cheeni", "sugar", "🍬"}},
            {{"कुत्ता", "kutta", "dog", "🐶"}, {"बिल्ली", "billi", "cat", "🐱"}, {"गाय", "gaay", "cow", "🐄"}, {"हाथी", "haathi", "elephant", "🐘"},
                    {"घोड़ा", "ghoda", "horse", "🐴"}, {"बंदर", "bandar", "monkey", "🐒"}, {"बाघ", "baagh", "tiger", "🐯"}, {"शेर", "sher", "lion", "🦁"},
                    {"मछली", "machhli", "fish", "🐟"}, {"चिड़िया", "chidiya", "bird", "🐦"}},
            {{"आम", "aam", "mango", "🥭"}, {"केला", "kela", "banana", "🍌"}, {"सेब", "seb", "apple", "🍎"}, {"अंगूर", "angoor", "grapes", "🍇"},
                    {"संतरा", "santara", "orange", "🍊"}, {"टमाटर", "tamaatar", "tomato", "🍅"}, {"आलू", "aaloo", "potato", "🥔"},
                    {"गाजर", "gaajar", "carrot", "🥕"}, {"प्याज़", "pyaaz", "onion", "🧅"}, {"नारियल", "naariyal", "coconut", "🥥"}},
            {{"घर", "ghar", "house", "🏠"}, {"दरवाज़ा", "darwaaza", "door", "🚪"}, {"खिड़की", "khidki", "window", "🪟"},
                    {"कुर्सी", "kursi", "chair", "🪑"}, {"बिस्तर", "bistar", "bed", "🛏️"}, {"दीया", "diya", "lamp", "🪔"}, {"घड़ी", "ghadi", "clock", "⏰"},
                    {"किताब", "kitaab", "book", "📕"}, {"आईना", "aaina", "mirror", "🪞"}, {"चम्मच", "chammach", "spoon", "🥄"}},
            {{"सूरज", "sooraj", "sun", "☀️"}, {"चाँद", "chaand", "moon", "🌙"}, {"तारा", "taara", "star", "⭐"}, {"पेड़", "ped", "tree", "🌳"},
                    {"फूल", "phool", "flower", "🌸"}, {"बारिश", "baarish", "rain", "🌧️"}, {"बादल", "baadal", "cloud", "☁️"},
                    {"नदी", "nadi", "river", "🏞️"}, {"पहाड़", "pahaad", "mountain", "⛰️"}, {"समुद्र", "samudra", "sea", "🌊"}},
            {{"बस", "bas", "bus", "🚌"}, {"रेलगाड़ी", "relgaadi", "train", "🚆"}, {"हवाई जहाज़", "havaai jahaaz", "aeroplane", "✈️"},
                    {"नाव", "naav", "boat", "⛵"}, {"कार", "kaar", "car", "🚗"}, {"साइकिल", "saaikil", "bicycle", "🚲"},
                    {"ऑटो", "auto", "auto-rickshaw", "🛺"}, {"जहाज़", "jahaaz", "ship", "🚢"}},
            {{"कमीज़", "kameez", "shirt", "👕"}, {"निकर", "nikar", "shorts", "🩳"}, {"साड़ी", "saadi", "saree", "🥻"}, {"टोपी", "topi", "cap", "🧢"},
                    {"चप्पल", "chappal", "sandals", "🩴"}, {"मोज़े", "moze", "socks", "🧦"}, {"छाता", "chhaata", "umbrella", "☂️"},
                    {"चश्मा", "chashma", "spectacles", "👓"}},
            {{"दौड़ना", "daudna", "run", "🏃"}, {"खाना", "khaana", "eat", "🍽️"}, {"पीना", "peena", "drink", "🥤"}, {"सोना", "sona", "sleep", "😴"},
                    {"पढ़ना", "padhna", "read", "📖"}, {"लिखना", "likhna", "write", "✍️"}, {"खेलना", "khelna", "play", "⚽"},
                    {"हँसना", "hansna", "laugh", "😂"}, {"गाना", "gaana", "sing", "🎤"}, {"नाचना", "naachna", "dance", "💃"}},
            {{"विद्यालय", "vidyaalay", "school", "🏫"}, {"अस्पताल", "aspataal", "hospital", "🏥"}, {"दुकान", "dukaan", "shop", "🏪"},
                    {"मंदिर", "mandir", "temple", "🛕"}, {"बगीचा", "bageecha", "park, garden", "🌳"}, {"बाज़ार", "baazaar", "market", "🛒"},
                    {"बैंक", "baink", "bank", "🏦"}, {"डाकघर", "daakghar", "post office", "🏤"}},
            {{"रविवार", "ravivaar", "Sunday", "☀️"}, {"सोमवार", "somvaar", "Monday", "🌙"}, {"मंगलवार", "mangalvaar", "Tuesday", "🔴"},
                    {"बुधवार", "budhvaar", "Wednesday", "🟢"}, {"गुरुवार", "guruvaar", "Thursday", "🟡"}, {"शुक्रवार", "shukravaar", "Friday", "⚪"},
                    {"शनिवार", "shanivaar", "Saturday", "🪐"}},
            {{"बड़ा", "bada", "big", "🐘"}, {"छोटा", "chhota", "small", "🐭"}, {"गरम", "garam", "hot", "🔥"}, {"ठंडा", "thanda", "cold", "🧊"},
                    {"ऊपर", "oopar", "up", "⬆️"}, {"नीचे", "neeche", "down", "⬇️"}, {"अंदर", "andar", "inside", "📥"}, {"बाहर", "baahar", "outside", "📤"},
                    {"दिन", "din", "day", "🌞"}, {"रात", "raat", "night", "🌃"}},
            {{"ख़ुशी", "khushi", "happy", "😊"}, {"दुख", "dukh", "sad", "😢"}, {"गुस्सा", "gussa", "angry", "😠"}, {"डर", "dar", "afraid", "😨"},
                    {"हैरानी", "hairaani", "surprised", "😮"}, {"प्यार", "pyaar", "love", "❤️"}, {"थकान", "thakaan", "tired", "😩"}, {"हँसी", "hansi", "laugh", "😂"}},
            {{"बारिश", "baarish", "rain", "🌧️"}, {"धूप", "dhoop", "sunshine", "☀️"}, {"हवा", "hava", "wind", "🌬️"}, {"बादल", "baadal", "cloud", "☁️"},
                    {"सर्दी", "sardi", "cold weather", "🥶"}, {"गरज", "garaj", "thunder", "⛈️"}, {"बिजली", "bijli", "lightning", "⚡"}, {"इंद्रधनुष", "indradhanush", "rainbow", "🌈"}},
            {{"चिड़िया", "chidiya", "bird", "🐦"}, {"कौआ", "kauaa", "crow", "🐦"}, {"तोता", "tota", "parrot", "🦜"}, {"मोर", "mor", "peacock", "🦚"},
                    {"कबूतर", "kabootar", "pigeon", "🕊️"}, {"उल्लू", "ullu", "owl", "🦉"}, {"बत्तख", "battakh", "duck", "🦆"}, {"बाज़", "baaz", "eagle", "🦅"}},
            {{"त्योहार", "tyohaar", "festival", "🎉"}, {"दीवाली", "deewaali", "Diwali", "🪔"}, {"होली", "holi", "Holi", "🎨"}, {"मकर संक्रांति", "makar sankraanti", "Sankranti", "🪁"},
                    {"दशहरा", "dashahra", "Dussehra", "🏹"}, {"जन्मदिन", "janmdin", "birthday", "🎂"}, {"उपहार", "upahaar", "gift", "🎁"}, {"मिठाई", "mithaai", "sweets", "🍬"}},
            {{"थाली", "thaali", "plate", "🍽️"}, {"चम्मच", "chammach", "spoon", "🥄"}, {"गिलास", "gilaas", "glass", "🥛"}, {"चाकू", "chaaku", "knife", "🔪"},
                    {"चूल्हा", "choolha", "stove", "🔥"}, {"बर्तन", "bartan", "pot", "🍲"}, {"नमक", "namak", "salt", "🧂"}, {"चावल", "chaaval", "rice", "🍚"}}};

    static String[][][] vocab(String lang) {
        return lang.equals("kn") ? KN_VOCAB : HI_VOCAB;
    }

    // ---- everyday sentences: sentence, English letters, meaning, picture ----

    static final String[][] KN_SENTENCES = {
            {"ನಮಸ್ಕಾರ.", "Namaskaara.", "Hello.", "🙏"},
            {"ನಿನ್ನ ಹೆಸರು ಏನು?", "Ninna hesaru enu?", "What is your name?", "🙋"},
            {"ನನ್ನ ಹೆಸರು ರಾಮ.", "Nanna hesaru Raama.", "My name is Rama.", "🧒"},
            {"ನೀನು ಹೇಗಿದ್ದೀಯ?", "Neenu hegiddeeya?", "How are you?", "🙂"},
            {"ನಾನು ಚೆನ್ನಾಗಿದ್ದೇನೆ.", "Naanu chennaagiddene.", "I am fine.", "😊"},
            {"ನನಗೆ ನೀರು ಬೇಕು.", "Nanage neeru beku.", "I want water.", "💧"},
            {"ನಾನು ಶಾಲೆಗೆ ಹೋಗುತ್ತೇನೆ.", "Naanu shaalege hoguttene.", "I go to school.", "🏫"},
            {"ಊಟ ಆಯಿತಾ?", "Oota aayitaa?", "Have you eaten?", "🍛"},
            {"ಬಾ, ಆಟ ಆಡೋಣ.", "Baa, aata aadona.", "Come, let's play.", "⚽"},
            {"ಧನ್ಯವಾದಗಳು.", "Dhanyavaadagalu.", "Thank you.", "💐"}};

    static final String[][] HI_SENTENCES = {
            {"नमस्ते।", "Namaste.", "Hello.", "🙏"},
            {"आपका नाम क्या है?", "Aapka naam kya hai?", "What is your name?", "🙋"},
            {"मेरा नाम राम है।", "Mera naam Ram hai.", "My name is Ram.", "🧒"},
            {"आप कैसे हैं?", "Aap kaise hain?", "How are you?", "🙂"},
            {"मैं ठीक हूँ।", "Main theek hoon.", "I am fine.", "😊"},
            {"मुझे पानी चाहिए।", "Mujhe paani chaahiye.", "I want water.", "💧"},
            {"मैं स्कूल जाता हूँ।", "Main school jaata hoon.", "I go to school.", "🏫"},
            {"क्या आपने खाना खाया?", "Kya aapne khaana khaaya?", "Have you eaten?", "🍛"},
            {"आओ, खेलते हैं।", "Aao, khelte hain.", "Come, let's play.", "⚽"},
            {"धन्यवाद।", "Dhanyavaad.", "Thank you.", "💐"}};

    // ---- cards ----

    private static Item card(String glyph, String note, String emoji, String title, String sub, String say, int i, String lang) {
        Item it = new Item(glyph, emoji, title, sub, say, Data.BRIGHT[i % Data.BRIGHT.length]);
        it.note = note;
        it.lang = lang;
        it.hear = say;
        return it;
    }

    static List<Item> compoundCards(String lang) {
        List<Item> out = new ArrayList<>();
        String[][] src = lang.equals("kn") ? KN_COMPOUND : HI_COMPOUND;
        for (int i = 0; i < src.length; i++) {
            String[] r = src[i];
            out.add(card(r[0], breakdown(r[0]), r[4], r[1], r[2] + "  ·  " + r[3], r[1], i, lang));
        }
        return out;
    }

    static List<Item> vocabCards(String lang, int theme) {
        List<Item> out = new ArrayList<>();
        String[][] src = vocab(lang)[theme];
        for (int i = 0; i < src.length; i++)
            out.add(card(src[i][0], "", src[i][3], src[i][1], src[i][2], src[i][0], i, lang));
        return out;
    }

    static List<Item> sentenceCards(String lang) {
        List<Item> out = new ArrayList<>();
        String[][] src = lang.equals("kn") ? KN_SENTENCES : HI_SENTENCES;
        for (int i = 0; i < src.length; i++) {
            Item it = card(src[i][0], "", src[i][3], src[i][1], src[i][2], src[i][0], i, lang);
            it.hear = null; // whole sentences are hard for voice typing; listening and reading only
            out.add(it);
        }
        return out;
    }
}
