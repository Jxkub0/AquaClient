/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Closeable;
import java.io.EOFException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Tells the Discord app on this computer what to show, over its local pipe. From 55N Client, less everything else it did with it:
 * this only ever sends SET_ACTIVITY, and what Discord answers is thrown away.
 */
final class DiscordIpc {
    private static final int HANDSHAKE = 0, FRAME = 1, CLOSE = 2, PING = 3, PONG = 4;
    private static final int RETRY_MS = 10_000, MAX_FRAME = 1 << 20;

    private final String application;
    private JsonObject wanted;
    private boolean changed, running = true;
    private Pipe open;

    DiscordIpc(String application) {
        this.application = application;
        Thread.ofPlatform().daemon().name("aqua-discord").start(this::run);
    }

    /** Null shows nothing. */
    synchronized void show(JsonObject activity) {
        if (Objects.equals(activity, wanted)) return;
        wanted = activity;
        changed = true;
        notifyAll();
    }

    /** Discord drops the status with the connection. */
    synchronized void stop() {
        running = false;
        notifyAll();
        if (open != null) open.close();
    }

    private void run() {
        while (true) {
            try (Pipe pipe = Pipe.connect()) {
                if (pipe != null && !session(pipe)) return;
            } catch (IOException | RuntimeException e) {
                // Discord was closed, or is still starting: look again later.
            } catch (InterruptedException e) {
                return;
            }
            synchronized (this) {
                open = null;
                try {
                    if (running) wait(RETRY_MS);
                } catch (InterruptedException e) {
                    return;
                }
                if (!running) return;
            }
        }
    }

    /** False once stopped. */
    private boolean session(Pipe pipe) throws IOException, InterruptedException {
        synchronized (this) {
            if (!running) return false;
            open = pipe;
            changed = true;
        }
        JsonObject hello = new JsonObject();
        hello.addProperty("v", 1);
        hello.addProperty("client_id", application);
        pipe.send(HANDSHAKE, hello);
        pipe.answer();
        while (true) {
            JsonObject activity;
            synchronized (this) {
                while (running && !changed) wait();
                if (!running) return false;
                activity = wanted;
                changed = false;
            }
            JsonObject arguments = new JsonObject(), command = new JsonObject();
            arguments.addProperty("pid", ProcessHandle.current().pid());
            arguments.add("activity", activity == null ? JsonNull.INSTANCE : activity);
            command.addProperty("cmd", "SET_ACTIVITY");
            command.add("args", arguments);
            command.addProperty("nonce", UUID.randomUUID().toString());
            pipe.send(FRAME, command);
            pipe.answer();
        }
    }

    private record Pipe(RandomAccessFile file, SocketChannel socket) implements Closeable {
        static Pipe connect() {
            boolean windows = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
            for (int i = 0; i < 10; i++) {
                if (windows) {
                    try {
                        return new Pipe(new RandomAccessFile("\\\\.\\pipe\\discord-ipc-" + i, "rw"), null);
                    } catch (IOException e) {
                        continue;
                    }
                }
                for (String place : new String[] {"", "app/com.discordapp.Discord/", "app/com.discordapp.DiscordCanary/", "app/dev.vencord.Vesktop/",
                    ".flatpak/com.discordapp.Discord/xdg-run/", ".flatpak/dev.vencord.Vesktop/xdg-run/", "snap.discord/"})
                    try {
                        return new Pipe(null, SocketChannel.open(UnixDomainSocketAddress.of(base() + place + "discord-ipc-" + i)));
                    } catch (IOException | RuntimeException e) {
                        // Not there; try the next one.
                    }
            }
            return null;
        }

        private static String base() {
            for (String name : new String[] {"XDG_RUNTIME_DIR", "TMPDIR", "TMP", "TEMP"}) {
                String value = System.getenv(name);
                if (value != null && !value.isEmpty()) return value.endsWith("/") ? value : value + "/";
            }
            return "/tmp/";
        }

        void send(int kind, JsonObject json) throws IOException {
            byte[] body = json.toString().getBytes(StandardCharsets.UTF_8);
            ByteBuffer frame = ByteBuffer.allocate(8 + body.length).order(ByteOrder.LITTLE_ENDIAN);
            frame.putInt(kind).putInt(body.length).put(body).flip();
            if (file != null) file.write(frame.array());
            else while (frame.hasRemaining()) socket.write(frame);
        }

        /** Waits for Discord's reply, answering pings meanwhile. */
        void answer() throws IOException {
            while (true) {
                ByteBuffer head = ByteBuffer.wrap(read(8)).order(ByteOrder.LITTLE_ENDIAN);
                int kind = head.getInt(), length = head.getInt();
                if (length < 0 || length > MAX_FRAME) throw new IOException("Bad frame from Discord");
                byte[] body = read(length);
                if (kind == CLOSE) throw new EOFException("Discord closed the connection");
                if (kind != PING) return;
                send(PONG, JsonParser.parseString(new String(body, StandardCharsets.UTF_8)).getAsJsonObject());
            }
        }

        private byte[] read(int length) throws IOException {
            byte[] bytes = new byte[length];
            if (file != null) {
                file.readFully(bytes);
                return bytes;
            }
            ByteBuffer buffer = ByteBuffer.wrap(bytes);
            while (buffer.hasRemaining()) if (socket.read(buffer) < 0) throw new EOFException("Discord is gone");
            return bytes;
        }

        @Override public void close() {
            try {
                if (file != null) file.close();
                if (socket != null) socket.close();
            } catch (IOException e) {
                // Nothing left to do with it.
            }
        }
    }
}
