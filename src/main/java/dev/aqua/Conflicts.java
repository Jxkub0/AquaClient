/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/**
 * While a "blocker" module is active, the modules it locks cannot be toggled from a menu or a keybind, nor
 * switched on by the .toggle and .swarm commands or by a profile, ours or Meteor's.
 */
public final class Conflicts {
    private static final Map<String, Set<String>> LOCKS = new LinkedHashMap<>();

    static {
        register("kill-aura", "offhand", "aura");
    }

    private static boolean profileLoading;

    private Conflicts() {}

    /** One way: blocker locks each of locked. Names are Meteor module names. */
    public static void register(String blocker, String... locked) {
        for (String name : locked) LOCKS.computeIfAbsent(blocker, k -> new LinkedHashSet<>()).add(name);
    }

    /** Two way: whichever is active locks the other. */
    public static void registerExclusive(String a, String b) {
        register(a, b);
        register(b, a);
    }

    private static boolean locks(String blocker, String target) {
        return LOCKS.getOrDefault(blocker, Set.of()).contains(target);
    }

    /** True if a user toggle of this module must be refused; also says so in a toast. */
    public static boolean deny(Module module) {
        Module blocker = blocker(module);
        if (blocker == null) return false;
        Toasts.push("lock/" + module.name, "Locked by " + blocker.title, Toasts.Kind.BAD);
        return true;
    }

    /** The same for a chat command, which may still switch a locked module off. */
    public static boolean denyCommand(Module module) {
        if (module.isActive() || !deny(module)) return false;
        // A typed command needs an answer even with toasts switched off.
        if (!Config.data.notifications) module.warning("Locked by (highlight)%s(default).", blocker(module).title);
        return true;
    }

    /** What is left of a request to switch on all of these at once; says in a toast what was skipped. */
    public static Collection<Module> admit(Collection<Module> modules) {
        List<Module> wanted = new ArrayList<>(), staying = new ArrayList<>();
        for (Module m : modules) (m.isActive() ? staying : wanted).add(m);
        Map<Module, Module> refused = refused(wanted, staying);
        tellSkipped(refused);
        wanted.removeAll(refused.keySet());
        return wanted;
    }

    /**
     * Which of the wanted modules must stay off, each with the module that locks it, if wanted and staying are
     * to be active together. Of an exclusive pair the first one wanted wins.
     */
    static Map<Module, Module> refused(Collection<Module> wanted, Collection<Module> staying) {
        Map<String, Module> on = new LinkedHashMap<>();
        for (Module m : staying) on.put(m.name, m);
        for (Module m : wanted) on.put(m.name, m);
        Set<Module> undecided = new HashSet<>(wanted);
        Map<Module, Module> refused = new LinkedHashMap<>();
        for (Module m : wanted) {
            undecided.remove(m);
            for (String name : LOCKS.keySet()) {
                Module blocker = on.get(name);
                if (blocker == null || blocker == m || !locks(name, m.name)) continue;
                if (locks(m.name, name) && undecided.contains(blocker)) continue;
                refused.put(m, blocker);
                on.remove(m.name);
                break;
            }
        }
        return refused;
    }

    /** Runs the module part of a Meteor profile load with the locks applied to it. */
    public static void loadProfile(Runnable load) {
        profileLoading = true;
        try {
            load.run();
        } finally {
            profileLoading = false;
        }
    }

    /**
     * Marks the locked modules in saved module data as off before Meteor reads it. Meteor switches everything off
     * first, so only the modules in the data matter. Restoring the last session is not a profile and stays as is.
     */
    public static void lockProfile(CompoundTag data) {
        if (!profileLoading) return;
        Map<Module, CompoundTag> wanted = new LinkedHashMap<>();
        for (Tag entry : data.getListOrEmpty("modules")) {
            if (!(entry instanceof CompoundTag saved) || !saved.getBooleanOr("active", false)) continue;
            Module module = Modules.get().get(saved.getStringOr("name", ""));
            if (module != null) wanted.put(module, saved);
        }
        Map<Module, Module> refused = refused(wanted.keySet(), List.of());
        for (Module m : refused.keySet()) wanted.get(m).putBoolean("active", false);
        tellSkipped(refused);
    }

    static void tellSkipped(Map<Module, Module> refused) {
        if (refused.isEmpty()) return;
        Map.Entry<Module, Module> first = refused.entrySet().iterator().next();
        Toasts.push("lock/skipped", refused.size() == 1
            ? first.getKey().title + " left off • Locked by " + first.getValue().title
            : refused.size() + " locked modules left off", Toasts.Kind.BAD);
    }

    /** The active module blocking this one, or null. */
    static Module blocker(Module module) {
        for (Map.Entry<String, Set<String>> entry : LOCKS.entrySet()) {
            if (!entry.getValue().contains(module.name)) continue;
            Module other = Modules.get().get(entry.getKey());
            if (other == null || !other.isActive()) continue;
            // An exclusive pair that is somehow both on must stay switchable.
            if (module.isActive() && locks(module.name, other.name)) continue;
            return other;
        }
        return null;
    }
}
