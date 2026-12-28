/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** 55N's music player in our glass: cover, song, buttons, progress and lyrics that fill in as they are sung. */
final class MusicHud extends HudVisual {
    private static final float PAD = 10, ART = 58, BUTTONS = 57, BAR = 22, LINE = 18, LYRICS = 3 * LINE + 8;
    private static final int COVER = 128;
    private static final Identifier COVER_ID = Identifier.fromNamespaceAndPath("aquaclient", "dynamic/cover");
    private static final Media.Track SAMPLE = new Media.Track("Song Title", "Artist", "", "", true, 60_000, 200_000, "", 0);

    private final Setting<Boolean> showArt = flag("album-art", "Show the cover, or a note if there is none.", true);
    private final Setting<Boolean> showBar = flag("progress", "Show how far the song is.", true);
    private final Setting<Boolean> showLyrics = flag("lyrics", "Show timed lyrics. Asks lrclib.net for the song by its title and artist.", true);
    private final Setting<Boolean> hideIdle = flag("hide-when-idle", "Hide it while nothing is open to play music.", false);
    private final Setting<Integer> size = count("width", "How wide it is.", 280, 220, 420);
    private final Setting<Keybind> toggle = key("play-pause", "Pauses or resumes the music.");
    private final Setting<Keybind> next = key("next", "Skips to the next song.");
    private final Setting<Keybind> previous = key("previous", "Goes back a song.");
    private final List<Setting<Keybind>> keys = List.of(toggle, next, previous);
    private final boolean[] down = new boolean[3];
    private BufferedImage shown;
    private DynamicTexture cover;
    private int line = -2;
    private long lineAt;

    MusicHud() {
        super("music-hud", "Shows the song you listen to, with its lyrics. Open the chat to use its buttons.");
        ((dev.aqua.mixin.ModuleTitle) (Object) this).aqua$setTitle("Music & Lyrics HUD");
    }

    @Override
    public void onActivate() { Media.watch(this::isActive); }

    /** Watches the three keys, which work in the game but not while a screen is open. */
    void tick() {
        if (!isActive()) return;
        for (int i = 0; i < 3; i++) {
            boolean now = isActive() && mc.gui.screen() == null && keys.get(i).get().isSet() && keys.get(i).get().isPressed();
            if (now && !down[i]) Media.send(Media.Command.values()[i]);
            down[i] = now;
        }
    }

    private static Media.Track track(boolean preview) {
        Media.Track track = Media.track;
        return track == null && preview ? SAMPLE : track;
    }

    private Lyrics.Song song(Media.Track track) {
        return showLyrics.get() && track != null && track != SAMPLE ? Lyrics.of(track) : null;
    }

    /** On Windows only the lyrics library knows how long a song is. */
    private long length(Media.Track track, Lyrics.Song song) {
        return track.duration() > 0 || song == null ? track.duration() : song.seconds() * 1000;
    }

    private boolean bar(Media.Track track, Lyrics.Song song) {
        return showBar.get() && track != null && track.now() >= 0 && length(track, song) > 0;
    }

    @Override float width(Glass p, boolean preview) { return size.get(); }

    @Override float height(boolean preview) {
        Media.Track track = track(preview);
        if (track == null && hideIdle.get()) return 0;
        Lyrics.Song song = song(track);
        return PAD * 2 + ART + (bar(track, song) ? BAR : 0) + (timed(track, song) ? LYRICS : 0);
    }

    private static boolean timed(Media.Track track, Lyrics.Song song) {
        return song != null && !song.lines().isEmpty() && track.now() >= 0;
    }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        Media.Track track = track(mc.gui.screen() instanceof HudEditorScreen);
        panel(p, x, y, w, h, 14);
        float left = x + PAD;
        if (showArt.get()) {
            art(p, left, y + PAD);
            left += ART + 10;
        }
        float right = x + w - PAD;
        if (track == null) {
            String why = Media.problem;
            HudOverlay.text(p, "Nothing playing", left, y + PAD + 20, 15, Theme.text());
            p.label(why == null ? "Play something in your music app" : why, left, y + PAD + 40, 12, Theme.dim(), right - left);
            return;
        }
        Lyrics.Song song = song(track);
        scrolling(p, track.title(), left, y + PAD + 9, 15, Theme.text(), right - left);
        scrolling(p, track.artist().isEmpty() ? track.app() : track.artist(), left, y + PAD + 28, 12, Theme.dim(), right - left);
        buttons(p, x, y, track.playing());
        equalizer(p, right, y + BUTTONS, track.playing());
        float top = y + PAD + ART;
        if (bar(track, song)) {
            progress(p, x, top + BAR / 2 + 3, w, Math.max(0, track.now()), length(track, song));
            top += BAR;
        }
        if (timed(track, song)) lyrics(p, song.lines(), track.now(), x + PAD, top + 4, w - 2 * PAD);
    }

    /** The song's cover on a texture of its own, scaled once and replaced when the song changes. */
    private void art(Glass p, float x, float y) {
        BufferedImage now = Media.art;
        if (now != shown) {
            shown = now;
            if (now != null) upload(now);
        }
        if (now != null) {
            p.g.pose().pushMatrix();
            p.g.pose().translate(x, y);
            p.g.pose().scale(ART / COVER, ART / COVER);
            p.g.blit(RenderPipelines.GUI_TEXTURED, COVER_ID, 0, 0, 0, 0, COVER, COVER, COVER, COVER, Theme.alpha(0xFFFFFFFF, p.alpha));
            p.g.pose().popMatrix();
            p.box(x, y, ART, ART, 0, 0, Theme.specular());
            return;
        }
        p.box(x, y, ART, ART, 10, Theme.pill(), Theme.specular());
        int note = Theme.alpha(Theme.text(), 0.85f);
        p.box(x + 18, y + 35, 12, 10, 5, note, 0);
        p.box(x + 28, y + 15, 2.5f, 25, 1, note, 0);
        p.box(x + 28, y + 15, 11, 4, 2, note, 0);
    }

    private void upload(BufferedImage image) {
        BufferedImage small = new BufferedImage(COVER, COVER, BufferedImage.TYPE_INT_ARGB);
        var g = small.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(image, 0, 0, COVER, COVER, null);
        g.dispose();
        if (cover == null) {
            cover = new DynamicTexture(() -> "Aqua cover", new NativeImage(COVER, COVER, false));
            mc.getTextureManager().register(COVER_ID, cover);
        }
        for (int y = 0; y < COVER; y++)
            for (int x = 0; x < COVER; x++) cover.getPixels().setPixel(x, y, small.getRGB(x, y));
        cover.upload();
    }

    private float button(int i) { return (showArt.get() ? PAD + ART + 10 : PAD) + 13 + i * 30; }

    private void buttons(Glass p, float x, float y, boolean playing) {
        float cy = y + BUTTONS;
        for (int i = 0; i < 3; i++) {
            float cx = x + button(i), r = i == 1 ? 12 : 10;
            if (i == 1) p.glow(cx - r, cy - r, 2 * r, 2 * r, r, Theme.accent(), 2);
            p.box(cx - r, cy - r, 2 * r, 2 * r, r, i == 1 ? Theme.active() : Theme.pill(), i == 1 ? Theme.specular() : Theme.edge());
            int ink = Theme.text();
            if (i == 1 && playing) {
                p.box(cx - 4, cy - 5, 3, 10, 1, ink, 0);
                p.box(cx + 1, cy - 5, 3, 10, 1, ink, 0);
            } else if (i == 1) triangle(p, cx - 3, cy, 8, 5, 1, ink);
            else {
                int side = i - 1;
                triangle(p, cx - 4 * side, cy, 6, 4, side, ink);
                p.box(side > 0 ? cx + 2.5f : cx - 4, cy - 4, 1.5f, 8, 0, ink, 0);
            }
        }
    }

    /** Pointing to the right for side 1, else to the left. x is its flat end. */
    private static void triangle(Glass p, float x, float cy, int length, float half, int side, int color) {
        for (int i = 0; i < length * 2; i++) {
            float at = i / 2f, high = half * (1 - at / length);
            p.box(side > 0 ? x + at : x - at - 0.5f, cy - high, 0.5f, high * 2, 0, color, 0);
        }
    }

    private static void equalizer(Glass p, float right, float cy, boolean playing) {
        long now = System.currentTimeMillis();
        for (int i = 0; i < 5; i++) {
            float level = playing ? 0.25f + 0.75f * (float) Math.abs(Math.sin(now / (170.0 + i * 41) + i * 1.9)) : 0.2f, high = 14 * level;
            p.box(right - 24 + i * 5, cy - high / 2, 3, high, 1.5f, Theme.alpha(Theme.blend(Theme.orbA(), Theme.orbB(), i / 4f), playing ? 0.9f : 0.5f), 0);
        }
    }

    private static final float TIMES = 38;

    private void progress(Glass p, float x, float cy, float w, long position, long length) {
        float from = x + PAD + TIMES, wide = w - 2 * (PAD + TIMES), done = Math.clamp((float) position / length, 0f, 1f);
        HudOverlay.text(p, time(position), x + PAD, cy, 11, Theme.dim());
        String total = time(length);
        HudOverlay.text(p, total, x + w - PAD - p.textWidth(total, 11), cy, 11, Theme.dim());
        p.box(from, cy - 2, wide, 4, 2, Theme.pill(), 0);
        if (done > 0) p.box(from, cy - 2, Math.max(4, wide * done), 4, 2, Theme.alpha(Theme.accent(), 0.85f), 0);
        p.box(from + wide * done - 4, cy - 4, 8, 8, 4, Theme.WHITE, 0);
    }

    private void lyrics(Glass p, List<Lyrics.Line> lines, long position, float x, float top, float w) {
        int now = Lyrics.at(lines, position);
        if (now != line) {
            // Only the step to the next line slides; a jump just changes it.
            lineAt = now == line + 1 ? System.currentTimeMillis() : 0;
            line = now;
        }
        float left = 1 - Math.clamp((System.currentTimeMillis() - lineAt) / 320f, 0f, 1f), in = 1 - left * left * left;
        p.box(x, top - 3, w, 1, 0, Theme.edge(), 0);
        p.g.enableScissor((int) x, (int) top, (int) Math.ceil(x + w), (int) (top + 3 * LINE + 2));
        for (int row = -2; row <= 1; row++) {
            int i = now + row;
            if (i < 0 && row != 0 || i >= lines.size()) continue;
            float cy = top + LINE * (1.5f + row + 1 - in);
            String text = i < 0 || lines.get(i).text().isEmpty() ? "· · ·" : lines.get(i).text();
            if (row != 0) {
                p.line(text, x, cy, 13, Theme.alpha(Theme.dim(), 0.7f * (row == -2 ? left : row == 1 ? in : 1)), w);
                continue;
            }
            float sung = i < 0 ? 0 : sung(lines, i, position), full = p.textWidth(text, 15);
            float at = x - Math.max(0, Math.min(full - w, full * sung - w * 0.4f));
            HudOverlay.text(p, text, at, cy, 15, Theme.dim());
            if (sung <= 0) continue;
            p.g.enableScissor((int) x, (int) top, (int) Math.ceil(Math.min(x + w, at + full * sung)), (int) (top + 3 * LINE + 2));
            p.text(text, at, cy, 15, Theme.blend(Theme.text(), 0xFF000000 | Theme.accent(), 0.6f));
            p.g.disableScissor();
        }
        p.g.disableScissor();
    }

    /** 55N's guess at how much of a line has been sung. */
    private static float sung(List<Lyrics.Line> lines, int i, long position) {
        long start = lines.get(i).time();
        float takes = 700 + lines.get(i).text().length() * 85;
        if (i + 1 < lines.size()) takes = Math.min(takes, (lines.get(i + 1).time() - start) * 0.92f);
        return Math.clamp((position - start) / Math.max(1, takes), 0f, 1f);
    }

    /** Text that is too long wanders to its end and back. */
    private static void scrolling(Glass p, String s, float x, float cy, float px, int color, float max) {
        float over = p.textWidth(s, px) - max;
        if (over <= 0) {
            HudOverlay.text(p, s, x, cy, px, color);
            return;
        }
        double travel = over / 30, hold = 1.5, t = System.currentTimeMillis() / 1000.0 % ((hold + travel) * 2);
        double at = Math.clamp(t < hold + travel ? (t - hold) / travel : 1 - (t - 2 * hold - travel) / travel, 0, 1);
        p.g.enableScissor((int) x, (int) (cy - px), (int) Math.ceil(x + max), (int) (cy + px));
        HudOverlay.text(p, s, x - (float) (over * at * at * (3 - 2 * at)), cy, px, color);
        p.g.disableScissor();
    }

    private static String time(long ms) { return ms / 60_000 + ":" + String.format("%02d", ms / 1000 % 60); }

    /** A click at x, y inside the widget at scale 1. */
    boolean click(float x, float y) {
        Media.Track track = Media.track;
        if (track == null) return false;
        Media.Command[] order = {Media.Command.PREVIOUS, Media.Command.TOGGLE, Media.Command.NEXT};
        for (int i = 0; i < 3; i++)
            if (Math.hypot(x - button(i), y - BUTTONS) <= 13) {
                Media.send(order[i]);
                return true;
            }
        Lyrics.Song song = song(track);
        float from = PAD + TIMES, wide = size.get() - 2 * from;
        if (!Media.seeks() || !bar(track, song) || Math.abs(y - (PAD + ART + BAR / 2 + 3)) > 8 || x < from || x > from + wide) return false;
        Media.seek((long) ((x - from) / wide * length(track, song)));
        return true;
    }
}
