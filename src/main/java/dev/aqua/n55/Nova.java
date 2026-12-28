/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */

package dev.aqua.n55;

import com.mojang.logging.LogUtils;
import dev.aqua.Visual;
import dev.aqua.Visuals;
import dev.aqua.mixin.ModuleTitle;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;

/** What 55N's modules expect from their base class, on top of ours. */
public abstract class Nova extends Visual {
    static final Logger LOGGER = LogUtils.getLogger();
    static final Minecraft mc = Minecraft.getInstance();
    /** Names that Meteor or our own visuals already use. */
    private static final Set<String> TAKEN = Set.of("hole-esp", "low-fire", "fireflies", "custom-fov", "color-grading", "motion-blur", "waypoints",
        "storage-esp", "block-esp", "trajectories", "free-look");
    private static final Map<Class<?>, Nova> TABLE = new IdentityHashMap<>();
    private static List<Nova> all = List.of();

    Nova(Visuals.Group group, String name, String description) {
        super(group, unique(slug(name)), description);
        ((ModuleTitle) this).aqua$setTitle(TAKEN.contains(slug(name)) ? name + " Yart" : name);
    }

    static String slug(String name) {
        return name.toLowerCase(Locale.ROOT).replace("'", "").replaceAll("[^a-z0-9]+", "-");
    }

    private static String unique(String name) { return TAKEN.contains(name) ? name + "-yart" : name; }

    /** Every ported visual, in the order the tab lists them. */
    public static List<Nova> create() {
        all = List.of(new Character3D(), new ButterflyKnife(), new DxmyTotems(), new Glass(), new Emotes(),
            new JumpCircles(), new TargetEsp(), new Trails(), new HitParticles(), new BlockHighlight(), new HoleEsp(),
            new SpawnerBeam(), new BlockNotifier(), new PlayerEsp(), new MobEsp(), new LootEsp(), new HeatEsp(), new StorageEsp(), new BlockEsp(),
            new NameTags(), new Trajectories(), new Waypoints(), new NoExplosions(), new NoFarmLag(),
            new HandAura(), new FreeLook(), new ViewModel(), new TotemView(), new SwingSpeed(), new CustomFov(), new LowFire(),
            new Atmosphere(), new Fireflies(), new CustomSky(), new Weather(), new Gamma(), new ClearWater(), new ColorGrading(), new MotionBlur());
        for (Nova module : all) TABLE.put(module.getClass(), module);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Seen.ticked();
            if (client.level == null) StorageScan.forget();
            for (Nova module : all) {
                if (!module.isEnabled()) continue;
                try {
                    module.tick();
                } catch (RuntimeException e) {
                    module.broke(e);
                }
            }
        });
        ClientChunkEvents.CHUNK_LOAD.register((level, chunk) -> {
            get(SpawnerBeam.class).loaded(chunk);
            get(BlockNotifier.class).loaded(chunk);
            get(StorageEsp.class).loaded(chunk);
            get(BlockEsp.class).loaded(chunk);
        });
        ClientChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> {
            get(SpawnerBeam.class).unloaded(chunk);
            get(StorageEsp.class).unloaded(chunk);
            get(BlockEsp.class).unloaded(chunk);
        });
        Stage.start();
        Fallback.start();
        return all;
    }

    static List<Nova> all() { return all; }

    /** A visual that breaks is switched off, so it cannot take the game down with it. */
    void broke(RuntimeException e) {
        Fallback.report(title + " ran into a problem", "switched off", e);
        disable();
    }

    /** Tells everything that is on that the panic key was pressed. */
    public static void panic(boolean hidden) {
        for (Nova module : all) if (module.isActive()) module.onPanic(hidden);
    }

    public static List<WorldOverlay.Label> tags() { return Stage.labels(); }

    /** Null until registered. Asked for every entity and item drawn, so not looked up in Meteor. */
    public static <T extends Nova> T get(Class<T> type) { return type.cast(TABLE.get(type)); }

    /** On, and not hidden by the panic key. */
    public boolean isEnabled() { return isActive() && !hidden(); }

    <S extends Option<?>> S add(S option) {
        option.owner = this;
        options().add(option.setting());
        return option;
    }

    void tick() {}
    void render(WorldOverlay.Frame frame) {}
    /** Runs while the HUD is put together; only for frame.label. */
    void labels(WorldOverlay.Frame frame) {}
    /** For what does not end by itself once isEnabled is false. */
    void onPanic(boolean hidden) {}
    void onEnable() {}
    void onDisable() {}
    void onSettingChanged(Option<?> option) {}

    @Override
    public final void onActivate() { onEnable(); }
    @Override
    public final void onDeactivate() { onDisable(); }
}
