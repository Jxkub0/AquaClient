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
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Timed lyrics from lrclib.net, a free public library. It is told the song and the artist and nothing else. From 55N Client. */
final class Lyrics {
    /** At time ms from the start. */
    record Line(long time, String text) {}
    /** seconds: how long the song is, 0 if unknown. */
    record Song(List<Line> lines, long seconds) {}

    private static final String API = "https://lrclib.net/api/";
    private static final Pattern TIME = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)]");
    private static final Song NONE = new Song(List.of(), 0);
    private static final int KEEP = 200;
    private static final Map<String, Song> FOUND = new ConcurrentHashMap<>();
    private static HttpClient http;

    private Lyrics() {}

    /** Null while still looking. The look-up runs on its own thread. */
    static Song of(Media.Track track) {
        String key = track.key();
        Song song = FOUND.get(key);
        if (song != null) return song == PENDING ? null : song;
        if (FOUND.size() > KEEP) FOUND.clear();
        FOUND.put(key, PENDING);
        Thread.ofVirtual().name("aqua-lyrics").start(() -> {
            Song result = NONE;
            try {
                result = look(track);
            } catch (IOException | RuntimeException e) {
                System.err.println("[Aqua] no lyrics: " + e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            FOUND.put(key, result);
        });
        return null;
    }

    private static final Song PENDING = new Song(List.of(), 0);

    static int at(List<Line> lines, long ms) {
        int found = -1;
        while (found + 1 < lines.size() && lines.get(found + 1).time <= ms) found++;
        return found;
    }

    private static Song look(Media.Track track) throws IOException, InterruptedException {
        String artist = track.artist().split(",|&| feat\\.| ft\\.| x ")[0].strip();
        String query = "?artist_name=" + enc(artist.isEmpty() ? track.artist() : artist) + "&track_name=" + enc(track.title());
        String exact = query + (track.album().isEmpty() ? "" : "&album_name=" + enc(track.album()))
            + (track.duration() > 0 ? "&duration=" + Math.round(track.duration() / 1000.0) : "");
        if (get("get" + exact) instanceof JsonObject o && parse(o) instanceof Song song && !song.lines.isEmpty()) return song;
        if (get("search" + query) instanceof JsonArray all)
            for (JsonElement one : all)
                if (one instanceof JsonObject o && parse(o) instanceof Song song && !song.lines.isEmpty()) return song;
        return NONE;
    }

    private static JsonElement get(String path) throws IOException, InterruptedException {
        if (http == null) http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
        HttpResponse<String> answer = http.send(HttpRequest.newBuilder(URI.create(API + path)).timeout(Duration.ofSeconds(8))
            .header("User-Agent", "AquaClient").build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return answer.statusCode() == 200 ? JsonParser.parseString(answer.body()) : null;
    }

    static Song parse(JsonObject song) {
        long seconds = song.get("duration") instanceof JsonElement d && d.isJsonPrimitive() ? Math.round(d.getAsDouble()) : 0;
        if (!(song.get("syncedLyrics") instanceof JsonElement synced) || !synced.isJsonPrimitive()) return NONE;
        List<Line> lines = new ArrayList<>();
        for (String raw : synced.getAsString().split("\n")) {
            Matcher m = TIME.matcher(raw);
            List<Long> times = new ArrayList<>();
            int end = 0;
            for (; m.find() && m.start() == end; end = m.end())
                times.add(Math.round((Integer.parseInt(m.group(1)) * 60 + Double.parseDouble(m.group(2))) * 1000));
            String text = raw.substring(end).strip();
            for (long t : times) lines.add(new Line(t, text));
        }
        lines.sort(Comparator.comparingLong(Line::time));
        return new Song(List.copyOf(lines), seconds);
    }

    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }
}
