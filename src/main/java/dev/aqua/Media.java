/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.sun.jna.platform.DesktopWindow;
import com.sun.jna.platform.WindowUtils;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.EnumSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;

/**
 * What is playing. 55N asked Windows through a hidden PowerShell script; this never starts a shell. On Windows it reads the title
 * of Spotify's window and sends that window the media commands, on Linux it runs
 * playerctl and on macOS osascript, both with fixed arguments. Everything happens on one thread.
 */
final class Media {
    /** position: ms when seen at time at, below 0 if unknown. duration: 0 if unknown. */
    record Track(String title, String artist, String album, String app, boolean playing, long position, long duration, String art, long at) {
        String key() { return artist + "|" + title + "|" + album; }

        /** Where the song is now, or below 0. */
        long now() {
            if (position < 0) return -1;
            long ms = playing ? position + System.currentTimeMillis() - at : position;
            return duration > 0 ? Math.min(ms, duration) : ms;
        }

        Track with(boolean playing, long position) {
            return new Track(title, artist, album, app, playing, position, duration, art, System.currentTimeMillis());
        }
    }

    enum Command {
        TOGGLE("play-pause", "playpause", 14), NEXT("next", "next track", 11), PREVIOUS("previous", "previous track", 12);

        /** For playerctl, and for AppleScript. */
        final String word, script;
        /** Windows' APPCOMMAND number. */
        final int code;
        Command(String word, String script, int code) {
            this.word = word;
            this.script = script;
            this.code = code;
        }
    }

    private interface Player {
        /** Null if nothing is open. */
        Track read(Track before) throws IOException, InterruptedException;
        void send(Command command) throws IOException, InterruptedException;
        default boolean seeks() { return false; }
        default void seek(long ms) throws IOException, InterruptedException {}
    }

    private static final int MAX_ART = 8 << 20;
    private static final Player PLAYER = player();
    static volatile Track track;
    static volatile BufferedImage art;
    /** Why there is nothing to show, or null. */
    static volatile String problem;
    /** Every kind of trouble is only logged once. */
    private static final Set<String> TOLD = ConcurrentHashMap.newKeySet();
    /** Something that has to be installed or allowed first is not asked for every second. */
    private static final long PATIENCE = TimeUnit.SECONDS.toNanos(20);
    private static long missingAt;
    private static int skipped = 3;
    private static String artOf = "";
    private static ScheduledExecutorService worker;

    private Media() {}

    private static Player player() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        return os.startsWith("windows") ? new Spotify() : os.startsWith("mac") || os.contains("darwin") ? new Mac() : new Playerctl();
    }

    static boolean seeks() { return PLAYER.seeks(); }

    /** Looks about once a second for as long as wanted says so. */
    static synchronized void watch(BooleanSupplier wanted) {
        if (worker != null) return;
        worker = Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().daemon().name("aqua-music").factory());
        worker.scheduleWithFixedDelay(() -> {
            Track last = track;
            // Every second only while there is something to follow and somebody looking.
            boolean idle = last == null || !last.playing || !Minecraft.getInstance().isWindowActive();
            if (!wanted.getAsBoolean()) track = null;
            else if (!idle || ++skipped >= 3) {
                skipped = 0;
                look();
            }
        }, 0, 1, TimeUnit.SECONDS);
    }

    private static void look() {
        if (missingAt != 0 && System.nanoTime() - missingAt < PATIENCE) return;
        missingAt = 0;
        try {
            Track now = PLAYER.read(track);
            track = now;
            problem = null;
            String cover = now == null ? "" : now.art;
            if (cover.equals(artOf)) return;
            artOf = cover;
            art = null;
            art = cover(cover);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException | RuntimeException | LinkageError e) {
            track = null;
            problem = e instanceof MissingPlayer ? e.getMessage() : "Could not read the player (see log)";
            if (e instanceof MissingPlayer) missingAt = System.nanoTime();
            if (TOLD.add(problem)) System.err.println("[Aqua] music: " + e.getMessage());
        }
    }

    static void send(Command command) {
        Track t = track;
        if (command == Command.TOGGLE && t != null) track = t.with(!t.playing, t.now());
        later(() -> PLAYER.send(command));
    }

    static void seek(long ms) {
        Track t = track;
        if (t == null || !seeks()) return;
        track = t.with(t.playing, ms);
        later(() -> PLAYER.seek(ms));
    }

    private interface Job { void run() throws IOException, InterruptedException; }

    private static synchronized void later(Job job) {
        if (worker == null) return;
        worker.execute(() -> {
            try {
                job.run();
                skipped = 3;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (IOException | RuntimeException | LinkageError e) {
                if (!(e instanceof MissingPlayer) && TOLD.add("command")) System.err.println("[Aqua] music command failed: " + e);
            }
        });
    }

    /** Covers come as files, or from Spotify's own picture server. No other address is ever contacted. */
    private static BufferedImage cover(String address) {
        if (address.isEmpty()) return null;
        try {
            URI uri = URI.create(address);
            byte[] data;
            if ("file".equals(uri.getScheme())) {
                Path file = Path.of(uri);
                if (Files.size(file) > MAX_ART) return null;
                data = Files.readAllBytes(file);
            } else if ("https".equals(uri.getScheme()) && "i.scdn.co".equals(uri.getHost())) {
                try (HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
                    HttpResponse<byte[]> answer = http.send(HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(8)).build(),
                        HttpResponse.BodyHandlers.ofByteArray());
                    if (answer.statusCode() != 200) return null;
                    data = answer.body();
                }
            } else return null;
            return ImageIO.read(new ByteArrayInputStream(data));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException | RuntimeException e) {
            System.err.println("[Aqua] no cover: " + e);
        }
        return null;
    }

    private static final class MissingPlayer extends IOException {
        MissingPlayer(String message) { super(message); }
    }

    /** Spotify names its window "Artist - Song" while it plays, and something without a dash when paused. */
    private static final class Spotify implements Player {
        private static final int APP_COMMAND = 0x319;
        private WinDef.HWND window;

        @Override public Track read(Track before) {
            String title = window != null && User32.INSTANCE.IsWindow(window) ? WindowUtils.getWindowTitle(window) : "";
            if (title.isEmpty()) {
                window = null;
                for (DesktopWindow w : WindowUtils.getAllWindows(true)) {
                    String path = w.getFilePath();
                    if (path == null || !path.toLowerCase(Locale.ROOT).endsWith("\\spotify.exe") || w.getTitle().isEmpty()) continue;
                    window = w.getHWND();
                    title = w.getTitle();
                    break;
                }
            }
            return spotify(title, before);
        }

        @Override public void send(Command command) {
            if (window != null) User32.INSTANCE.PostMessage(window, APP_COMMAND, new WinDef.WPARAM(0), new WinDef.LPARAM((long) command.code << 16));
        }
    }

    /** The song's place is only known if it was seen to start: the window does not tell. */
    static Track spotify(String title, Track before) {
        if (title.isEmpty()) return null;
        int dash = title.indexOf(" - ");
        if (dash <= 0) return before == null ? null : before.playing ? before.with(false, before.now()) : before;
        String artist = title.substring(0, dash).strip(), song = title.substring(dash + 3).strip();
        if (before != null && before.title.equals(song) && before.artist.equals(artist))
            return before.playing ? before : before.with(true, before.position);
        return new Track(song, artist, "", "Spotify", true, before == null ? -1 : 0, 0, "", System.currentTimeMillis());
    }

    private static final String SPLIT = "\u001f";

    private record Answer(int code, String text) {}

    /** Starts a program directly, never through a shell. Null if it is not installed. */
    private static Answer run(int seconds, boolean errors, List<String> command) throws IOException, InterruptedException {
        ProcessBuilder builder = new ProcessBuilder(command);
        if (errors) builder.redirectErrorStream(true);
        else builder.redirectError(ProcessBuilder.Redirect.DISCARD);
        Process process;
        try {
            process = builder.start();
        } catch (IOException e) {
            return null;
        }
        // Its output ends when it does, and this makes sure that it does.
        CompletableFuture.delayedExecutor(seconds, TimeUnit.SECONDS).execute(process::destroyForcibly);
        process.getOutputStream().close();
        String text = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return new Answer(process.waitFor(), text);
    }

    /** One line: status, place, length, app, artist, title, album, cover. unit: how many of the numbers make a millisecond. */
    static Track parse(String line, int unit) {
        String[] part = line.split("\\R", 2)[0].split(SPLIT, -1);
        if (part.length < 8 || part[5].isBlank() || part[0].equals("Stopped")) return null;
        return new Track(part[5], part[4], part[6], part[3], part[0].equals("Playing"), millis(part[1], unit, -1), millis(part[2], unit, 0),
            part[7], System.currentTimeMillis());
    }

    private static long millis(String s, int unit, long missing) {
        try {
            return Long.parseLong(s) / unit;
        } catch (NumberFormatException e) {
            return missing;
        }
    }

    /** Linux: any player that speaks MPRIS, through playerctl with fixed arguments. */
    private static final class Playerctl implements Player {
        private static final String FORMAT = String.join(SPLIT, "{{status}}", "{{position}}", "{{mpris:length}}",
            "{{playerName}}", "{{artist}}", "{{title}}", "{{album}}", "{{mpris:artUrl}}");

        private static String ask(String... arguments) throws IOException, InterruptedException {
            List<String> command = new ArrayList<>(List.of("playerctl"));
            command.addAll(List.of(arguments));
            Answer answer = run(3, false, command);
            if (answer == null) throw new MissingPlayer("Install playerctl to see your music here");
            return answer.text;
        }

        @Override public Track read(Track before) throws IOException, InterruptedException { return parse(ask("metadata", "--format", FORMAT), 1000); }
        @Override public void send(Command command) throws IOException, InterruptedException { ask(command.word); }
        @Override public boolean seeks() { return true; }
        @Override public void seek(long ms) throws IOException, InterruptedException {
            ask("position", String.format(Locale.ROOT, "%.2f", ms / 1000.0));
        }
    }

    /**
     * macOS: Spotify and Apple Music by AppleScript. Only an app that is already open is spoken to, as asking for another
     * would open it, or a window that looks for it. macOS itself asks once whether the game may do this.
     */
    private static final class Mac implements Player {
        /** Read in one go. Numbers are whole milliseconds: AppleScript writes others the way the user's country does. */
        private static final String READ = """
            if application "$APP" is not running then return ""
            set aquaSplit to character id 31
            tell application "$APP"
                if player state is stopped then return ""
                set aquaState to "Paused"
                if player state is playing then set aquaState to "Playing"
                set aquaPlace to -1
                set aquaLength to 0
                set aquaCover to ""
                try
                    set aquaPlace to (player position * 1000) as integer
                end try
                try
                    set aquaLength to (duration of current track) $LENGTH
                end try
                $COVER
                return aquaState & aquaSplit & aquaPlace & aquaSplit & aquaLength & aquaSplit & "$NAME" & aquaSplit & (artist of current track) & aquaSplit & (name of current track) & aquaSplit & (album of current track) & aquaSplit & aquaCover
            end tell
            """;
        private static final String COVER = """
            try
                    set aquaCover to artwork url of current track
                end try""";

        private enum App {
            SPOTIFY("Spotify", "Spotify", "as integer", COVER), MUSIC("Music", "Apple Music", "* 1000 as integer", "");

            final String app, program, read;

            App(String app, String name, String length, String cover) {
                this.app = app;
                program = "/" + app + ".app/Contents/MacOS/" + app;
                read = READ.replace("$APP", app).replace("$NAME", name).replace("$LENGTH", length).replace("$COVER", cover);
            }
        }

        private App current;

        /** What the script says, or null if the app was closed meanwhile. */
        private static String ask(String script) throws IOException, InterruptedException {
            // Long enough to answer the question macOS puts the first time.
            Answer answer = run(45, true, List.of("/usr/bin/osascript", "-e", script));
            if (answer == null) throw new MissingPlayer("macOS has no osascript here");
            if (answer.code == 0) return answer.text;
            if (answer.text.contains("(-1743)")) throw new MissingPlayer("Allow it in Privacy & Security > Automation");
            // Not running, connection lost, nothing there to tell about.
            if (answer.text.contains("(-600)") || answer.text.contains("(-609)") || answer.text.contains("(-1728)")) return null;
            throw new IOException("osascript: " + answer.text.strip());
        }

        @Override public Track read(Track before) throws IOException, InterruptedException {
            Set<App> open = EnumSet.noneOf(App.class);
            ProcessHandle.allProcesses().forEach(p -> {
                String path = p.info().command().orElse("");
                for (App app : App.values()) if (path.endsWith(app.program)) open.add(app);
            });
            Track found = null;
            App from = null;
            for (App app : open) {
                String line = ask(app.read);
                Track track = line == null ? null : parse(line, 1);
                // The one that plays; if none does, the one shown before.
                if (track == null || found != null && !(track.playing && !found.playing) && !(app == current && track.playing == found.playing)) continue;
                found = track;
                from = app;
            }
            current = from;
            return found;
        }

        private void tell(String what) throws IOException, InterruptedException {
            if (current != null) ask("if application \"" + current.app + "\" is running then tell application \"" + current.app + "\" to " + what);
        }

        @Override public void send(Command command) throws IOException, InterruptedException { tell(command.script); }
        @Override public boolean seeks() { return true; }
        @Override public void seek(long ms) throws IOException, InterruptedException {
            tell("set player position to " + String.format(Locale.ROOT, "%.2f", ms / 1000.0));
        }
    }
}
