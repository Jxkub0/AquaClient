/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */
package dev.aqua.n55.character;

import dev.aqua.n55.Fallback;
import dev.aqua.n55.character.designs.Fox;
import dev.aqua.n55.character.designs.Frog;
import dev.aqua.n55.character.designs.Knight;
import dev.aqua.n55.character.designs.Robot;
import dev.aqua.n55.character.designs.Yuki;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CharacterLibrary {
    private static final Logger LOGGER = LoggerFactory.getLogger("Aqua");
    private static final List<CharacterDesign> BUILT_IN = List.of(new Yuki(), new Fox(), new Robot(), new Knight(), new Frog());
    private static final ExecutorService BAKER = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "Aqua character baker");
        thread.setDaemon(true);
        thread.setPriority(1);
        return thread;
    });
    private static volatile List<CharacterDesign> designs = BUILT_IN;
    private static String currentKey;
    private static CompletableFuture<CharacterModel> current;
    private static CharacterModel ready;
    private static int failedIn;
    private static final Set<String> failed = new HashSet<>();

    private CharacterLibrary() {
    }

    public static Path folder() {
        return FabricLoader.getInstance().getGameDir().resolve("aqua-client").resolve("characters");
    }

    public static List<String> refresh() {
        List<CharacterDesign> found = new ArrayList<>(BUILT_IN);
        Set<String> taken = new HashSet<>();

        for (CharacterDesign design : BUILT_IN) {
            taken.add(design.name().toLowerCase(Locale.ROOT));
        }

        Path dir = folder();
        if (Files.isDirectory(dir)) {
            List<Path> files = new ArrayList<>();

            try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.{glb,GLB}")) {
                for (Path file : stream) {
                    files.add(file);
                }
            } catch (IOException e) {
                LOGGER.warn("[Aqua] Couldn't list custom characters: {}", e.toString());
            }

            files.sort(null);

            for (Path file : files) {
                String name = file.getFileName().toString().replaceFirst("(?i)\\.glb$", "");

                while (!taken.add(name.toLowerCase(Locale.ROOT))) {
                    name = name + " (file)";
                }

                found.add(new GlbCharacter(file, name));
            }
        }

        designs = List.copyOf(found);
        failed.clear();
        forget();
        return names();
    }

    public static List<String> names() {
        List<String> names = new ArrayList<>();

        for (CharacterDesign design : designs) {
            names.add(design.name());
        }

        return names;
    }

    public static CharacterDesign byName(String name) {
        for (CharacterDesign design : designs) {
            if (design.name().equals(name)) {
                return design;
            }
        }

        return designs.get(0);
    }

    public static CharacterModel get(CharacterDesign design, CharacterDesign.Detail detail, Consumer<String> onStart, Consumer<String> onDone) {
        // New resources, new luck.
        if (failedIn != Fallback.generation()) {
            failedIn = Fallback.generation();
            failed.clear();
        }
        String key = design.name() + "|" + (design.usesDetail() ? detail.name() : "");
        if (!key.equals(currentKey)) {
            if (failed.contains(key)) {
                return null;
            }

            forget();
            currentKey = key;
            onStart.accept(design.name());
            current = CompletableFuture.supplyAsync(() -> {
                long start = System.nanoTime();

                try {
                    CharacterModel model = design.bake(detail);
                    LOGGER.info("[Aqua] Built character {} in {} ms", design.name(), (System.nanoTime() - start) / 1000000L);
                    return model;
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }, BAKER);
        }

        if (ready != null) {
            return ready;
        }

        if (current != null && current.isDone()) {
            try {
                CharacterModel model = current.join();
                model.prepare();
                ready = model;
                onDone.accept(design instanceof GlbCharacter glb ? glb.note() : null);
            } catch (Exception e) {
                Throwable cause = e.getCause() != null && e.getCause().getCause() != null ? e.getCause().getCause() : e;
                LOGGER.warn("[Aqua] Couldn't build character {}", design.name(), cause);
                failed.add(key);
                current = null;
                onDone.accept("didn't load • showing your own skin • " + (cause.getMessage() != null ? cause.getMessage() : cause.getClass().getSimpleName()));
            }

            return ready;
        } else {
            return null;
        }
    }

    /** The one in use could not be drawn: it is not tried again before the next resource reload. */
    public static void fail(CharacterModel model, RuntimeException why) {
        if (model != ready || currentKey == null) return;
        failed.add(currentKey);
        forget();
        Fallback.report("The character " + model.name() + " can't be shown", "showing your own skin", why);
    }

    public static void forget() {
        if (ready != null) {
            ready.release();
        }

        ready = null;
        current = null;
        currentKey = null;
    }
}
