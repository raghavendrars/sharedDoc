import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Builds the offline English dictionary (app/assets/dict) from WordNet 3.0 (Princeton University; its license is copied
 * next to the data, as it requires).
 *
 *   java tools/DictBuild.java WORDNET_DIR OUT_DIR [tools/dict-first.txt]
 *
 * The optional third file names the meaning to put first for the picture words (see firstMeanings).
 * WORDNET_DIR holds data.noun, index.noun ... index.sense, *.exc (the WordNet "dict" folder).
 * Output: a.txt ... z.txt, one word per line, sorted:
 *   word TAB sense TAB sense ...      sense = pos|meaning|example|synonym,synonym|opposite,opposite   (pos: n v a r)
 * and forms.txt ("mice mouse": irregular forms that lead to a headword).
 *
 * Made for children: only plain single words; the main meaning of each part of speech plus other meanings that are
 * really used (WordNet sense counts), at most 4, the most used first; no names of people or
 * places, no brand names; meanings WordNet marks as slang, obscene, disparaging, ethnic slurs, euphemisms or drug street
 * names are left out, as are meanings about sex and a list of swear words.
 */
public class DictBuild {
    static final String[] POS = {"noun", "verb", "adj", "adv"};
    static final String[] SHORT = {"n", "v", "a", "r"};
    /** WordNet usage-domain synsets whose meanings are left out. */
    static final Set<String> BAD_DOMAINS = new HashSet<>(Arrays.asList(
            "07157273", // slang
            "06717170", // disparagement
            "06718862", // ethnic slur
            "07124340", // obscenity
            "06605046", // euphemism
            "06336537", // street name (drugs)
            "06845599", // trade name
            "06851742"  // trademark
    ));
    /** Meanings that use any of these words are left out (whole words; "[a-z]*" allows endings). */
    static final java.util.regex.Pattern BAD_MEANING = java.util.regex.Pattern.compile("(?<![a-z])(sexual[a-z]*|sex acts?|sex organs?|having sex|genital[a-z]*|"
            + "copulat[a-z]*|intercourse|prostitut[a-z]*|obscen[a-z]*|vulgar[a-z]*|offensive|derogatory|pornograph[a-z]*|erotic[a-z]*|orgasm[a-z]*|"
            + "masturbat[a-z]*|penis[a-z]*|vagina[a-z]*|testicle[a-z]*|scrotum|rape[sd]?|raping|rapist|brothel[a-z]*|lewd[a-z]*|lecher[a-z]*|"
            + "promiscu[a-z]*|fornicat[a-z]*|adultery|adulterous|buttocks|anus|anal|feces|faeces|excrement|urinat[a-z]*|contempt[a-z]*|"
            + "disparag[a-z]*|slurs?|nude|naked|seduc[a-z]*|lust|lustful)(?![a-z])");
    static final Set<String> BAD_WORDS = new HashSet<>(Arrays.asList(
            "fuck", "fucker", "fucking", "fucked", "shit", "shitty", "bullshit", "horseshit", "cunt", "twat", "wank", "wanker",
            "slut", "whore", "nigger", "nigga", "faggot", "fag", "kike", "spic", "chink", "gook", "wetback", "raghead", "dago",
            "cocksucker", "motherfucker", "asshole", "arsehole", "dickhead", "bitch", "bastard", "piss", "pissed", "crap",
            "dildo", "porn", "porno", "pornography", "orgy", "rape", "rapist", "pimp", "hooker", "tits", "titty", "boobs",
            "retard", "dyke", "jizz", "cum", "blowjob", "handjob", "clit", "clitoris", "boner", "horny", "slutty", "skank",
            "hoe", "bimbo", "nympho", "pervert", "sodomy", "sodomize", "sodomite", "bugger", "buggery", "incest", "pedophile",
            "paedophile", "erection", "ejaculate", "ejaculation", "semen", "sperm", "condom", "viagra", "stripper", "striptease",
            "whorehouse", "bordello", "brothel", "prostitute", "prostitution", "harlot", "strumpet", "trollop", "gigolo", "arse", "knocker", "knockers", "boob", "tit", "bosom", "butthead", "nates", "bum", "jackass", "dork", "twerp", "tosser", "bollocks", "sod"));

    static Map<String, String>[] data = new Map[4];
    static Map<String, Integer> tags = new HashMap<>(); // "lemma offset" -> tag count
    static Map<String, String[]>[] index = new Map[4]; // lemma -> its index.* line, split

    public static void main(String[] args) throws Exception {
        Path wn = Paths.get(args[0]), out = Paths.get(args[1]);
        for (int p = 0; p < 4; p++) {
            data[p] = new HashMap<>();
            for (String l : Files.readAllLines(wn.resolve("data." + POS[p]), StandardCharsets.ISO_8859_1))
                if (!l.startsWith(" ")) data[p].put(l.substring(0, 8), l);
        }
        for (String l : Files.readAllLines(wn.resolve("index.sense"), StandardCharsets.ISO_8859_1)) {
            String[] f = l.split(" ");
            tags.put(f[0].substring(0, f[0].indexOf('%')) + " " + f[1], Integer.parseInt(f[3]));
        }
        TreeMap<String, List<String[]>> words = new TreeMap<>(); // word -> senses {pos, meaning, example, syn, ant, rank}
        for (int p = 0; p < 4; p++) {
            index[p] = new HashMap<>();
            for (String l : Files.readAllLines(wn.resolve("index." + POS[p]), StandardCharsets.ISO_8859_1)) {
                if (l.startsWith(" ")) continue;
                String[] f = l.split(" ");
                String lemma = f[0];
                index[p].put(lemma, f);
                if (!lemma.matches("[a-z]{2,20}") || BAD_WORDS.contains(lemma)) continue;
                int synsetCnt = Integer.parseInt(f[2]), pCnt = Integer.parseInt(f[3]);
                int first = 4 + pCnt + 2;
                for (int i = 0; i < synsetCnt; i++) {
                    String off = f[first + i];
                    String[] s = sense(p, off, lemma, false);
                    if (s == null) continue;
                    int tag = tags.getOrDefault(lemma + " " + off, 0);
                    s[5] = String.valueOf(tag * 100 - i * 2 - p); // most used first; then WordNet's own order
                    s[6] = String.valueOf(tag);
                    words.computeIfAbsent(lemma, k -> new ArrayList<>()).add(s);
                }
            }
        }
        if (args.length > 2) firstMeanings(Paths.get(args[2]), words);
        Files.createDirectories(out);
        Map<Character, StringBuilder> files = new TreeMap<>();
        int count = 0, senses = 0;
        for (Map.Entry<String, List<String[]>> e : words.entrySet()) {
            List<String[]> list = pick(e.getValue());
            if (list.isEmpty()) continue;
            StringBuilder b = files.computeIfAbsent(e.getKey().charAt(0), k -> new StringBuilder());
            b.append(e.getKey());
            for (String[] s : list) b.append('\t').append(s[0]).append('|').append(s[1]).append('|').append(s[2]).append('|')
                    .append(s[3]).append('|').append(s[4]);
            b.append('\n');
            count++;
            senses += list.size();
        }
        long bytes = 0;
        for (Map.Entry<Character, StringBuilder> f : files.entrySet()) {
            byte[] b = f.getValue().toString().getBytes(StandardCharsets.UTF_8);
            Files.write(out.resolve(f.getKey() + ".txt"), b);
            bytes += b.length;
        }
        // irregular forms (mice -> mouse, ran -> run) for words that are in the dictionary
        StringBuilder forms = new StringBuilder();
        for (int p = 0; p < 4; p++) {
            Path exc = wn.resolve(POS[p].equals("adj") ? "adj.exc" : POS[p].equals("adv") ? "adv.exc" : POS[p] + ".exc");
            if (!Files.exists(exc)) continue;
            for (String l : Files.readAllLines(exc, StandardCharsets.ISO_8859_1)) {
                String[] f = l.split(" ");
                if (f.length < 2 || !f[0].matches("[a-z]+") || BAD_WORDS.contains(f[0])) continue;
                for (int i = 1; i < f.length; i++)
                    if (words.containsKey(f[i]) && !pick(words.get(f[i])).isEmpty()) {
                        forms.append(f[0]).append(' ').append(f[i]).append('\n');
                        break;
                    }
            }
        }
        Files.write(out.resolve("forms.txt"), forms.toString().getBytes(StandardCharsets.UTF_8));
        Files.copy(wn.resolve("LICENSE"), out.resolve("LICENSE-WordNet.txt"), StandardCopyOption.REPLACE_EXISTING);
        System.out.println(count + " words, " + senses + " meanings, " + bytes / 1024 + " KB");
    }

    /**
     * Puts the meaning a child expects first (word TAB a piece of that meaning, one per line; # starts a comment).
     * The meaning is found among all of the word's WordNet meanings, even one spelled with a capital (the Sun).
     */
    static void firstMeanings(Path file, Map<String, List<String[]>> words) throws Exception {
        for (String l : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (l.trim().isEmpty() || l.startsWith("#")) continue;
            String[] f = l.split("\t");
            String w = f[0].trim(), want = f[1].trim().toLowerCase(Locale.ROOT);
            String[] hit = null;
            for (int p = 0; p < 4 && hit == null; p++) {
                String[] ix = index[p].get(w);
                if (ix == null) continue;
                int n = Integer.parseInt(ix[2]), first = 4 + Integer.parseInt(ix[3]) + 2;
                for (int i = 0; i < n && hit == null; i++) {
                    String[] s = sense(p, ix[first + i], w, true);
                    if (s != null && s[1].toLowerCase(Locale.ROOT).contains(want)) hit = s;
                }
            }
            if (hit == null) throw new IllegalStateException(file + ": no meaning of \"" + w + "\" has \"" + want + "\"");
            final String meaning = hit[1];
            if (f.length > 2) hit[1] = clean(f[2].trim()); // plainer words for a child
            for (String x : (hit[1] + " " + hit[2]).toLowerCase(Locale.ROOT).split("[^a-z]+"))
                if (BAD_WORDS.contains(x)) throw new IllegalStateException(file + ": give \"" + w + "\" plainer words (third column)");
            hit[5] = String.valueOf(Integer.MAX_VALUE / 2); // first of all
            hit[6] = "1";
            List<String[]> list = words.computeIfAbsent(w, k -> new ArrayList<>());
            list.removeIf(s -> s[1].equals(meaning));
            list.add(hit);
        }
    }

    /** Up to 5 meanings: the best of each part of speech first, then the rest by use. */
    static List<String[]> pick(List<String[]> all) {
        List<String[]> sorted = new ArrayList<>(all);
        sorted.sort((x, y) -> Integer.compare(Integer.parseInt(y[5]), Integer.parseInt(x[5])));
        List<String[]> out = new ArrayList<>();
        Set<String> posDone = new HashSet<>(), seen = new HashSet<>();
        for (String[] s : sorted)
            if (posDone.add(s[0]) && seen.add(s[1])) out.add(s);
        for (String[] s : sorted) {
            if (out.size() >= 4) break;
            if (!out.contains(s) && Integer.parseInt(s[6]) > 0 && seen.add(s[1])) out.add(s); // more meanings only if they are really used
        }
        out.sort((x, y) -> Integer.compare(Integer.parseInt(y[5]), Integer.parseInt(x[5])));
        return out;
    }

    /** One meaning of lemma in synset off: {pos, meaning, example, synonyms, opposites, rank, index}, or null to leave out. */
    static String[] sense(int p, String off, String lemma, boolean allowName) {
        String line = data[p].get(off);
        if (line == null) return null;
        int bar = line.indexOf(" | ");
        String gloss = bar < 0 ? "" : line.substring(bar + 3).trim();
        String[] f = (bar < 0 ? line : line.substring(0, bar)).split(" ");
        int wCnt = Integer.parseInt(f[3], 16);
        List<String> syn = new ArrayList<>();
        int me = -1;
        for (int i = 0; i < wCnt; i++) {
            String w = f[4 + i * 2].replaceAll("\\(.*\\)$", "");
            if (w.equalsIgnoreCase(lemma)) {
                if (!w.equals(lemma) && !allowName) return null; // a name (Paris, Ford): not for this dictionary
                me = i + 1;
            } else if (w.matches("[a-z]{2,20}") && !BAD_WORDS.contains(w) && syn.size() < 5 && !syn.contains(w)) syn.add(w);
        }
        if (me < 0) return null;
        int at = 4 + wCnt * 2;
        int ptrs = Integer.parseInt(f[at]);
        List<String> ant = new ArrayList<>();
        for (int i = 0; i < ptrs; i++) {
            String sym = f[at + 1 + i * 4], to = f[at + 2 + i * 4], tp = f[at + 3 + i * 4], st = f[at + 4 + i * 4];
            if (sym.startsWith(";u") && BAD_DOMAINS.contains(to)) return null;
            if (sym.equals("!")) {
                int src = Integer.parseInt(st.substring(0, 2), 16), dst = Integer.parseInt(st.substring(2), 16);
                if (src != me && src != 0) continue;
                int tpIdx = new int[]{0, 1, 2, 2, 3}["nvasr".indexOf(tp.charAt(0))];
                String tl = data[tpIdx].get(to);
                if (tl == null) continue;
                String[] tf = tl.split(" ");
                String w = tf[4 + (Math.max(dst, 1) - 1) * 2].replaceAll("\\(.*\\)$", "");
                if (w.matches("[a-z]{2,20}") && !BAD_WORDS.contains(w) && !ant.contains(w)) ant.add(w);
            }
        }
        // meaning; "example"; "example"
        String meaning = gloss, example = "";
        int q = gloss.indexOf("; \"");
        if (q < 0 && gloss.startsWith("\"")) q = 0;
        if (q >= 0) {
            meaning = gloss.substring(0, q).trim();
            List<String> ex = new ArrayList<>();
            int i = gloss.indexOf('"', q);
            while (i >= 0) {
                int j = gloss.indexOf('"', i + 1);
                if (j < 0) break;
                ex.add(gloss.substring(i + 1, j).trim());
                i = gloss.indexOf('"', j + 1);
            }
            for (String x : ex) if (x.toLowerCase(Locale.ROOT).contains(lemma)) { example = x; break; }
            if (example.isEmpty() && !ex.isEmpty()) example = ex.get(0);
        }
        if (example.startsWith(".")) example = ""; // a few WordNet examples are cut off ("..stead of")
        meaning = meaning.replaceAll("\\s*;\\s*$", "");
        if (meaning.isEmpty()) return null;
        String low = (meaning + " " + example).toLowerCase(Locale.ROOT);
        if (BAD_MEANING.matcher(low).find()) return null;
        // a word on the list can have an innocent meaning (a "horny" nail is a hard one); a chosen meaning is reworded instead
        if (!allowName) for (String w : low.split("[^a-z]+")) if (BAD_WORDS.contains(w)) return null;
        String pos = SHORT[p];
        return new String[]{pos, clean(meaning), clean(example), String.join(",", syn), String.join(",", ant), "0", "0"};
    }

    static String clean(String s) {
        return s.replace('|', '/').replace('\t', ' ').replace("`", "'").replace("''", "\"");
    }
}
