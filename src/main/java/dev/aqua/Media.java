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
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import javax.imageio.ImageIO;

/**
 * What is playing. 55N asked Windows through a hidden PowerShell script; this never starts a shell. On Windows it reads the title
 * of Spotify's window and sends that window the media commands, on Linux it runs playerctl. Everything happens on one thread.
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
        TOGGLE("play-pause", 14), NEXT("next", 11), PREVIOUS("previous", 12);

        final String word;
        /** Windows' APPCOMMAND number. */
        final int code;
        Command(String word, int code) {
            this.word = word;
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
    static volatile String problem = PLAYER == null ? "Not available on this system" : null;
    private static String artOf = "";
    private static ScheduledExecutorService worker;

    private Media() {}

    private static Player player() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        return os.contains("win") && !os.contains("darwin") ? new Spotify() : os.contains("linux") ? new Playerctl() : null;
    }

    static boolean seeks() { return PLAYER != null && PLAYER.seeks(); }

    /** Looks about once a second for as long as wanted says so. */
    static synchronized void watch(BooleanSupplier wanted) {
        if (PLAYER == null || worker != null) return;
        worker = Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().daemon().name("aqua-music").factory());
        worker.scheduleWithFixedDelay(() -> {
            if (wanted.getAsBoolean()) look();
            else track = null;
        }, 0, 1, TimeUnit.SECONDS);
    }

    private static void look() {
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
            String message = e instanceof MissingPlayer ? e.getMessage() : "Could not read the player (see log)";
            if (!message.equals(problem)) System.err.println("[Aqua] music: " + e);
            problem = message;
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
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (IOException | RuntimeException | LinkageError e) {
                System.err.println("[Aqua] music command failed: " + e);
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

    /** Any player that speaks MPRIS. The arguments are fixed, and no shell is involved. */
    private static final class Playerctl implements Player {
        private static final String SPLIT = "\u001f", FORMAT = String.join(SPLIT, "{{status}}", "{{position}}", "{{mpris:length}}",
            "{{playerName}}", "{{artist}}", "{{title}}", "{{album}}", "{{mpris:artUrl}}");

        private static String run(String... arguments) throws IOException, InterruptedException {
            List<String> command = new ArrayList<>(List.of("playerctl"));
            command.addAll(List.of(arguments));
            Process process;
            try {
                process = new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start();
            } catch (IOException e) {
                throw new MissingPlayer("Install playerctl to use this");
            }
            process.getOutputStream().close();
            if (!process.waitFor(3, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IOException("playerctl does not answer");
            }
            return new String(process.getInputStream().readNBytes(1 << 16), StandardCharsets.UTF_8).strip();
        }

        @Override public Track read(Track before) throws IOException, InterruptedException {
            String[] part = run("metadata", "--format", FORMAT).split("\n", 2)[0].split(SPLIT, -1);
            if (part.length < 8 || part[5].isBlank() || part[0].equals("Stopped")) return null;
            return new Track(part[5], part[4], part[6], part[3], part[0].equals("Playing"), micros(part[1], -1), micros(part[2], 0),
                part[7], System.currentTimeMillis());
        }

        private static long micros(String s, long missing) {
            try {
                return Long.parseLong(s) / 1000;
            } catch (NumberFormatException e) {
                return missing;
            }
        }

        @Override public void send(Command command) throws IOException, InterruptedException { run(command.word); }
        @Override public boolean seeks() { return true; }
        @Override public void seek(long ms) throws IOException, InterruptedException {
            run("position", String.format(Locale.ROOT, "%.2f", ms / 1000.0));
        }
    }
}
