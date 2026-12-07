import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import java.util.zip.*;

/**
 * The few outside libraries ThinkPhonics uses (Google ML Kit on-device translation and what it needs), without Gradle.
 *
 *   java tools/Deps.java resolve   reads tools/deps.txt, works out every library they need (highest version wins, as
 *                                  Gradle does) from Google's Maven and Maven Central, and writes tools/deps.lock
 *   java tools/Deps.java fetch     downloads what deps.lock lists into libs/cache (once) and unpacks it into libs/out:
 *                                  jars.txt (code), res.txt (resource folders), packages.txt (their R packages),
 *                                  jni/ABI/*.so (native code, only the ABIs in tools/abis.txt), manifests/ (to read)
 */
public class Deps {
    static final String[] REPOS = {"https://dl.google.com/android/maven2/", "https://repo1.maven.org/maven2/"};
    static Path root = Paths.get(".").toAbsolutePath().normalize();

    public static void main(String[] args) throws Exception {
        if (args.length > 1) root = Paths.get(args[1]).toAbsolutePath().normalize();
        if (args.length > 0 && args[0].equals("resolve")) resolve();
        else if (args.length > 3 && args[0].equals("rclasses")) rclasses(Paths.get(args[2]), Paths.get(args[3]));
        else fetch();
    }

    // ---------- R classes for the libraries ----------

    /**
     * Writes an R class for each library package holding only that library's own resource names (from its R.txt), with
     * the ids the app build gave them (appR = R.txt written by aapt2 link --output-text-symbols).
     */
    static void rclasses(Path appR, Path gen) throws Exception {
        Map<String, String> ids = new HashMap<>(); // "type name" -> value text
        Map<String, String> kinds = new HashMap<>(); // "type name" -> int / int[]
        for (String l : Files.readAllLines(appR, java.nio.charset.StandardCharsets.UTF_8)) {
            String[] p = l.split(" ", 4);
            if (p.length < 4) continue;
            ids.put(p[1] + " " + p[2], p[3]);
            kinds.put(p[1] + " " + p[2], p[0]);
        }
        Path aars = root.resolve("libs/out/aar");
        int n = 0;
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(aars)) {
            for (Path dir : ds) {
                Path rt = dir.resolve("R.txt"), man = dir.resolve("AndroidManifest.xml");
                if (!Files.exists(rt) || !Files.exists(man)) continue;
                Matcher pm = Pattern.compile("package=\"([^\"]+)\"").matcher(new String(Files.readAllBytes(man), "UTF-8"));
                if (!pm.find()) continue;
                String pkg = pm.group(1);
                Path out = gen.resolve(pkg.replace('.', '/')).resolve("R.java");
                // two libraries can share a package: merge their names
                Map<String, Set<String>> byType = new TreeMap<>();
                Path prevList = gen.resolve(pkg.replace('.', '/')).resolve("R.names");
                if (Files.exists(prevList)) for (String l : Files.readAllLines(prevList)) {
                    String[] p = l.split(" ");
                    byType.computeIfAbsent(p[0], k -> new TreeSet<>()).add(p[1]);
                }
                for (String l : Files.readAllLines(rt, java.nio.charset.StandardCharsets.UTF_8)) {
                    String[] p = l.split(" ", 4);
                    if (p.length < 3) continue;
                    byType.computeIfAbsent(p[1], k -> new TreeSet<>()).add(p[2]);
                }
                StringBuilder sb = new StringBuilder("package " + pkg + ";\n\npublic final class R {\n");
                List<String> names = new ArrayList<>();
                for (Map.Entry<String, Set<String>> t : byType.entrySet()) {
                    sb.append("  public static final class ").append(t.getKey()).append(" {\n");
                    for (String name : t.getValue()) {
                        String key = t.getKey() + " " + name;
                        String v = ids.get(key);
                        if (v == null) continue;
                        names.add(key);
                        if ("int[]".equals(kinds.get(key)))
                            sb.append("    public static final int[] ").append(name).append(" = ").append(v).append(";\n");
                        else sb.append("    public static final int ").append(name).append(" = ").append(v).append(";\n");
                    }
                    sb.append("  }\n");
                }
                sb.append("}\n");
                Files.createDirectories(out.getParent());
                Files.write(out, sb.toString().getBytes("UTF-8"));
                Files.write(prevList, names);
                n++;
            }
        }
        System.out.println("wrote R classes for " + n + " libraries");
    }

    // ---------- resolve ----------

    static final Map<String, String> chosen = new TreeMap<>();      // group:artifact -> version
    static final Map<String, String> packaging = new HashMap<>();   // group:artifact:version -> aar/jar
    static final Map<String, String> pomCache = new HashMap<>();

    static void resolve() throws Exception {
        List<String> roots = new ArrayList<>();
        for (String l : Files.readAllLines(root.resolve("tools/deps.txt")))
            if (!l.trim().isEmpty() && !l.trim().startsWith("#")) roots.add(l.trim());
        // keep raising versions until nothing changes (a newer version can bring different dependencies)
        boolean changed = true;
        int rounds = 0;
        while (changed && rounds++ < 20) {
            changed = false;
            Map<String, String> before = new TreeMap<>(chosen);
            chosen.clear();
            Deque<String[]> todo = new ArrayDeque<>();
            for (String r : roots) {
                String[] p = r.split(":");
                todo.add(new String[]{p[0], p[1], p[2]});
            }
            Set<String> seen = new HashSet<>();
            while (!todo.isEmpty()) {
                String[] d = todo.poll();
                String ga = d[0] + ":" + d[1];
                String v = d[2];
                String prev = before.get(ga);
                if (prev != null && newer(prev, v)) v = prev;
                String cur = chosen.get(ga);
                if (cur == null || newer(v, cur)) chosen.put(ga, v);
                v = chosen.get(ga);
                if (!seen.add(ga + ":" + v)) continue;
                for (String[] c : deps(d[0], d[1], v)) todo.add(c);
            }
            if (!chosen.equals(before)) changed = true;
        }
        StringBuilder sb = new StringBuilder("# made by: java tools/Deps.java resolve  (from tools/deps.txt)\n");
        for (Map.Entry<String, String> e : chosen.entrySet()) {
            String gav = e.getKey() + ":" + e.getValue();
            sb.append(gav).append("@").append(packaging.getOrDefault(gav, "jar")).append("\n");
        }
        Files.write(root.resolve("tools/deps.lock"), sb.toString().getBytes("UTF-8"));
        System.out.print(sb);
    }

    static boolean newer(String a, String b) {
        String[] x = a.split("[.\\-]"), y = b.split("[.\\-]");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            String p = i < x.length ? x[i] : "0", q = i < y.length ? y[i] : "0";
            boolean pn = p.matches("\\d+"), qn = q.matches("\\d+");
            if (pn && qn) {
                long c = Long.parseLong(p) - Long.parseLong(q);
                if (c != 0) return c > 0;
            } else if (pn != qn) {
                return pn; // 1.0 is newer than 1.0-alpha
            } else {
                int c = p.compareTo(q);
                if (c != 0) return c > 0;
            }
        }
        return false;
    }

    static String tag(String xml, String name) {
        Matcher m = Pattern.compile("<" + name + ">\\s*([^<]*?)\\s*</" + name + ">").matcher(xml);
        return m.find() ? m.group(1) : null;
    }

    static String stripBlocks(String xml, String name) {
        return xml.replaceAll("(?s)<" + name + ">.*?</" + name + ">", "");
    }

    /** Properties of a POM and its parents, plus versions from dependencyManagement. */
    static void props(String pom, Map<String, String> props, Map<String, String> managed) throws Exception {
        String noDeps = stripBlocks(stripBlocks(pom, "dependencies"), "dependencyManagement");
        String parent = !pom.contains("<parent>") ? null : pom.replaceAll("(?s).*<parent>(.*?)</parent>.*", "$1");
        if (parent != null) {
            String pg = tag(parent, "groupId"), pa = tag(parent, "artifactId"), pv = tag(parent, "version");
            String pp = pom(pg, pa, pv);
            if (pp != null) props(pp, props, managed);
            props.put("project.parent.version", pv);
            props.putIfAbsent("project.version", pv);
            props.putIfAbsent("project.groupId", pg);
        }
        String own = stripBlocks(noDeps, "parent");
        String v = tag(own, "version"), g = tag(own, "groupId");
        if (v != null) props.put("project.version", v);
        if (g != null) props.put("project.groupId", g);
        Matcher pm = Pattern.compile("(?s)<properties>(.*?)</properties>").matcher(own);
        if (pm.find()) {
            Matcher e = Pattern.compile("<([\\w.\\-]+)>\\s*([^<]*?)\\s*</\\1>").matcher(pm.group(1));
            while (e.find()) props.put(e.group(1), e.group(2));
        }
        Matcher dm = Pattern.compile("(?s)<dependencyManagement>(.*?)</dependencyManagement>").matcher(pom);
        if (dm.find()) {
            Matcher d = Pattern.compile("(?s)<dependency>(.*?)</dependency>").matcher(dm.group(1));
            while (d.find()) {
                String dg = tag(d.group(1), "groupId"), da = tag(d.group(1), "artifactId"), dv = tag(d.group(1), "version");
                if (dg != null && da != null && dv != null) managed.put(dg + ":" + da, dv);
            }
        }
    }

    static String expand(String s, Map<String, String> props) {
        if (s == null) return null;
        for (int i = 0; i < 5 && s.contains("${"); i++) {
            Matcher m = Pattern.compile("\\$\\{([^}]+)}").matcher(s);
            StringBuffer out = new StringBuffer();
            while (m.find()) m.appendReplacement(out, Matcher.quoteReplacement(props.getOrDefault(m.group(1), m.group(0))));
            m.appendTail(out);
            s = out.toString();
        }
        return s;
    }

    static List<String[]> deps(String g, String a, String v) throws Exception {
        String pom = pom(g, a, v);
        List<String[]> out = new ArrayList<>();
        if (pom == null) {
            System.err.println("no POM for " + g + ":" + a + ":" + v);
            return out;
        }
        String pk = tag(stripBlocks(stripBlocks(pom, "dependencies"), "parent"), "packaging");
        packaging.put(g + ":" + a + ":" + v, "aar".equals(pk) ? "aar" : "jar");
        Map<String, String> props = new HashMap<>(), managed = new HashMap<>();
        props(pom, props, managed);
        String body = stripBlocks(pom, "dependencyManagement");
        Matcher ds = Pattern.compile("(?s)<dependencies>(.*?)</dependencies>").matcher(body);
        if (!ds.find()) return out;
        Matcher d = Pattern.compile("(?s)<dependency>(.*?)</dependency>").matcher(ds.group(1));
        while (d.find()) {
            String x = stripBlocks(d.group(1), "exclusions");
            String scope = tag(x, "scope"), opt = tag(x, "optional");
            if (scope != null && !scope.equals("compile") && !scope.equals("runtime")) continue;
            if ("true".equals(opt)) continue;
            String dg = expand(tag(x, "groupId"), props), da = expand(tag(x, "artifactId"), props);
            String dv = expand(tag(x, "version"), props);
            if (dv == null) dv = expand(managed.get(dg + ":" + da), props);
            if (dv == null) {
                System.err.println("no version for " + dg + ":" + da + " (needed by " + a + ")");
                continue;
            }
            dv = dv.replaceAll("[\\[\\]()]", "").split(",")[0].trim();
            out.add(new String[]{dg, da, dv});
        }
        return out;
    }

    static String path(String g, String a, String v, String ext) {
        return g.replace('.', '/') + "/" + a + "/" + v + "/" + a + "-" + v + "." + ext;
    }

    static String pom(String g, String a, String v) throws Exception {
        String key = g + ":" + a + ":" + v;
        if (pomCache.containsKey(key)) return pomCache.get(key);
        String text = null;
        for (String r : REPOS) {
            byte[] b = get(r + path(g, a, v, "pom"));
            if (b != null) {
                text = new String(b, "UTF-8");
                break;
            }
        }
        pomCache.put(key, text);
        return text;
    }

    static byte[] get(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(20000);
        c.setReadTimeout(60000);
        if (c.getResponseCode() != 200) return null;
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) > 0; ) o.write(buf, 0, n);
            return o.toByteArray();
        }
    }

    // ---------- fetch ----------

    static void fetch() throws Exception {
        Path cache = root.resolve("libs/cache"), out = root.resolve("libs/out");
        Files.createDirectories(cache);
        Set<String> abis = new HashSet<>();
        for (String l : Files.readAllLines(root.resolve("tools/abis.txt")))
            if (!l.trim().isEmpty() && !l.trim().startsWith("#")) abis.add(l.trim());
        String lock = new String(Files.readAllBytes(root.resolve("tools/deps.lock")), "UTF-8");
        String stamp = lock + abis;
        Path stampFile = out.resolve("stamp.txt");
        if (Files.exists(stampFile) && new String(Files.readAllBytes(stampFile), "UTF-8").equals(stamp)) {
            System.out.println("libraries are up to date");
            return;
        }
        deleteTree(out);
        Files.createDirectories(out);
        List<String> jars = new ArrayList<>(), res = new ArrayList<>(), pkgs = new ArrayList<>();
        for (String line : lock.split("\n")) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] t = line.split("@");
            String[] p = t[0].split(":");
            String ext = t[1];
            String name = p[0] + "-" + p[1] + "-" + p[2];
            Path file = cache.resolve(name + "." + ext);
            if (!Files.exists(file)) {
                byte[] b = null;
                for (String r : REPOS) if ((b = get(r + path(p[0], p[1], p[2], ext))) != null) break;
                if (b == null) throw new IOException("could not download " + t[0]);
                Files.write(file, b);
                System.out.println("downloaded " + t[0] + " (" + b.length / 1024 + " KB)");
            }
            if (ext.equals("jar")) {
                Path j = out.resolve("jars").resolve(name + ".jar");
                Files.createDirectories(j.getParent());
                Files.copy(file, j, StandardCopyOption.REPLACE_EXISTING);
                jars.add(j.toString());
                continue;
            }
            Path dir = out.resolve("aar").resolve(name);
            unzip(file, dir);
            if (Files.exists(dir.resolve("classes.jar"))) {
                Path j = out.resolve("jars").resolve(name + ".jar");
                Files.createDirectories(j.getParent());
                Files.copy(dir.resolve("classes.jar"), j, StandardCopyOption.REPLACE_EXISTING);
                jars.add(j.toString());
            }
            Path libs = dir.resolve("libs");
            if (Files.isDirectory(libs)) try (DirectoryStream<Path> ds = Files.newDirectoryStream(libs, "*.jar")) {
                for (Path x : ds) {
                    Path j = out.resolve("jars").resolve(name + "-" + x.getFileName());
                    Files.copy(x, j, StandardCopyOption.REPLACE_EXISTING);
                    jars.add(j.toString());
                }
            }
            Path r = dir.resolve("res");
            if (Files.isDirectory(r) && hasFiles(r)) res.add(r.toString());
            Path man = dir.resolve("AndroidManifest.xml");
            if (Files.exists(man)) {
                String m = new String(Files.readAllBytes(man), "UTF-8");
                Matcher pm = Pattern.compile("package=\"([^\"]+)\"").matcher(m);
                if (pm.find()) pkgs.add(pm.group(1));
                Files.createDirectories(out.resolve("manifests"));
                Files.copy(man, out.resolve("manifests").resolve(name + ".xml"), StandardCopyOption.REPLACE_EXISTING);
            }
            Path jni = dir.resolve("jni");
            if (Files.isDirectory(jni)) try (DirectoryStream<Path> ds = Files.newDirectoryStream(jni)) {
                for (Path abi : ds) {
                    if (!abis.contains(abi.getFileName().toString())) continue;
                    try (DirectoryStream<Path> so = Files.newDirectoryStream(abi, "*.so")) {
                        for (Path x : so) {
                            Path to = out.resolve("lib").resolve(abi.getFileName().toString()).resolve(x.getFileName());
                            Files.createDirectories(to.getParent());
                            Files.copy(x, to, StandardCopyOption.REPLACE_EXISTING);
                        }
                    }
                }
            }
        }
        Files.write(out.resolve("jars.txt"), jars);
        Files.write(out.resolve("res.txt"), res);
        Files.write(out.resolve("packages.txt"), Collections.singletonList(String.join(":", new LinkedHashSet<>(pkgs))));
        Files.write(stampFile, stamp.getBytes("UTF-8"));
        System.out.println(jars.size() + " code files, " + res.size() + " resource folders, " + pkgs.size() + " packages");
    }

    static boolean hasFiles(Path dir) throws IOException {
        try (java.util.stream.Stream<Path> s = Files.walk(dir)) {
            return s.anyMatch(Files::isRegularFile);
        }
    }

    static void unzip(Path zip, Path to) throws IOException {
        try (ZipInputStream z = new ZipInputStream(new BufferedInputStream(Files.newInputStream(zip)))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                Path p = to.resolve(e.getName()).normalize();
                if (!p.startsWith(to)) throw new IOException("bad entry " + e.getName());
                if (e.isDirectory()) Files.createDirectories(p);
                else {
                    Files.createDirectories(p.getParent());
                    Files.copy(z, p, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    static void deleteTree(Path p) throws IOException {
        if (!Files.exists(p)) return;
        try (java.util.stream.Stream<Path> s = Files.walk(p)) {
            List<Path> all = new ArrayList<>();
            s.forEach(all::add);
            Collections.reverse(all);
            for (Path x : all) Files.delete(x);
        }
    }
}
