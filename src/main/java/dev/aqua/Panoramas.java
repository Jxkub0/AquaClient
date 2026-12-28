/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.CubeMapTexture;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/**
 * Your own panoramas: a folder each, with the six pictures named as in a resource pack and its name in a .txt. The one
 * that is chosen turns behind the title screen instead of the game's. It is only in memory while a menu shows it.
 */
public final class Panoramas {
    static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("aqua_client_panoramas");
    static final int MAX_NAME = 32;
    private static final String NAME = "name.txt";
    /** The order in which the graphics card wants the sides. */
    private static final int[] SIDES = {1, 3, 5, 4, 0, 2};

    /** folder: the name of its folder, which stays when it gets another name. */
    record Panorama(String folder, String name) {
        Path file(int side) { return DIR.resolve(folder).resolve("panorama_" + side + ".png"); }
    }

    private static final class Cube extends CubeMapTexture {
        Cube(String folder) { super(Identifier.fromNamespaceAndPath("aquaclient", "panorama/" + Integer.toHexString(folder.hashCode()))); }
    }

    /** All there are, newest first, or null before they were looked for. */
    private static volatile List<Panorama> all;
    /** The one a menu shows for a look, whatever is chosen. */
    private static String preview;

    private static Cube cube;
    /** What the cube shows, what is being read right now and what could not be read. */
    private static String shown = "", reading = "", broken = "";
    private static long since;

    private Panoramas() {}

    // ---- the list ----
    static List<Panorama> all() {
        if (all == null) {
            all = List.of();
            refresh();
        }
        return all;
    }

    static void refresh() { Pictures.READER.execute(() -> all = look()); }

    private static List<Panorama> look() {
        List<Panorama> found = new ArrayList<>();
        if (!Files.isDirectory(DIR)) return found;
        try (Stream<Path> folders = Files.list(DIR)) {
            for (Path folder : folders.toList()) {
                boolean whole = true;
                for (int i = 0; i < 6; i++) whole &= Files.isRegularFile(folder.resolve("panorama_" + i + ".png"));
                if (whole) found.add(new Panorama(folder.getFileName().toString(), name(folder)));
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[Aqua] panoramas not listed: " + e);
        }
        found.sort(Comparator.comparing(Panorama::folder).reversed());
        return found;
    }

    private static String name(Path folder) {
        String name = "";
        try {
            if (Files.isRegularFile(folder.resolve(NAME))) name = clean(Files.readString(folder.resolve(NAME)));
        } catch (IOException | RuntimeException e) {
            System.err.println("[Aqua] a panorama's name can't be read: " + e);
        }
        return name.isEmpty() ? folder.getFileName().toString() : name;
    }

    static String clean(String name) {
        String line = name.strip().lines().findFirst().orElse("").replaceAll("\\p{Cntrl}", "").strip();
        return line.length() > MAX_NAME ? line.substring(0, MAX_NAME).strip() : line;
    }

    static Panorama find(String folder) {
        for (Panorama p : all()) if (p.folder.equals(folder)) return p;
        return null;
    }

    // ---- changing it, all away from the render thread ----
    private interface Work { void run() throws IOException; }

    /** Tells null, or what went wrong, on the render thread once the list is up to date. */
    private static void change(Work work, Consumer<String> told) {
        Pictures.READER.execute(() -> {
            String problem = null;
            try {
                work.run();
            } catch (IOException | RuntimeException e) {
                System.err.println("[Aqua] panorama: " + e);
                problem = Disk.reason(e);
            }
            all = look();
            String said = problem;
            Minecraft.getInstance().execute(() -> told.accept(said));
        });
    }

    /** Takes the pictures over and closes them. */
    static void save(NativeImage[] sides, String name, Consumer<Panorama> told) {
        String folder = "panorama-" + Util.getFilenameFormattedDateTime();
        change(() -> {
            Path to = DIR.resolve(folder);
            try {
                Files.createDirectories(to);
                for (int i = 0; i < 6; i++) sides[i].writeToFile(to.resolve("panorama_" + i + ".png"));
                Files.writeString(to.resolve(NAME), name);
            } catch (IOException | RuntimeException e) {
                remove(to);
                throw e;
            } finally {
                for (NativeImage side : sides) side.close();
            }
        }, problem -> {
            if (problem != null) Toasts.push("panorama", "Panorama not saved: " + problem, Toasts.Kind.BAD);
            told.accept(problem == null ? new Panorama(folder, name) : null);
        });
    }

    static void rename(Panorama p, String name, Consumer<String> told) { change(() -> Config.replace(DIR.resolve(p.folder).resolve(NAME), name), told); }

    static void delete(Panorama p, Consumer<String> told) {
        if (Config.data.panorama.equals(p.folder)) use("");
        change(() -> remove(DIR.resolve(p.folder)), told);
    }

    /** Only what we put there ourselves; a folder with anything else in it stays. */
    private static void remove(Path folder) throws IOException {
        for (int i = 0; i < 6; i++) Files.deleteIfExists(folder.resolve("panorama_" + i + ".png"));
        Files.deleteIfExists(folder.resolve(NAME));
        if (Files.isDirectory(folder)) try (Stream<Path> rest = Files.list(folder)) {
            if (rest.findAny().isPresent()) return;
        }
        Files.deleteIfExists(folder);
    }

    /** Behind the title screen from now on; empty for the game's own. */
    static void use(String folder) {
        Config.data.panorama = folder;
        broken = "";
        Config.save();
    }

    // ---- behind the menus ----
    static void preview(String folder) {
        preview = folder;
        if (folder != null) broken = "";
    }

    private static String wanted() { return preview != null ? preview : Panic.hidden() ? "" : Config.data.panorama; }

    /** In place of the game's own, or null for that. */
    public static AbstractTexture texture() { return cube != null && shown.equals(wanted()) ? cube : null; }

    /** True for the moment until it is read: nothing is better than another panorama that is gone right away. */
    public static boolean waits() {
        String want = wanted();
        if (want.isEmpty() || want.equals(broken) || cube != null && shown.equals(want)) return false;
        if (!reading.equals(want)) read(want);
        return System.nanoTime() - since < 3_000_000_000L;
    }

    private static void read(String folder) {
        reading = folder;
        since = System.nanoTime();
        Pictures.READER.execute(() -> {
            NativeImage image = null;
            String problem = null;
            try {
                image = stack(folder);
            } catch (IOException | RuntimeException e) {
                problem = Disk.reason(e);
            }
            NativeImage ready = image;
            String said = problem;
            Minecraft.getInstance().execute(() -> show(folder, ready, said));
        });
    }

    private static NativeImage stack(String folder) throws IOException {
        NativeImage out = null;
        try {
            for (int i = 0; i < 6; i++)
                try (InputStream in = Files.newInputStream(new Panorama(folder, "").file(SIDES[i])); NativeImage side = NativeImage.read(in)) {
                    int size = side.getWidth();
                    if (side.getHeight() != size || size > 4096 || out != null && out.getWidth() != size) throw new IOException("its pictures have to be squares of one size");
                    if (out == null) out = new NativeImage(size, size * 6, false);
                    side.copyRect(out, 0, 0, 0, i * size, size, size, false, true);
                }
            return out;
        } catch (IOException | RuntimeException e) {
            if (out != null) out.close();
            throw e;
        }
    }

    private static void show(String folder, NativeImage image, String problem) {
        if (reading.equals(folder)) reading = "";
        if (image == null) {
            broken = folder;
            System.err.println("[Aqua] panorama not shown: " + problem);
            Toasts.push("panorama", "Panorama can't be shown: " + problem, Toasts.Kind.BAD);
            return;
        }
        if (!folder.equals(wanted())) {
            image.close();
            return;
        }
        release();
        cube = new Cube(folder);
        cube.apply(new TextureContents(image, new TextureMetadataSection(true, false, MipmapStrategy.MEAN, 0)));
        shown = folder;
    }

    private static void release() {
        if (cube != null) cube.close();
        cube = null;
        shown = "";
    }

    /** In a world there is nothing to show it behind. */
    static void tick(Minecraft mc) { if (cube != null && (mc.level != null && preview == null || wanted().isEmpty())) release(); }

    static boolean loaded() { return cube != null; }
}
