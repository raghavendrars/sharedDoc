package com.kidslearn.app;

import java.util.Locale;

/**
 * Everyday phrases in English, Kannada and Hindi, so the most common things a child says translate
 * instantly and without internet. Matching ignores capitals, spaces and punctuation.
 */
final class PhraseBook {
    private PhraseBook() {
    }

    /** English, Kannada, Hindi. The first English form is the main one; extra English forms are separated by "|". */
    private static final String[][] P = {
            {"hello|hi|namaste|namaskara", "ನಮಸ್ಕಾರ", "नमस्ते"},
            {"how are you", "ನೀವು ಹೇಗಿದ್ದೀರಿ?", "आप कैसे हैं?"},
            {"i am fine|i'm fine|i am good|i am fine thank you", "ನಾನು ಚೆನ್ನಾಗಿದ್ದೇನೆ", "मैं ठीक हूँ"},
            {"thank you|thanks|thank you very much", "ಧನ್ಯವಾದಗಳು", "धन्यवाद"},
            {"good morning", "ಶುಭೋದಯ", "सुप्रभात"},
            {"good afternoon", "ಶುಭ ಮಧ್ಯಾಹ್ನ", "शुभ दोपहर"},
            {"good evening", "ಶುಭ ಸಂಜೆ", "शुभ संध्या"},
            {"good night", "ಶುಭ ರಾತ್ರಿ", "शुभ रात्रि"},
            {"see you again|see you later|see you", "ಮತ್ತೆ ಸಿಗೋಣ", "फिर मिलेंगे"},
            {"what is your name|what's your name", "ನಿಮ್ಮ ಹೆಸರೇನು?", "आपका नाम क्या है?"},
            {"how old are you", "ನಿಮಗೆ ಎಷ್ಟು ವಯಸ್ಸು?", "आपकी उम्र क्या है?"},
            {"yes", "ಹೌದು", "हाँ"},
            {"no", "ಇಲ್ಲ", "नहीं"},
            {"please", "ದಯವಿಟ್ಟು", "कृपया"},
            {"sorry|i am sorry|i'm sorry", "ಕ್ಷಮಿಸಿ", "माफ़ कीजिए"},
            {"welcome|you are welcome", "ಸ್ವಾಗತ", "स्वागत है"},
            {"i am hungry|i'm hungry", "ನನಗೆ ಹಸಿವಾಗಿದೆ", "मुझे भूख लगी है"},
            {"i am thirsty|i'm thirsty", "ನನಗೆ ಬಾಯಾರಿಕೆಯಾಗಿದೆ", "मुझे प्यास लगी है"},
            {"i want water|i need water", "ನನಗೆ ನೀರು ಬೇಕು", "मुझे पानी चाहिए"},
            {"water", "ನೀರು", "पानी"},
            {"food", "ಊಟ", "खाना"},
            {"where is the toilet|where is the bathroom", "ಶೌಚಾಲಯ ಎಲ್ಲಿದೆ?", "शौचालय कहाँ है?"},
            {"what is this|what's this", "ಇದು ಏನು?", "यह क्या है?"},
            {"come here", "ಇಲ್ಲಿ ಬಾ", "यहाँ आओ"},
            {"let us play|let's play", "ಆಟ ಆಡೋಣ", "चलो खेलते हैं"},
            {"i am happy|i'm happy", "ನನಗೆ ಸಂತೋಷವಾಗಿದೆ", "मैं खुश हूँ"},
            {"very good", "ತುಂಬಾ ಚೆನ್ನಾಗಿದೆ", "बहुत अच्छा"},
            {"i don't know|i do not know|i dont know", "ನನಗೆ ಗೊತ್ತಿಲ್ಲ", "मुझे नहीं पता"},
            {"help me|please help me", "ನನಗೆ ಸಹಾಯ ಮಾಡಿ", "मेरी मदद करो"},
            {"mother", "ಅಮ್ಮ", "माँ"},
            {"father", "ಅಪ್ಪ", "पिता"}
    };

    private static int col(String lang) {
        return "en".equals(lang) ? 0 : "kn".equals(lang) ? 1 : "hi".equals(lang) ? 2 : -1;
    }

    static String norm(String s) {
        return s.toLowerCase(Locale.ROOT).replace('’', '\'').replaceAll("[\\p{Punct}&&[^']]|[।?¿!¡]", " ").replaceAll("\\s+", " ").trim();
    }

    /** The phrase in the other language, or null if it is not in the book. */
    static String find(String text, String from, String to) {
        int f = col(from), t = col(to);
        if (f < 0 || t < 0 || f == t || text == null) return null;
        String n = norm(text);
        if (n.isEmpty()) return null;
        for (String[] row : P) {
            for (String form : row[f].split("\\|")) {
                if (norm(form).equals(n)) {
                    String out = row[t].split("\\|")[0];
                    if (t == 0) out = Character.toUpperCase(out.charAt(0)) + out.substring(1) + (row[1].endsWith("?") ? "?" : "");
                    return out;
                }
            }
        }
        return null;
    }
}
