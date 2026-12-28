/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.VersionParsingException;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;
import net.minecraft.client.Minecraft;

/** Catalog and downloads. All network and disk work runs on virtual threads. */
final class AddonStore {
    /** The data file behind meteoraddons.com. */
    private static final String CATALOG =
        "https://raw.githubusercontent.com/cqb13/meteor-addon-scanner/refs/heads/addons/addons.json";
    static final String GAME = "26.3";
    private static final long MAX_CATALOG = 20L << 20, MAX_JAR = 64L << 20;
    private static final Set<String> HOSTS = Set.of("raw.githubusercontent.com", "github.com", "api.github.com",
        "objects.githubusercontent.com", "release-assets.githubusercontent.com");

    record Addon(String key, String name, String author, String description, String version,
                 String url, boolean compatible, boolean verified, int stars, List<Part> parts) {}

    /** One feature of an addon. plain and words are what a search looks at. */
    record Part(String name, String about, boolean hud, String plain, String words) {}

    enum Stage { DOWNLOADING, VERIFYING, FAILED }
    record Progress(Stage stage, float fraction, long bytes) {}

    static volatile List<Addon> addons = List.of();
    static volatile String notice = "";
    static volatile boolean loading;
    /** addon key -> true if Fabric already loaded it, false if a restart is needed. */
    static final Map<String, Boolean> installed = new ConcurrentHashMap<>();
    static final Map<String, Progress> progress = new ConcurrentHashMap<>();

    private static final ExecutorService IO = Executors.newVirtualThreadPerTaskExecutor();
    private static final HttpClient HTTP = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NEVER).build();
    private static final Object INSTALL_LOCK = new Object();
    private static boolean started;

    private AddonStore() {}

    /** Where the loader looks for mods: a launcher may have moved the folder. */
    private static Path mods() {
        String moved = System.getProperty("fabric.modsFolder");
        return moved == null || moved.isBlank() ? FabricLoader.getInstance().getGameDir().resolve("mods") : Path.of(moved);
    }

    /** Why nothing can be put into the mods folder, or null if it can. */
    private static String locked() {
        Path at = mods();
        while (at != null && !Files.exists(at)) at = at.getParent();
        return at != null && Files.isDirectory(at) && Files.isWritable(at) ? null
            : "The mods folder is locked • add addons in your launcher";
    }

    private static Path cache() { return FabricLoader.getInstance().getConfigDir().resolve("aqua_addons_cache.json"); }

    static void loadOnce() {
        if (!started) refresh();
        started = true;
    }

    static void refresh() {
        if (loading) return;
        loading = true;
        notice = "";
        IO.execute(() -> {
            try {
                String json = fetchText(CATALOG, MAX_CATALOG);
                publish(parse(json));
                String locked = locked();
                if (locked != null) notice = locked;
                try {
                    Files.writeString(cache(), json);
                } catch (IOException e) {
                    System.err.println("[Aqua] catalog not cached: " + e);
                }
            } catch (IOException | RuntimeException e) {
                String why = String.valueOf(e.getMessage());
                why = why.contains("429") || why.contains("403") ? "Rate-limited" : "Catalog not loaded: " + (e instanceof IOException ? Disk.reason(e) : "it can't be read");
                try {
                    publish(parse(Files.readString(cache())));
                    notice = why + " • showing cached list";
                } catch (IOException | RuntimeException noCache) {
                    notice = why + " • press Refresh to retry";
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                loading = false;
            }
        });
    }

    private static void publish(List<Addon> list) throws IOException {
        scan(list);
        addons = list;
    }

    // ---- network ----
    /** GET that follows redirects itself so that every hop must be HTTPS on an allowed host. */
    private static HttpResponse<InputStream> open(String url) throws IOException, InterruptedException {
        URI uri = URI.create(url);
        for (int hop = 0; hop < 5; hop++) {
            if (!"https".equals(uri.getScheme()) || uri.getHost() == null || !HOSTS.contains(uri.getHost()))
                throw new IOException("Blocked host: " + uri.getHost());
            HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(30))
                .header("User-Agent", "AquaClient").GET().build();
            HttpResponse<InputStream> response = HTTP.send(request, HttpResponse.BodyHandlers.ofInputStream());
            int code = response.statusCode();
            if (code == 200) return response;
            response.body().close();
            if (code < 300 || code >= 400) throw new IOException("HTTP " + code);
            uri = uri.resolve(response.headers().firstValue("location")
                .orElseThrow(() -> new IOException("Redirect without location")));
        }
        throw new IOException("Too many redirects");
    }

    private static String fetchText(String url, long max) throws IOException, InterruptedException {
        try (InputStream in = open(url).body()) {
            byte[] bytes = in.readNBytes((int) max + 1);
            if (bytes.length > max) throw new IOException("Response too large");
            return new String(bytes, StandardCharsets.UTF_8);
        }
    }

    // ---- catalog ----
    private static String str(JsonObject o, String key) {
        JsonElement e = o == null ? null : o.get(key);
        return e != null && e.isJsonPrimitive() ? e.getAsString() : "";
    }

    private static JsonObject obj(JsonObject o, String key) {
        JsonElement e = o == null ? null : o.get(key);
        return e != null && e.isJsonObject() ? e.getAsJsonObject() : new JsonObject();
    }

    private static boolean contains(JsonObject o, String key, String value) {
        JsonElement e = o.get(key);
        if (e == null || !e.isJsonArray()) return false;
        for (JsonElement item : e.getAsJsonArray())
            if (item.isJsonPrimitive() && item.getAsString().equals(value)) return true;
        return false;
    }

    static List<Addon> parse(String json) {
        List<Addon> list = new ArrayList<>();
        for (JsonElement element : JsonParser.parseString(json).getAsJsonArray()) {
            if (!element.isJsonObject()) continue;
            JsonObject a = element.getAsJsonObject(), repo = obj(a, "repo"), links = obj(a, "links"), custom = obj(a, "custom");
            String key = str(repo, "id").toLowerCase(Locale.ROOT);
            if (!key.matches("[a-z0-9_.-]+/[a-z0-9_.-]+")) continue;
            List<String> authors = new ArrayList<>();
            if (a.get("authors") instanceof JsonArray names)
                for (JsonElement n : names) if (n.isJsonPrimitive()) authors.add(n.getAsString());
            String url = pick(key, links);
            String description = str(custom, "description").isBlank() ? str(a, "description") : str(custom, "description");
            JsonElement stars = repo.get("stars");
            list.add(new Addon(key, name(a, key), authors.isEmpty() ? str(repo, "owner") : String.join(", ", authors),
                plain(description), versionOf(url),
                url, str(a, "mc_version").equals(GAME) || contains(custom, "supported_versions", GAME) || OURS.matcher(fileOf(url)).find(),
                str(a, "verified").equals("true"), stars != null && stars.isJsonPrimitive() ? stars.getAsInt() : 0, parts(obj(a, "features"))));
        }
        list.sort(Comparator.comparingInt(Addon::stars).reversed()
            .thenComparing(Addon::name, String.CASE_INSENSITIVE_ORDER));
        return List.copyOf(list);
    }

    /** Some builds leave a placeholder like ${mod_name} where the name belongs. */
    private static String name(JsonObject addon, String key) {
        String name = plain(str(addon, "name"));
        return name.isEmpty() || name.contains("${") ? key.substring(key.indexOf('/') + 1) : name;
    }

    /** On one line, and without the pictures and scripts that our font doesn't have. */
    private static String plain(String s) { return s.replaceAll("[\\p{So}\\p{Cs}\\p{Sk}&&[^\\x00-\\x7F]]|[\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}\\p{IsHangul}]+|[\\x{FE00}-\\x{FE0F}\\x{200D}\\x{20E3}]", "").replaceAll("\\s+", " ").strip(); }

    /** The modules and HUD elements that the catalog found in the addon's code. */
    private static List<Part> parts(JsonObject features) {
        List<Part> parts = new ArrayList<>();
        for (String kind : List.of("modules", "hud_elements")) {
            if (!(features.get(kind) instanceof JsonArray all)) continue;
            for (JsonElement e : all) {
                if (!(e instanceof JsonObject o)) continue;
                String name = str(o, "name").strip(), about = plain(str(o, "description"));
                if (!name.isEmpty() && name.length() <= 64) parts.add(new Part(name, about, kind.equals("hud_elements"), Features.plain(name), Features.plain(about)));
            }
        }
        return List.copyOf(parts);
    }

    private static final Pattern VERSION = Pattern.compile("\\d+(?:\\.\\d+)+");
    /** A file name that says it is for this version of the game, and not for 26.3.1 or an addon's own 1.26.3. */
    private static final Pattern OURS = Pattern.compile("(?<![\\d.])" + Pattern.quote(GAME) + "(?:\\.0)?(?!\\d|\\.\\d)");

    /** The name of the file behind a link, as its author wrote it. */
    private static String fileOf(String url) {
        return url.substring(url.lastIndexOf('/') + 1).replace("%2B", "+").replace("%2b", "+").replace("%20", " ");
    }

    /**
     * The jar to download. One release often has a jar for each version of the game, and what the catalog calls the
     * latest is just one of them, so a jar that names this version goes first; of several, the one from the same release.
     */
    private static String pick(String key, JsonObject links) {
        String latest = str(links, "latest_release"), found = "";
        if (!ownJar(key, latest)) latest = "";
        if (OURS.matcher(fileOf(latest)).find()) return latest;
        String release = latest.substring(0, latest.lastIndexOf('/') + 1);
        if (links.get("downloads") instanceof JsonArray all)
            for (JsonElement e : all) {
                String url = e.isJsonPrimitive() ? e.getAsString() : "";
                if (!ownJar(key, url) || !OURS.matcher(fileOf(url)).find()) continue;
                if (!release.isEmpty() && url.startsWith(release)) return url;
                found = url;
            }
        return found.isEmpty() ? latest : found;
    }

    /** Only a mod in a release of the listed repository will do, not its sources. */
    private static boolean ownJar(String key, String url) {
        String low = url.toLowerCase(Locale.ROOT);
        return low.startsWith("https://github.com/" + key + "/releases/download/") && low.matches(".*(?<!-sources|-javadoc|-dev)\\.jar");
    }

    /** The catalog has no addon version, so read it from the jar's file name. */
    private static String versionOf(String url) {
        Matcher m = VERSION.matcher(url.substring(url.lastIndexOf('/') + 1));
        String found = "";
        while (m.find()) if (!m.group().matches("(1\\.2\\d|26\\.\\d)(\\.\\d+)?")) found = m.group(); // skip Minecraft versions
        return found.isEmpty() ? "?" : "v" + found;
    }

    // ---- install state ----
    private static String prefix(String key) { return "aqua__" + key.replace("/", "__") + "__"; }

    /** Whether a file in the mods folder is this addon, downloaded by us. */
    static boolean isJarOf(String key, String file) { return !key.isEmpty() && file.toLowerCase(Locale.ROOT).startsWith(prefix(key)); }

    private static void scan(List<Addon> list) throws IOException {
        Set<Path> loadedJars = new HashSet<>();
        Set<String> loadedNames = new HashSet<>();
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            loadedNames.add(mod.getMetadata().getName().toLowerCase(Locale.ROOT));
            if (mod.getOrigin().getKind() == ModOrigin.Kind.PATH)
                for (Path p : mod.getOrigin().getPaths()) loadedJars.add(p.getFileName());
        }
        List<Path> files = new ArrayList<>();
        if (Files.isDirectory(mods()))
            try (DirectoryStream<Path> dir = Files.newDirectoryStream(mods(), "*.jar")) {
                dir.forEach(files::add);
            }
        for (Addon a : list) {
            Boolean state = loadedNames.contains(a.name.toLowerCase(Locale.ROOT)) ? Boolean.TRUE : null;
            for (Path file : files)
                if (isJarOf(a.key, file.getFileName().toString()))
                    state = loadedJars.contains(file.getFileName());
            if (state != null) installed.put(a.key, state);
        }
    }

    // ---- download ----
    /** All of it. */
    static void download(Addon a) { download(a, () -> Features.whole(a.key)); }

    /** done runs on the game's thread once the addon is in the mods folder. */
    static void download(Addon a, Runnable done) {
        if (a.url.isEmpty() || !a.compatible || installed.containsKey(a.key)) return;
        Progress old = progress.get(a.key);
        if (old != null && old.stage != Stage.FAILED) return;
        progress.put(a.key, new Progress(Stage.DOWNLOADING, 0, 0));
        Toasts.push("addon/" + a.key, "Downloading " + a.name, Toasts.Kind.INFO);
        IO.execute(() -> {
            Path tmp = null;
            try {
                String locked = locked();
                if (locked != null) throw new IOException(locked);
                Files.createDirectories(mods());
                String file = a.url.substring(a.url.lastIndexOf('/') + 1).replaceAll("[^A-Za-z0-9_.+-]", "_");
                Path target = mods().resolve(prefix(a.key) + file);
                if (Files.exists(target)) throw new IOException("File already exists");
                tmp = Files.createTempFile(mods(), "aqua-", ".tmp");
                String sha = transfer(a, tmp);
                progress.put(a.key, new Progress(Stage.VERIFYING, 1, 0));
                String expected = publishedSha(a.url);
                if (expected != null && !expected.equalsIgnoreCase(sha)) throw new IOException("Checksum mismatch");
                synchronized (INSTALL_LOCK) {
                    verify(tmp);
                    Disk.move(tmp, target);
                }
                installed.put(a.key, false);
                Minecraft.getInstance().execute(done);
                progress.remove(a.key);
                notice = a.name + " downloaded"
                    + (expected == null ? " (no checksum available)" : " (checksum OK)");
                Toasts.push("addon/" + a.key, a.name + " downloaded • restart to load", Toasts.Kind.GOOD);
            } catch (IOException | RuntimeException e) {
                progress.put(a.key, new Progress(Stage.FAILED, 0, 0));
                System.err.println("[Aqua] " + a.key + " not downloaded: " + e);
                String why = Disk.reason(e);
                notice = a.name + ": " + why;
                Toasts.push("addon/" + a.key, a.name + " failed: " + why, Toasts.Kind.BAD);
            } catch (InterruptedException e) {
                progress.put(a.key, new Progress(Stage.FAILED, 0, 0));
                Thread.currentThread().interrupt();
            } finally {
                try {
                    if (tmp != null) Files.deleteIfExists(tmp);
                } catch (IOException e) {
                    System.err.println("[Aqua] could not delete " + tmp + ": " + e);
                }
            }
        });
    }

    /** Streams the jar into tmp and returns its SHA-256. */
    private static String transfer(Addon a, Path tmp) throws IOException, InterruptedException {
        HttpResponse<InputStream> response = open(a.url);
        long length = response.headers().firstValueAsLong("content-length").orElse(-1);
        try (InputStream in = response.body(); OutputStream out = Files.newOutputStream(tmp)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[1 << 15];
            long total = 0;
            for (int n; (n = in.read(buffer)) != -1; ) {
                total += n;
                if (total > MAX_JAR) throw new IOException("Jar larger than 64 MB");
                out.write(buffer, 0, n);
                digest.update(buffer, 0, n);
                progress.put(a.key, new Progress(Stage.DOWNLOADING, length > 0 ? (float) total / length : 0, total));
            }
            if (length > 0 && total != length) throw new IOException("Incomplete download");
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    /** GitHub's own digest for the asset, or null if it has none or the API is unavailable. */
    private static String publishedSha(String url) throws InterruptedException {
        String[] p = URI.create(url).getRawPath().split("/");
        if (p.length != 7) return null;
        try {
            String api = "https://api.github.com/repos/" + p[1] + "/" + p[2] + "/releases/tags/" + p[5];
            JsonObject release = JsonParser.parseString(fetchText(api, 4L << 20)).getAsJsonObject();
            for (JsonElement asset : release.getAsJsonArray("assets")) {
                JsonObject o = asset.getAsJsonObject();
                if (url.equalsIgnoreCase(str(o, "browser_download_url")) && str(o, "digest").startsWith("sha256:"))
                    return str(o, "digest").substring(7);
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[Aqua] no checksum: " + e.getMessage());
        }
        return null;
    }

    // ---- verification: refuse anything that would stop the game from starting ----
    private static JsonObject metadata(ZipFile zip) throws IOException {
        ZipEntry entry = zip.getEntry("fabric.mod.json");
        if (entry == null) throw new IOException("Not a Fabric mod");
        try (InputStream in = zip.getInputStream(entry)) {
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    /** Ids of the mods bundled inside a jar, one level deep. */
    private static Set<String> bundled(ZipFile zip) throws IOException {
        Set<String> ids = new HashSet<>();
        for (ZipEntry entry : zip.stream().filter(e -> e.getName().endsWith(".jar")).toList()) {
            try (ZipInputStream nested = new ZipInputStream(zip.getInputStream(entry))) {
                for (ZipEntry inner; (inner = nested.getNextEntry()) != null; )
                    if (inner.getName().equals("fabric.mod.json"))
                        ids.add(str(JsonParser.parseString(new String(nested.readAllBytes(), StandardCharsets.UTF_8))
                            .getAsJsonObject(), "id"));
            }
        }
        return ids;
    }

    private static boolean matches(JsonElement ranges, ModContainer mod) throws IOException {
        List<JsonElement> options = ranges.isJsonArray() ? ranges.getAsJsonArray().asList() : List.of(ranges);
        try {
            for (JsonElement range : options)
                if (VersionPredicate.parse(range.getAsString()).test(mod.getMetadata().getVersion())) return true;
        } catch (VersionParsingException e) {
            throw new IOException("Unreadable version range", e);
        }
        return false;
    }

    static void verify(Path jar) throws IOException {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            JsonObject meta = metadata(zip);
            String id = str(meta, "id");
            if (!obj(meta, "entrypoints").has("meteor")) throw new IOException("Not a Meteor addon");
            FabricLoader loader = FabricLoader.getInstance();
            if (id.isEmpty() || loader.isModLoaded(id)) throw new IOException("Mod id already installed: " + id);
            try (DirectoryStream<Path> dir = Files.newDirectoryStream(mods(), "*.jar")) {
                for (Path other : dir) {
                    try (ZipFile existing = new ZipFile(other.toFile())) {
                        if (existing.getEntry("fabric.mod.json") != null && str(metadata(existing), "id").equals(id))
                            throw new IOException("Already in mods folder: " + other.getFileName());
                    } catch (ZipException | RuntimeException e) {
                        // Someone else's broken jar says nothing about this one.
                        System.err.println("[Aqua] skipping unreadable " + other.getFileName() + ": " + e);
                    }
                }
            }
            Set<String> own = bundled(zip);
            for (Map.Entry<String, JsonElement> dep : obj(meta, "depends").entrySet()) {
                if (own.contains(dep.getKey())) continue;
                ModContainer mod = loader.getModContainer(dep.getKey()).orElse(null);
                if (mod == null) throw new IOException("Needs missing mod: " + dep.getKey());
                if (!matches(dep.getValue(), mod)) throw new IOException(dep.getKey().equals("minecraft") ? "Has no build for Minecraft " + GAME + " yet"
                    : "Needs another version of " + mod.getMetadata().getName());
            }
            for (Map.Entry<String, JsonElement> bad : obj(meta, "breaks").entrySet()) {
                ModContainer mod = loader.getModContainer(bad.getKey()).orElse(null);
                if (mod != null && matches(bad.getValue(), mod)) throw new IOException("Conflicts with " + bad.getKey());
            }
        }
    }
}
