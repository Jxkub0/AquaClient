/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import net.minecraft.client.multiplayer.ServerData;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.components.EditBox;

/** A small pane of glass over the menu that wants an answer first. */
abstract class Dialog {
    /** Around the middle of the canvas. */
    abstract void draw(HubScreen s);

    /** Return was pressed. */
    void enter(HubScreen s) {}

    void scroll(int step) {}

    /** The field that gets the typing, or null. */
    EditBox field(HubScreen s) { return null; }

    static float pane(HubScreen s, float w, float h, String title) {
        float x = 644 - w / 2, y = 362 - h / 2;
        s.orb(x + 60, y + 40, 90, Theme.orbA());
        s.orb(x + w - 60, y + h - 40, 90, Theme.orbB());
        s.glow(x, y, w, h, 18, Theme.accent());
        s.box(x, y, w, h, 18, Theme.popup(), Theme.specular());
        s.click(x, y, w, h, () -> {});
        s.fitted(title, 644, y + 28, 20, Theme.text(), w - 40);
        return y;
    }

    /** Asks for the name of a file before anything is written. */
    static final class FileName extends Dialog {
        private final Share.Kind kind;
        private String problem = "";

        FileName(Share.Kind kind) { this.kind = kind; }

        @Override EditBox field(HubScreen s) { return s.fileName; }

        @Override
        void draw(HubScreen s) {
            float y = pane(s, 440, 206, "Name Your File");
            s.fitted("Saving your " + kind.label + " as a .txt file", 644, y + 54, 14, Theme.dim(), 400);
            s.field(s.fileName, "File name...", 448, y + 74, 336, 36, 16);
            s.text(".txt", 794, y + 92, 16, Theme.dim());
            s.fitted(!problem.isEmpty() ? problem : "Goes into config/aqua_client_exports", 644, y + 126, 13, !problem.isEmpty() ? Theme.AMBER : Theme.faint(), 400);
            s.button(448, y + 150, 190, 34, "Cancel", false, s::closeDialog);
            s.button(650, y + 150, 190, 34, "Save .txt", true, () -> enter(s));
        }

        @Override
        void enter(HubScreen s) {
            String name = s.fileName.getValue().strip();
            if (name.toLowerCase(java.util.Locale.ROOT).endsWith(".txt")) name = name.substring(0, name.length() - 4).strip();
            if (!ProfileStore.valid(name)) {
                problem = name.isEmpty() ? "Type a name first" : "Use letters, numbers, spaces, - and _";
                return;
            }
            Share.Saved taken = Share.taken(name);
            if (taken != null) {
                s.ask(new Overwrite(kind, taken));
                return;
            }
            Share.save(name, kind, false);
            s.closeDialog();
        }
    }

    /** There already is a file of that name: nothing is written over without a yes. */
    static final class Overwrite extends Dialog {
        private final Share.Kind kind;
        private final Share.Saved file;

        Overwrite(Share.Kind kind, Share.Saved file) {
            this.kind = kind;
            this.file = file;
        }

        @Override
        void draw(HubScreen s) {
            float y = pane(s, 480, 178, "Replace This File?");
            s.icon("Warning", 432, y + 28, Theme.AMBER);
            s.fitted("\"" + file.name() + ".txt\" already exists" + (file.at() == 0 ? "" : ", saved " + SharePanel.when(file.at())), 644, y + 60, 15, Theme.text(), 440);
            s.fitted("What is in it now can't be brought back", 644, y + 82, 13, Theme.dim(), 440);
            s.button(424, y + 122, 140, 34, "Cancel", false, s::closeDialog);
            s.button(574, y + 122, 140, 34, "Other Name", true, () -> s.ask(new FileName(kind)));
            s.button(724, y + 122, 140, 34, "Replace", false, () -> {
                Share.save(file.name(), kind, true);
                s.closeDialog();
            });
        }

        /** Return is the careful answer. */
        @Override void enter(HubScreen s) { s.ask(new FileName(kind)); }
    }

    /** The last states of all settings, each one click away. */
    static final class History extends Dialog {
        History() { Backups.refresh(); }

        @Override
        void draw(HubScreen s) {
            float w = 600, x = 644 - w / 2 + 20, y = pane(s, w, 404, "Backup History");
            s.fitted("Kept by itself: the last " + Backups.KEEP + " states of all your settings, before anything replaces them", 644, y + 54, 13, Theme.dim(), w - 40);
            List<Backups.Backup> all = Backups.all;
            for (int i = 0; i < Backups.KEEP; i++) {
                float at = y + 76 + i * 52;
                if (i >= all.size()) {
                    s.box(x, at, w - 40, 45, 12, 0, Theme.alpha(Theme.edge(), 0.5f));
                    continue;
                }
                Backups.Backup b = all.get(i);
                String when = SharePanel.when(b.at());
                s.box(x, at, w - 40, 45, 12, Theme.pill(), Theme.edge());
                s.line(when, x + 14, at + 15, 15, Theme.text(), 380);
                s.line(b.why() + " • " + ago(b.at()), x + 14, at + 32, 12, Theme.dim(), 380);
                s.button(x + w - 40 - 124, at + 7, 114, 31, "Restore", false, () -> {
                    s.closeDialog();
                    Backups.restore(b, when);
                });
            }
            if (all.isEmpty()) s.centered("Nothing yet: the first one is made when the game starts", 644, y + 206, 14, Theme.faint());
            s.button(x, y + 350, 274, 34, "Back Up Now", false, () -> Backups.keep("hand"));
            s.button(x + 286, y + 350, 274, 34, "Close", true, s::closeDialog);
        }

        private static String ago(long at) {
            long minutes = Math.max(0, System.currentTimeMillis() - at) / 60_000;
            return minutes < 1 ? "just now" : minutes < 60 ? minutes + " min ago" : minutes < 2880 ? minutes / 60 + " h ago" : minutes / 1440 + " days ago";
        }
    }

    /** What an import would change, before it does. */
    static final class Changes extends Dialog {
        private static final int ROWS = 11;
        private final Share.Parcel parcel;
        private int row;

        Changes(Share.Parcel parcel) { this.parcel = parcel; }

        @Override void scroll(int step) { row = Math.clamp(row + step, 0, Math.max(0, parcel.changes().size() - ROWS)); }

        @Override
        void draw(HubScreen s) {
            List<Share.Change> all = parcel.changes();
            float y = pane(s, 760, 470, "What Changed?"), x = 288;
            s.fitted(all.isEmpty() ? "Nothing: " + parcel.from() + " matches your settings"
                : all.size() + (all.size() == 1 ? " change" : " changes") + " from " + parcel.from(), 644, y + 54, 14, Theme.dim(), 700);
            for (int i = 0; i < ROWS && row + i < all.size(); i++) {
                Share.Change c = all.get(row + i);
                float cy = y + 88 + i * 29;
                s.box(x, cy - 13, 700, 26, 8, Theme.pill(), Theme.edge());
                s.line(c.what(), x + 12, cy, 14, Theme.text(), 370);
                s.line(c.before(), x + 396, cy, 13, Theme.faint(), 130);
                s.centered("→", x + 540, cy, 14, Theme.dim());
                s.line(c.after(), x + 556, cy, 13, Theme.accent(), 134);
            }
            if (all.size() > ROWS) {
                s.box(x + 708, y + 75 + (ROWS * 29 - 40f) * row / (all.size() - ROWS), 4, 40, 2, Theme.active(), Theme.edge());
                s.centered((row + 1) + "–" + Math.min(all.size(), row + ROWS) + " of " + all.size() + "  •  scroll for more", 644, y + 402, 12, Theme.faint());
            }
            s.button(all.isEmpty() ? 472 : x, y + 418, 344, 34, all.isEmpty() ? "Close" : "Cancel", false, s::closeDialog);
            if (!all.isEmpty()) s.button(x + 356, y + 418, 344, 34, parcel.kind() == Share.Kind.BACKUP ? "Restore" : "Apply", true, () -> enter(s));
        }

        @Override
        void enter(HubScreen s) {
            s.closeDialog();
            if (!parcel.changes().isEmpty()) Share.apply(parcel);
        }
    }

    /** A crosshair of your own gets a name. */
    static final class CrosshairName extends Dialog {
        private static final int MOST = 9;
        private final Crosshair crosshair;
        private String problem = "";

        CrosshairName(Crosshair crosshair) { this.crosshair = crosshair; }

        @Override EditBox field(HubScreen s) { return s.fileName; }

        @Override
        void draw(HubScreen s) {
            float y = pane(s, 440, 176, "Save Crosshair Preset");
            s.field(s.fileName, "Preset name...", 448, y + 52, 392, 36, 16);
            String name = s.fileName.getValue().strip();
            s.fitted(!problem.isEmpty() ? problem : Config.data.crosshairs.containsKey(name) ? "Replaces the one you have under this name" : "Right-click a preset later to delete it",
                644, y + 104, 13, problem.isEmpty() ? Theme.faint() : Theme.AMBER, 400);
            s.button(448, y + 124, 190, 34, "Cancel", false, s::closeDialog);
            s.button(650, y + 124, 190, 34, "Save", true, () -> enter(s));
        }

        @Override
        void enter(HubScreen s) {
            String name = s.fileName.getValue().strip();
            problem = !ProfileStore.valid(name) ? name.isEmpty() ? "Type a name first" : "Use letters, numbers, spaces, - and _"
                : !Config.data.crosshairs.containsKey(name) && Config.data.crosshairs.size() >= MOST ? "No room for more than " + MOST + ", delete one first" : "";
            if (!problem.isEmpty()) return;
            Config.data.crosshairs.put(name, crosshair.snapshot());
            Config.save();
            s.closeDialog();
            Toasts.push("crosshair", "Crosshair \"" + name + "\" saved", Toasts.Kind.GOOD);
        }
    }

    /** The servers that load a profile by themselves. */
    static final class Servers extends Dialog {
        private final String profile;

        Servers(String profile) { this.profile = profile; }

        static List<String> of(String profile) {
            return Config.data.serverProfiles.entrySet().stream().filter(e -> e.getValue().equalsIgnoreCase(profile)).map(java.util.Map.Entry::getKey).toList();
        }

        @Override EditBox field(HubScreen s) { return s.serverList; }

        @Override
        void draw(HubScreen s) {
            float y = pane(s, 560, 206, "Load \"" + profile + "\" on These Servers");
            s.fitted("Addresses or domains, with commas between them. mc.net also covers play.mc.net.", 644, y + 54, 13, Theme.dim(), 520);
            // While streaming, addresses are nobody's business.
            if (Config.data.safeStream) s.fitted("Hidden while Safe Stream is on", 644, y + 92, 15, Theme.faint(), 500);
            else s.field(s.serverList, "play.example.net, mc.example.org", 388, y + 74, 512, 36, 15);
            ServerData here = net.minecraft.client.Minecraft.getInstance().getCurrentServer();
            if (here != null && !Config.data.safeStream) s.button(388, y + 118, 512, 28, "Add the Server You Are On", false, () -> {
                String now = s.serverList.getValue().strip();
                s.serverList.setValue(now.isEmpty() ? here.ip : now + ", " + here.ip);
            });
            s.button(388, y + 156, 250, 34, "Cancel", false, s::closeDialog);
            s.button(650, y + 156, 250, 34, "Save", true, () -> enter(s));
        }

        @Override
        void enter(HubScreen s) {
            if (!Config.data.safeStream) {
                Config.data.serverProfiles.values().removeIf(profile::equalsIgnoreCase);
                // One server has one profile: the last word counts.
                for (String server : AutoPanic.words(s.serverList.getValue())) Config.data.serverProfiles.put(server, profile);
                Config.save();
            }
            s.closeDialog();
        }
    }

    /** The key somebody else already has. */
    static final class KeyTaken extends Dialog {
        private final Binds.Use use;
        private final String key;
        private final Runnable swap, again, anyway;

        /** swap: null if that is not possible. */
        KeyTaken(Binds.Use use, String key, Runnable swap, Runnable again, Runnable anyway) {
            this.use = use;
            this.key = key;
            this.swap = swap;
            this.again = again;
            this.anyway = anyway;
        }

        @Override
        void draw(HubScreen s) {
            float y = pane(s, 500, 190, "In use by \"" + use.name() + "\"");
            s.icon("Warning", 424, y + 28, Theme.AMBER);
            s.fitted("The key " + key + " already does something. What now?", 644, y + 60, 14, Theme.dim(), 460);
            String[] names = swap == null ? new String[] {"Pick Another", "Use Anyway"} : new String[] {"Swap Keys", "Pick Another", "Use Anyway"};
            Runnable[] acts = swap == null ? new Runnable[] {again, anyway} : new Runnable[] {swap, again, anyway};
            float w = (460 - 10 * (names.length - 1)) / (float) names.length;
            for (int i = 0; i < names.length; i++) {
                Runnable act = acts[i];
                s.button(414 + i * (w + 10), y + 86, w, 36, names[i], i == 0, () -> {
                    s.closeDialog();
                    act.run();
                });
            }
            s.button(414, y + 134, 460, 32, "Cancel", false, s::closeDialog);
        }
    }

    static Consumer<Share.Parcel> preview(HubScreen s) { return parcel -> s.ask(new Changes(parcel)); }
}
