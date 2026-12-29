/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;

/**
 * One addon of the browser in detail: its pictures, all of its features and what there is to know before it is
 * downloaded. The page of the addon is only asked for when the sheet opens, a picture when it comes into view, and
 * nothing of either is left once the sheet is closed.
 */
final class AddonSheet {
    private static final float X = 142, SPLIT = 574, WIDE = 420, TOP = 346, BOTTOM = 662, SHOTS = 206, ROW = 46, HEAD = 26;

    /** feature: null for a headline (then about is how many follow) and for what can't be had by itself. */
    private record Row(String title, String about, Features.Feature feature, boolean head) {}

    /** What is found on the page while the sheet is open. */
    private static final class Shots {
        volatile List<String> links;
    }

    private final FeatureCards features = new FeatureCards();
    private String key;
    private AddonStore.Addon addon;
    private List<AddonStore.Addon> of;
    private Boolean was;
    private List<Row> rows = List.of();
    private List<String> about = List.of();
    private String conflict = "";
    private int first, last, picture;
    /** Which picture slides away and how far it still has to go. */
    private int before;
    private float slide;
    private Shots shots;
    private Pictures pictures;
    private boolean confirming;

    boolean open() { return key != null; }

    void show(AddonStore.Addon a) {
        close();
        key = a.key();
        addon = a;
    }

    void close() {
        release();
        key = null;
        addon = null;
        of = null;
        rows = List.of();
        about = List.of();
        conflict = "";
        first = picture = 0;
        confirming = false;
        features.leave();
    }

    /** Gives every picture back; they are fetched again if the sheet is still there afterwards. */
    void release() {
        if (pictures != null) pictures.close();
        pictures = null;
        shots = null;
        slide = 0;
    }

    void leave() {
        confirming = false;
        features.leave();
    }

    void scroll(int step) { first = Math.clamp(first + step, 0, last); }

    /** Left and right leaf through the pictures. */
    boolean key(int by) {
        List<String> links = shots == null ? null : shots.links;
        if (links == null || links.size() < 2) return false;
        before = picture;
        picture = Math.floorMod(picture + by, links.size());
        slide = Glass.still() ? 0 : by;
        return true;
    }

    // ---- drawing ----
    void draw(HubScreen s) {
        refresh(s);
        if (pictures == null) {
            pictures = new Pictures(840, 412);
            shots = new Shots();
            look(key, shots);
        }
        pictures.begin();
        AddonStore.Addon a = addon;
        s.button(X, 300, 84, 36, "‹  Back", false, this::close);
        s.box(X + 94, 299, 38, 38, 10, Theme.pill(), Theme.specular());
        if (a.icon().isBlank() || !icon(s, a.icon())) s.icon("Addons", X + 106, 318, Theme.text());
        float right = 960;
        right = badge(s, right, a.compatible() ? AddonStore.GAME + " Compatible" : "Not for " + AddonStore.GAME, a.compatible() ? Theme.CHECK : Theme.AMBER);
        if (a.verified()) right = badge(s, right, "Verified", Theme.accent());
        if (a.downloads() > 0) right = badge(s, right, count(a.downloads()) + " downloads", 0);
        if (a.stars() > 0) right = badge(s, right, count(a.stars()) + (a.stars() == 1 ? " star" : " stars"), 0);
        float room = right - X - 150;
        s.line(a.name(), X + 142, 309, 18, Theme.text(), room);
        s.line("by " + a.author() + " • " + a.version() + (a.updated().isEmpty() ? "" : " • " + a.updated()), X + 142, 328, 12, Theme.dim(), room);
        main(s, a);
        carousel(s);
        notes(s, a);
        list(s);
    }

    private boolean icon(HubScreen s, String url) {
        Pictures.Picture p = pictures.of(url, 1, pic -> WebPictures.load(url, 128, 128, 8, pic));
        if (p.problem != null || !p.ready()) return false;
        pictures.draw(s.glass, p, X + 97, 302, 32, 32, s.frameMs());
        return true;
    }

    private static float badge(HubScreen s, float right, String text, int tint) {
        float w = s.textWidth(text, 12) + (tint == 0 ? 18 : 30), x = right - w - 6;
        s.box(x, 307, w, 22, 11, Theme.pill(), tint == 0 ? Theme.edge() : Theme.alpha(tint, 0.6f));
        if (tint != 0) s.box(x + 9, 315, 6, 6, 3, tint, 0);
        s.text(text, x + (tint == 0 ? 9 : 21), 318, 12, Theme.text());
        return x;
    }

    static String count(int n) { return n < 1000 ? String.valueOf(n) : String.format(Locale.ROOT, n < 100_000 ? "%.1fk" : "%.0fk", n / 1000f); }

    /** Catalog and installs may change while it is open. */
    private void refresh(HubScreen s) {
        Boolean now = AddonStore.installed.get(key);
        if (of == AddonStore.addons && java.util.Objects.equals(was, now)) return;
        of = AddonStore.addons;
        was = now;
        for (AddonStore.Addon a : of) if (a.key().equals(key)) addon = a;
        rows = rows(addon);
        about = wrap(s, addon.description().isBlank() ? "The author has not written a description." : addon.description(), 13, WIDE - 28, 3);
        conflict = conflict(addon);
    }

    // ---- the main button ----
    private void main(HubScreen s, AddonStore.Addon a) {
        String mine = Features.key(a);
        boolean here = Features.here().containsKey(mine);
        Boolean installed = AddonStore.installed.get(a.key());
        AddonStore.Progress p = AddonStore.progress.get(a.key());
        AddonUpdates.Update update = AddonUpdates.of(a);
        Set<String> chosen = here || installed != null ? Features.chosen(mine) : null;
        String label;
        Runnable act = null;
        if (p != null && p.stage() == AddonStore.Stage.VERIFYING) label = "Verifying";
        else if (p != null && p.stage() == AddonStore.Stage.DOWNLOADING)
            label = p.fraction() > 0 ? Math.round(p.fraction() * 100) + "%" : String.format(Locale.ROOT, "%.1f MB", p.bytes() / 1048576f);
        else if (update != null && update.ours()) {
            label = p != null ? "Retry Update" : "Update to " + a.version();
            act = () -> AddonStore.update(a);
        } else if (chosen != null) {
            label = "Use Whole Addon";
            act = () -> {
                Features.whole(mine);
                Toasts.push("addon/" + a.key(), "All of " + a.name() + " is in use", Toasts.Kind.GOOD);
            };
        } else if (here) {
            label = Boolean.FALSE.equals(installed) ? "Restart Required" : "Turn Addon Off";
            if (!Boolean.FALSE.equals(installed)) act = () -> {
                Features.use(mine, Set.of());
                Toasts.push("addon/" + a.key(), a.name() + " is off", Toasts.Kind.INFO);
            };
        } else if (installed != null) label = "Restart Required";
        else if (!a.compatible()) label = "Not " + AddonStore.GAME;
        else if (a.url().isEmpty()) label = "No Release";
        else {
            label = confirming ? "Confirm Download" : p != null ? "Retry" : "Install Full Addon";
            act = () -> {
                if (confirming) AddonStore.download(a);
                confirming = !confirming;
                features.leave();
            };
        }
        float x = 960, w = 186;
        if (act != null) s.button(x, 300, w, 36, label, confirming || update != null && update.ours(), act);
        else {
            s.box(x, 300, w, 36, 18, Theme.pill(), Theme.edge());
            if (p != null && p.stage() == AddonStore.Stage.DOWNLOADING) s.box(x + 2, 302, Math.max(32, (w - 4) * Math.clamp(p.fraction(), 0, 1)), 32, 16, Theme.alpha(Theme.accent(), 0.35f), 0);
            s.fitted(label, x + w / 2, 318, 15, Theme.dim(), w - 16);
        }
    }

    // ---- pictures ----
    private static void look(String key, Shots into) {
        AddonStore.run(() -> {
            List<String> found = List.of();
            try {
                found = WebPictures.of(AddonStore.fetchText("https://raw.githubusercontent.com/" + key + "/HEAD/README.md", 2 << 20), key);
            } catch (IOException | RuntimeException e) {
                System.err.println("[Aqua] no pictures of " + key + ": " + e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            into.links = found;
        });
    }

    private void carousel(HubScreen s) {
        float h = SHOTS;
        s.box(X, TOP, WIDE, h, 14, Theme.pill(), Theme.specular());
        List<String> links = shots.links;
        if (links == null) {
            waiting(s, "Looking for pictures...");
            return;
        }
        // One that can't be shown is as good as none.
        Pictures.Picture p = null;
        while (!links.isEmpty()) {
            picture = Math.floorMod(picture, links.size());
            p = shot(links.get(picture));
            if (p.problem == null) break;
            links = new ArrayList<>(links);
            links.remove(picture);
            shots.links = links;
            before = picture = links.isEmpty() ? 0 : Math.min(picture, links.size() - 1);
            slide = 0;
        }
        if (links.isEmpty()) {
            s.orb(X + WIDE / 2 - 34, TOP + 82, 54, Theme.orbA());
            s.orb(X + WIDE / 2 + 34, TOP + 96, 54, Theme.orbB());
            s.box(X + WIDE / 2 - 29, TOP + 58, 58, 46, 12, Theme.active(), Theme.specular());
            s.icon("Gallery", X + WIDE / 2 - 7, TOP + 81, Theme.text());
            s.centered("No screenshots to show", X + WIDE / 2, TOP + 130, 15, Theme.text());
            s.centered("Its page has none, or it can't be reached right now", X + WIDE / 2, TOP + 151, 12, Theme.dim());
            return;
        }
        slide = Math.abs(slide) < 0.01f ? 0 : s.approach(slide, 0);
        float in = 6, w = WIDE - 2 * in, old = s.glass.alpha;
        s.g.enableScissor((int) (X + in), (int) (TOP + in), (int) (X + WIDE - in), (int) (TOP + h - in));
        if (slide != 0 && before < links.size() && before != picture) {
            Pictures.Picture gone = shot(links.get(before));
            s.glass.alpha = old * Math.abs(slide);
            if (gone.ready()) pictures.draw(s.glass, gone, X + in - (1 - Math.abs(slide)) * Math.signum(slide) * w, TOP + in, w, h - 2 * in, s.frameMs());
            s.glass.alpha = old * (1 - Math.abs(slide));
        }
        if (p.ready()) pictures.draw(s.glass, p, X + in + slide * w, TOP + in, w, h - 2 * in, s.frameMs());
        s.glass.alpha = old;
        s.g.disableScissor();
        if (!p.ready()) waiting(s, "Loading picture...");
        if (links.size() < 2) return;
        s.g.nextStratum();
        arrow(s, X + 12, "‹", -1);
        arrow(s, X + WIDE - 42, "›", 1);
        float dots = links.size() * 12, x = X + (WIDE - dots) / 2;
        s.box(x - 6, TOP + h - 24, dots + 8, 14, 7, Theme.alpha(Theme.popup(), 0.6f), Theme.edge());
        for (int i = 0; i < links.size(); i++) {
            int at = i;
            s.box(x + i * 12, TOP + h - 20, 6, 6, 3, i == picture ? Theme.WHITE : Theme.alpha(Theme.WHITE, 0.4f), 0);
            s.click(x + i * 12 - 3, TOP + h - 24, 12, 14, () -> { if (at != picture) key(at - picture); });
        }
    }

    private Pictures.Picture shot(String url) { return pictures.of(url, 0, pic -> WebPictures.load(url, 840, 412, 90, pic)); }

    private void arrow(HubScreen s, float x, String sign, int by) {
        float y = TOP + SHOTS / 2 - 15, over = s.hoverAt(x, y, 30, 30);
        s.box(x, y, 30, 30, 15, Theme.blend(Theme.popup(), Theme.active(), over * 0.5f), Theme.specular());
        s.centered(sign, x + 15, y + 14, 18, Theme.text());
        s.click(x, y, 30, 30, () -> key(by));
    }

    private static void waiting(HubScreen s, String text) {
        float cx = X + WIDE / 2, cy = TOP + SHOTS / 2 - 12;
        double t = Glass.still() ? 0 : System.currentTimeMillis() % 1200 / 1200.0;
        for (int i = 0; i < 8; i++) {
            double turn = i * Math.PI / 4;
            float lit = (float) ((i / 8.0 - t + 1) % 1);
            s.box(cx + (float) Math.cos(turn) * 13 - 2.5f, cy + (float) Math.sin(turn) * 13 - 2.5f, 5, 5, 2.5f, Theme.alpha(Theme.accent(), 0.25f + 0.7f * lit), 0);
        }
        s.centered(text, cx, cy + 34, 13, Theme.dim());
    }

    // ---- notes ----
    private void notes(HubScreen s, AddonStore.Addon a) {
        float y = TOP + SHOTS + 8, h = BOTTOM - y;
        s.box(X, y, WIDE, h, 14, Theme.pill(), Theme.edge());
        for (int i = 0; i < about.size(); i++) s.text(about.get(i), X + 14, y + 16 + i * 17, 13, Theme.text());
        float cy = BOTTOM - 14;
        String why = AddonStore.refused.get(a.key());
        AddonUpdates.Update update = AddonUpdates.of(a);
        if (features.confirming()) warn(s, cy, "Third-party code, not reviewed by Aqua. Only this feature is switched on.");
        else if (confirming) warn(s, cy, "Third-party code, not reviewed by Aqua. Click Confirm to download.");
        else if (why != null) warn(s, cy, why);
        else if (Boolean.FALSE.equals(AddonStore.installed.get(a.key()))) warn(s, cy, "Restart Minecraft to load it");
        else if (update != null) say(s, cy, Theme.accent(), update.ours() ? "You have " + update.from() + ", " + a.version() + " is out" : a.version() + " is out. You put " + update.from() + " in by hand, so replace that jar");
        else if (!a.compatible()) warn(s, cy, "No " + AddonStore.GAME + " jar yet, so it can't be installed");
        else if (a.url().isEmpty()) warn(s, cy, "Its author has not released a jar");
        else if (conflict.isEmpty()) say(s, cy, Theme.CHECK, "No conflicts with your other addons");
        if (!conflict.isEmpty()) warn(s, cy - 21, conflict);
    }

    private static void warn(HubScreen s, float cy, String text) {
        s.icon("Warning", X + 13, cy, Theme.AMBER);
        s.label(text, X + 34, cy, 13, Theme.AMBER, WIDE - 46);
    }

    private static void say(HubScreen s, float cy, int tint, String text) {
        s.box(X + 16, cy - 3, 6, 6, 3, tint, 0);
        s.label(text, X + 34, cy, 13, Theme.text(), WIDE - 46);
    }

    /** Another addon with the same features: with both on, each would do the work of the other. */
    private static String conflict(AddonStore.Addon a) {
        MeteorAddon own = Features.loaded(a);
        Map<String, String> theirs = new LinkedHashMap<>();
        for (Module m : Modules.get().getAll())
            if (m.addon != null && m.addon != own && Features.here().containsValue(m.addon)) theirs.put(Features.plain(m.name), m.addon.name);
        for (AddonStore.Addon other : AddonStore.addons)
            if (!other.key().equals(a.key()) && Boolean.FALSE.equals(AddonStore.installed.get(other.key()))) for (AddonStore.Part p : other.parts()) theirs.put(p.plain(), other.name());
        if (theirs.isEmpty()) return "";
        String with = null, what = null;
        int shared = 0;
        for (AddonStore.Part p : a.parts()) {
            String other = theirs.get(p.plain());
            if (other == null) continue;
            if (with == null) {
                with = other;
                what = p.name();
            }
            shared++;
        }
        return with == null ? "" : "Conflicts with " + with + ": both have " + what + (shared == 1 ? "" : shared == 2 ? " and 1 more" : " and " + (shared - 1) + " more");
    }

    static List<String> wrap(GlassScreen s, String text, float px, float wide, int most) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.strip().split("\\s+")) {
            if (!line.isEmpty() && s.textWidth(line + " " + word, px) > wide) {
                if (out.size() == most - 1) {
                    out.add(line + "...");
                    return out;
                }
                out.add(line.toString());
                line.setLength(0);
            }
            if (!line.isEmpty()) line.append(' ');
            line.append(word);
            while (s.textWidth(line.toString(), px) > wide) line.setLength(line.length() - 1);
        }
        if (!line.isEmpty()) out.add(line.toString());
        return out;
    }

    // ---- features ----
    /** Of an addon that is loaded the real modules, otherwise what the catalog lists. */
    private static List<Row> rows(AddonStore.Addon a) {
        Map<String, List<Row>> kinds = new LinkedHashMap<>();
        MeteorAddon on = Features.loaded(a);
        if (on != null) {
            Modules.get().getAll().stream().filter(m -> m.addon == on).sorted(Comparator.comparing((Module m) -> m.category.name).thenComparing(m -> m.title, String.CASE_INSENSITIVE_ORDER))
                .forEach(m -> put(kinds, "Modules • " + m.category.name, new Features.Feature(m.title, on.name, m.description == null ? "" : m.description, m, null, null, false, 0)));
            for (AddonStore.Part p : a.parts()) {
                if (!p.hud()) continue;
                HudElementInfo<?> found = null;
                for (HudElementInfo<?> info : Hud.get().infos.values()) if (bare(info.title).equals(bare(p.name())) || bare(info.name).equals(bare(p.name()))) found = info;
                if (found != null) put(kinds, "HUD Elements", new Features.Feature(found.title, on.name, found.description == null ? "" : found.description, null, found, null, true, 0));
                else kinds.computeIfAbsent("HUD Elements", k -> new ArrayList<>()).add(new Row(p.name(), p.about(), null, false));
            }
        } else for (AddonStore.Part p : a.parts()) put(kinds, p.kind(), new Features.Feature(p.name(), a.name(), p.about(), null, null, a, p.hud(), 0));
        for (AddonStore.Part p : a.extras()) kinds.computeIfAbsent(p.kind(), k -> new ArrayList<>()).add(new Row(p.name(), p.about(), null, false));
        List<Row> out = new ArrayList<>();
        kinds.forEach((kind, all) -> {
            out.add(new Row(kind, String.valueOf(all.size()), null, true));
            out.addAll(all);
        });
        return out;
    }

    /** The catalog has the name of the class, the game that of the element: "Entity List Hud" is "Entity List". */
    private static String bare(String name) {
        String plain = Features.plain(name);
        for (String end : List.of("element", "hud")) if (plain.length() > end.length() + 2 && plain.endsWith(end)) plain = plain.substring(0, plain.length() - end.length());
        return plain;
    }

    private static void put(Map<String, List<Row>> kinds, String kind, Features.Feature f) { kinds.computeIfAbsent(kind, k -> new ArrayList<>()).add(new Row(f.title(), f.about(), f, false)); }

    private static float high(Row r) { return r.head ? HEAD : r.feature == null ? 30 : ROW; }

    private void list(HubScreen s) {
        float w = 1146 - SPLIT, room = BOTTOM - TOP, sum = 0;
        last = rows.size();
        while (last > 0 && sum + high(rows.get(last - 1)) <= room) sum += high(rows.get(--last));
        first = Math.min(first, last);
        float y = TOP;
        for (int i = first; i < rows.size(); i++) {
            Row r = rows.get(i);
            float h = high(r);
            if (y + h > BOTTOM + 1) break;
            if (r.head) {
                s.line(r.title, SPLIT + 4, y + 11, 14, Theme.text(), w - 60);
                s.line(r.about, SPLIT + 14 + Math.min(w - 60, s.textWidth(r.title, 14)), y + 11, 13, Theme.dim(), 50);
            } else if (r.feature != null) features.card(s, r.feature, SPLIT, y, w, h - 5, s);
            else {
                s.box(SPLIT, y, w, h - 4, 9, Theme.pill(), Theme.edge());
                s.line(r.title, SPLIT + 14, y + 13, 14, Theme.text(), 200);
                s.line(r.about.isEmpty() ? "Comes with the whole addon" : r.about, SPLIT + 226, y + 13, 12, Theme.dim(), w - 240);
            }
            y += h;
        }
        if (rows.isEmpty()) {
            s.box(SPLIT, TOP, w, 60, 14, Theme.pill(), Theme.edge());
            s.centered("Its features are not listed in the catalog", SPLIT + w / 2, TOP + 30, 14, Theme.dim());
        }
        if (last > 0) s.box(1156, TOP + (room - 40) * first / last, 4, 40, 2, Theme.active(), Theme.edge());
    }

    /** For tests and for whoever looks after leaks: how many pictures there are. */
    int held() { return pictures == null ? 0 : pictures.size(); }
}
