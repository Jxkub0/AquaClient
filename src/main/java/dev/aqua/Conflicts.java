/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;

/** While a "blocker" module is active, the modules it locks cannot be toggled from a menu or a keybind. */
public final class Conflicts {
    private static final Map<String, Set<String>> LOCKS = new LinkedHashMap<>();

    static {
        register("kill-aura", "offhand", "aura");
    }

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
