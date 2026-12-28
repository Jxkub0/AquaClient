/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.Blaze3D;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.state.gui.PanoramaRenderState;

/** The screenshots you took with F2, and the panoramas behind the title screen. What it shows leaves memory with it. */
final class GalleryScreen extends GlassScreen {
    /** One file, and what is written under it. */
    private record Shot(Path file, String name, String when, String size) {}

    private static final float X = 142, Y = 130, W = 1004, H = 528, GAP = 12;
    private static final int COLUMNS = 4, ROWS = 3, PER = COLUMNS * ROWS;
    private static final float CELL_W = (W - GAP * (COLUMNS - 1)) / COLUMNS, CELL_H = 139, TOP = Y + 46;
    static final Path DIR = FabricLoader.getInstance().getGameDir().resolve("screenshots");

    /** Where Escape leads to; null for the game. */
    private final Screen back;
    private boolean panoramas;
    private final Pictures small = new Pictures(480, 270);
    private Pictures large;
    /** Null until the folder was read. */
    private volatile List<Shot> shots;
    private volatile String problem = "";
    private int page, pages = 1;
    /** What is shown in full, or null for the overview. */
    private Shot open;
    private Panoramas.Panorama look;
    private String asking = "";
    private EditBox name;
    private float spin;
    private boolean ready;

    GalleryScreen(Screen back, boolean panoramas) {
        this.back = back;
        this.panoramas = panoramas;
        animateOpen();
        read();
        Panoramas.refresh();
    }

    /** From a key or another screen: back leads there again. */
    static void show(boolean panoramas) {
        Screen now = net.minecraft.client.Minecraft.getInstance().gui.screen();
        net.minecraft.client.Minecraft.getInstance().gui.setScreen(new GalleryScreen(now instanceof GalleryScreen old ? old.back : now, panoramas));
    }

    @Override
    protected void init() {
        name = input(name, "Name of the panorama", Panoramas.MAX_NAME);
        if (look != null) Panoramas.preview(look.folder());
    }

    // ---- the folder ----
    private void read() { Pictures.READER.execute(() -> shots = list()); }

    private List<Shot> list() {
        record Found(Path file, long at, long size) {}
        List<Found> found = new ArrayList<>();
        problem = "";
        if (Files.isDirectory(DIR)) try (Stream<Path> files = Files.list(DIR)) {
            for (Path file : files.toList()) {
                if (!file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png")) continue;
                BasicFileAttributes about = Files.readAttributes(file, BasicFileAttributes.class);
                if (about.isRegularFile()) found.add(new Found(file, about.lastModifiedTime().toMillis(), about.size()));
            }
        } catch (IOException | RuntimeException e) {
            problem = "Your screenshots can't be read: " + Disk.reason(e);
        }
        found.sort(java.util.Comparator.comparingLong(Found::at).reversed());
        DateTimeFormatter date = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT);
        List<Shot> out = new ArrayList<>(found.size());
        for (Found f : found) {
            String file = f.file.getFileName().toString();
            out.add(new Shot(f.file, file.substring(0, file.length() - 4), date.format(Instant.ofEpochMilli(f.at).atZone(ZoneId.systemDefault())),
                f.size < 1 << 20 ? Math.max(1, f.size >> 10) + " KB" : Readouts.say("%.1f MB", f.size / 1048576.0)));
        }
        return out;
    }

    static void openFolder(Path folder) {
        try {
            Files.createDirectories(folder);
            Blaze3D.openPath(folder);
        } catch (IOException | RuntimeException e) {
            Toasts.push("gallery", "Folder can't be opened: " + Disk.reason(e), Toasts.Kind.BAD);
        }
    }

    private void copy(Shot shot) {
        ClipImage.put(shot.file, failed -> Toasts.push("copied", failed == null ? "Picture copied" : "Not copied: " + failed, failed == null ? Toasts.Kind.GOOD : Toasts.Kind.BAD));
    }

    private void delete(Shot shot) {
        int at = shots.indexOf(shot);
        Pictures.READER.execute(() -> {
            String failed = null;
            try {
                Files.delete(shot.file);
            } catch (IOException | RuntimeException e) {
                failed = Disk.reason(e);
            }
            String said = failed;
            shots = list();
            minecraft.execute(() -> {
                small.forget(shot.file);
                Toasts.push("gallery", said == null ? "Screenshot deleted" : "Not deleted: " + said, said == null ? Toasts.Kind.GOOD : Toasts.Kind.BAD);
                if (open == shot && said == null) show(shots.isEmpty() ? null : shots.get(Math.clamp(at, 0, shots.size() - 1)));
            });
        });
    }

    // ---- what is shown ----
    private void show(Shot shot) {
        if (large != null) large.close();
        large = shot == null ? null : new Pictures(Math.max(1280, minecraft.getWindow().getWidth()), Math.max(720, minecraft.getWindow().getHeight()));
        open = shot;
        asking = "";
    }

    private void show(Panoramas.Panorama p) {
        look = p;
        asking = "";
        setFocused(null);
        Panoramas.preview(p == null ? null : p.folder());
        if (p != null) name.setValue(p.name());
    }

    private void step(int by) {
        List<Shot> all = shots;
        if (all == null || all.size() < 2) return;
        int at = Math.floorMod(all.indexOf(open) + by, all.size());
        show(all.get(at));
        page = at / PER;
    }

    private void leaf(int by) { page = Math.clamp(page + by, 0, pages - 1); }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (look == null || Shots.hiding()) super.extractBackground(graphics, mouseX, mouseY, delta);
    }

    @Override
    protected void draw() {
        ready = true;
        small.begin();
        if (large != null) large.begin();
        if (look != null) preview();
        else {
            brand(644, 68, 48, MenuText.GALLERY_TITLE.show(), MenuText.GALLERY_LINE.show());
            orb(X + 110, Y + 90, 220, Theme.orbA());
            orb(X + W - 100, Y + H - 110, 220, Theme.orbB());
            box(X - 16, Y - 14, W + 32, H + 28, 18, Theme.panel(), Theme.edge());
            if (open != null) viewer();
            else if (panoramas) panoramas();
            else screenshots();
        }
        if (!asking.isEmpty()) ask();
    }

    private void top(String about) {
        button(X, Y, 130, 30, "Screenshots", !panoramas, () -> tab(false));
        button(X + 138, Y, 130, 30, "Panoramas", panoramas, () -> tab(true));
        line(about, X + 284, Y + 16, 13, Theme.dim(), 440);
        button(X + W - 262, Y, 124, 30, "Open Folder", false, () -> openFolder(panoramas ? Panoramas.DIR : DIR));
        button(X + W - 130, Y, 130, 30, back == null ? "Close" : "Back", false, this::onClose);
    }

    private void tab(boolean now) {
        panoramas = now;
        page = 0;
    }

    private void foot(String hint, int count) {
        pages = Math.max(1, (count + PER - 1) / PER);
        page = Math.min(page, pages - 1);
        float foot = Y + H - 16;
        line(hint, X, foot, 13, Theme.dim(), 380);
        if (pages < 2) return;
        button(544, foot - 14, 60, 28, "‹", false, () -> leaf(-1));
        centered((page + 1) + " / " + pages, 644, foot, 14, Theme.text());
        button(684, foot - 14, 60, 28, "›", false, () -> leaf(1));
    }

    private static float cellX(int i) { return X + i % COLUMNS * (CELL_W + GAP); }
    private static float cellY(int i) { return TOP + i / COLUMNS * (CELL_H + 9); }

    /** A pane with a picture on it. */
    private void cell(int i, String key, Path file, String title, String under, boolean lit, Runnable pick) {
        float x = cellX(i), y = cellY(i), over = hover("card", key, x, y, CELL_W, CELL_H);
        if (lit) glow(x, y, CELL_W, CELL_H, 12, Theme.accent());
        box(x, y, CELL_W, CELL_H, 12, Theme.blend(Theme.pill(), Theme.active(), lit ? 0.8f : over * 0.6f), Theme.blend(Theme.edge(), Theme.specular(), lit ? 1 : over * 0.6f));
        if (file != null && !small.draw(glass, file, x + 7, y + 7, CELL_W - 14, CELL_H - 34, frameMs())) {
            String failed = small.of(file).problem;
            fitted(failed == null ? "…" : failed, x + CELL_W / 2, y + CELL_H / 2 - 12, 13, Theme.faint(), CELL_W - 30);
        }
        float wide = under.isEmpty() ? 0 : textWidth(under, 11);
        line(title, x + 12, y + CELL_H - 14, 13, Theme.text(), CELL_W - 30 - wide);
        if (wide > 0) text(under, x + CELL_W - 12 - wide, y + CELL_H - 14, 11, Theme.dim());
        click(x, y, CELL_W, CELL_H, pick);
    }

    private void screenshots() {
        List<Shot> all = shots;
        top(all == null ? "Looking..." : !problem.isEmpty() ? problem : all.isEmpty() ? "" : all.size() + (all.size() == 1 ? " picture" : " pictures"));
        foot("Click a picture to see it in full", all == null ? 0 : all.size());
        if (all == null) return;
        if (all.isEmpty()) {
            centered("No screenshots yet", 644, 380, 20, Theme.text());
            centered("Press F2 in the game to take one", 644, 408, 14, Theme.dim());
        }
        for (int i = 0; i < PER && page * PER + i < all.size(); i++) {
            Shot shot = all.get(page * PER + i);
            cell(i, shot.name, shot.file, shot.name, "", false, () -> show(shot));
        }
    }

    private void viewer() {
        Shot shot = open;
        List<Shot> all = shots;
        Pictures.Picture picture = large.of(shot.file);
        line(shot.name, X, Y + 9, 17, Theme.text(), 560);
        line(shot.when + " • " + shot.size + (picture.width > 0 ? " • " + picture.width + " × " + picture.height : ""), X, Y + 29, 12, Theme.dim(), 560);
        button(X + W - 130, Y, 130, 30, "All Pictures", false, () -> show((Shot) null));
        if (all != null && all.size() > 1) {
            button(X + W - 262, Y, 58, 30, "‹", false, () -> step(-1));
            button(X + W - 196, Y, 58, 30, "›", false, () -> step(1));
        }
        float y = Y + 46, h = H - 92;
        box(X, y, W, h, 12, Theme.pill(), Theme.edge());
        // The small one stands in until the large one is there.
        if (!picture.ready() && picture.problem == null) small.draw(glass, shot.file, X + 6, y + 6, W - 12, h - 12, 1000);
        if (!large.draw(glass, shot.file, X + 6, y + 6, W - 12, h - 12, frameMs()) && picture.problem != null)
            centered("This picture can't be read: " + picture.problem, 644, y + h / 2, 15, Theme.faint());
        float foot = Y + H - 34, w = (W - 24) / 3;
        button(X, foot, w, 34, "Copy to Clipboard", false, () -> copy(shot));
        button(X + w + 12, foot, w, 34, "Open Folder", false, () -> openFolder(DIR));
        button(X + 2 * (w + 12), foot, w, 34, "Delete", false, () -> asking = "delete");
    }

    // ---- panoramas ----
    private void panoramas() {
        List<Panoramas.Panorama> all = Panoramas.all();
        String now = Config.data.panorama;
        top(all.isEmpty() ? "Your own world behind the title screen" : all.size() + " saved • the lit one is behind your title screen");
        foot("Click one to look around in it", all.size() + 2);
        for (int i = 0; i < PER && page * PER + i < all.size() + 2; i++) {
            int at = page * PER + i;
            if (at == 0) {
                cell(i, "+", null, "New Panorama", "", false, this::askCapture);
                centered("+", cellX(i) + CELL_W / 2, cellY(i) + 52, 40, Theme.text());
            } else if (at == 1) {
                cell(i, "vanilla", null, "Minecraft's Own", now.isEmpty() ? "in use" : "", now.isEmpty(), () -> Panoramas.use(""));
                icon("World", cellX(i) + CELL_W / 2 - 7, cellY(i) + 54, Theme.text());
            } else {
                Panoramas.Panorama p = all.get(at - 2);
                boolean used = p.folder().equals(now);
                cell(i, p.folder(), p.file(0), p.name(), used ? "in use" : "", used, () -> show(p));
            }
        }
    }

    private void askCapture() { asking = "capture"; }

    /** The panorama itself, all around, with a strip of glass at the bottom. */
    private void preview() {
        Panoramas.Panorama p = look;
        if (!dragging()) spin = net.minecraft.util.Mth.wrapDegrees(spin + frameMs() * 0.004f);
        minecraft.gameRenderer.gameRenderState().guiRenderState.panoramaRenderState = new PanoramaRenderState(-spin);
        float[] from = grab;
        drag(viewX(), viewY(), viewWidth(), viewHeight(), (x, y) -> {
            if (from[0] >= 0) spin = net.minecraft.util.Mth.wrapDegrees(spin - (x - from[0]) * 0.12f);
            from[0] = x;
        });
        if (!dragging()) from[0] = -1;
        brand(644, 68, 48, MenuText.GALLERY_TITLE.show(), MenuText.GALLERY_LINE.show());
        float x = X + 60, y = 610, w = W - 120;
        orb(x + 80, y + 30, 120, Theme.orbA());
        orb(x + w - 80, y + 30, 120, Theme.orbB());
        glow(x, y, w, 74, 18, Theme.accent());
        box(x, y, w, 74, 18, Theme.popup(), Theme.specular());
        click(x, y, w, 74, () -> {});
        boolean used = p.folder().equals(Config.data.panorama);
        String typed = Panoramas.clean(name.getValue());
        boolean renamed = !typed.isEmpty() && !typed.equals(p.name());
        field(name, "Name...", x + 16, y + 20, 250, 34, 15);
        button(x + 274, y + 20, 90, 34, "Rename", renamed, this::rename);
        button(x + 376, y + 20, 220, 34, used ? "On Your Title Screen" : "Use on Title Screen", used, () -> {
            Panoramas.use(used ? "" : p.folder());
            Toasts.push("panorama", used ? "Minecraft's own panorama is back" : "\"" + p.name() + "\" is behind your title screen now", Toasts.Kind.GOOD);
        });
        button(x + 608, y + 20, 116, 34, "Delete", false, () -> asking = "forget");
        button(x + 736, y + 20, w - 752, 34, "All Panoramas", false, () -> show((Panoramas.Panorama) null));
    }

    private final float[] grab = {-1};

    private void rename() {
        String to = Panoramas.clean(name.getValue());
        Panoramas.Panorama p = look;
        setFocused(null);
        if (p == null || to.isEmpty() || to.equals(p.name())) return;
        look = new Panoramas.Panorama(p.folder(), to);
        Panoramas.rename(p, to, failed -> Toasts.push("panorama", failed == null ? "Renamed to \"" + to + "\"" : "Not renamed: " + failed, failed == null ? Toasts.Kind.GOOD : Toasts.Kind.BAD));
    }

    /** Behind the question whether to go on: the world, in a few seconds, from all sides. */
    private void capture() {
        String no = PanoramaShot.problem();
        if (no != null) return;
        int number = Panoramas.all().size() + 1;
        minecraft.gui.setScreen(null);
        PanoramaShot.start(sides -> Panoramas.save(sides, "Panorama " + number, made -> {
            if (made == null) return;
            Toasts.push("panorama", "Panorama saved", Toasts.Kind.GOOD);
            // Whoever is doing something else by now is not disturbed.
            if (net.minecraft.client.Minecraft.getInstance().gui.screen() != null || Panic.hidden()) return;
            GalleryScreen gallery = new GalleryScreen(null, true);
            net.minecraft.client.Minecraft.getInstance().gui.setScreen(gallery);
            gallery.show(made);
        }));
    }

    // ---- questions ----
    private void ask() {
        blockBelow();
        box(viewX(), viewY(), viewWidth(), viewHeight(), 0, 0x70101820, 0);
        click(viewX(), viewY(), viewWidth(), viewHeight(), () -> {});
        boolean taking = asking.equals("capture");
        float w = 480, h = taking ? 236 : 150, x = 644 - w / 2, y = 362 - h / 2;
        orb(x + 60, y + 40, 90, Theme.orbA());
        orb(x + w - 60, y + h - 40, 90, Theme.orbB());
        glow(x, y, w, h, 18, Theme.accent());
        box(x, y, w, h, 18, Theme.popup(), Theme.specular());
        float foot = y + h - 48;
        button(x + 16, foot, 218, 34, "Cancel", false, () -> asking = "");
        if (taking) {
            String no = PanoramaShot.problem();
            fitted("New Panorama", 644, y + 28, 20, Theme.text(), w - 40);
            fitted("Works in your own worlds and on any server.", 644, y + 58, 14, Theme.dim(), w - 40);
            fitted("Only your camera turns, for a few seconds. Nothing is sent to the server.", 644, y + 78, 14, Theme.dim(), w - 40);
            fitted("You can't see what comes at you meanwhile: stand somewhere safe.", 644, y + 98, 14, Theme.dim(), w - 40);
            fitted("Moving, getting hurt or Esc stops it, and nothing is saved.", 644, y + 118, 14, Theme.dim(), w - 40);
            icon(no == null ? "On" : "Warning", 644 - textWidth(no == null ? "Ready" : no, 14) / 2 - 20, y + 150, no == null ? Theme.CHECK : Theme.AMBER);
            centered(no == null ? "Ready" : no, 644 + 2, y + 150, 14, Theme.text());
            button(x + 246, foot, 218, 34, "Take Panorama", no == null, this::capture);
            return;
        }
        boolean shot = asking.equals("delete");
        fitted(shot ? "Delete This Screenshot?" : "Delete This Panorama?", 644, y + 30, 20, Theme.text(), w - 40);
        fitted("\"" + (shot ? open.name : look.name()) + "\" will be gone for good.", 644, y + 64, 14, Theme.dim(), w - 40);
        button(x + 246, foot, 218, 34, "Delete", true, () -> {
            asking = "";
            if (shot) delete(open);
            else {
                Panoramas.Panorama p = look;
                show((Panoramas.Panorama) null);
                small.forget(p.file(0));
                Panoramas.delete(p, failed -> Toasts.push("panorama", failed == null ? "Panorama deleted" : "Not deleted: " + failed, failed == null ? Toasts.Kind.GOOD : Toasts.Kind.BAD));
            }
        });
    }

    // ---- input ----
    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        int by = vertical > 0 ? -1 : vertical < 0 ? 1 : 0;
        if (!asking.isEmpty() || look != null || by == 0) return true;
        if (open != null) step(by);
        else leaf(by);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (closing()) return true;
        if (getFocused() == name) {
            if (e.key() == InputConstants.KEY_RETURN) {
                rename();
                return true;
            }
            if (!e.isEscape()) return super.keyPressed(e);
            setFocused(null);
            return true;
        }
        int by = e.key() == InputConstants.KEY_LEFT ? -1 : e.key() == InputConstants.KEY_RIGHT ? 1 : 0;
        if (asking.isEmpty() && by != 0 && look == null) {
            if (open != null) step(by);
            else leaf(by);
            return true;
        }
        if (asking.isEmpty() && open != null && e.key() == InputConstants.KEY_DELETE) {
            asking = "delete";
            return true;
        }
        if (asking.isEmpty() && open != null && e.isCopy()) {
            copy(open);
            return true;
        }
        if (ready && meteordevelopment.meteorclient.utils.misc.input.KeyBinds.OPEN_GUI.matches(e)) {
            onClose();
            return true;
        }
        return super.keyPressed(e);
    }

    /** One step back at a time. */
    @Override
    public void onClose() {
        if (closing()) return;
        if (!asking.isEmpty()) asking = "";
        else if (look != null) show((Panoramas.Panorama) null);
        else if (open != null) show((Shot) null);
        else {
            UiSounds.close();
            animateClose();
        }
    }

    @Override protected void finishClose() { minecraft.gui.setScreen(back instanceof HubScreen ? new HubScreen() : back instanceof ModHubScreen hub ? hub.again() : back); }

    @Override
    public void removed() {
        small.close();
        if (large != null) large.close();
        large = null;
        open = null;
        Panoramas.preview(null);
        super.removed();
    }
}
