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

import dev.aqua.Visuals;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map.Entry;
import java.util.Map;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class Trails extends Nova {
    private static final String RIBBON = "Ribbon";
    private static final String LINE = "Line";
    private static Trails instance;
    public final ModeSetting style = this.add(new ModeSetting("Style", "A see-through ribbon, or a single glowing line.", "Ribbon", "Ribbon", "Line"));
    public final ModeSetting colorMode = this.add(WorldOverlay.colorMode("The GUI's color, your own, or cycling through every color."));
    public final ColorSetting color = this.add(new ColorSetting("Trail Color", "Color with the Custom color.", 9137407));
    public final NumberSetting length = this.add(
        new NumberSetting("Length", "How many ticks of movement the trail keeps.", 20.0, 5.0, 80.0, 1.0).suffix(" ticks")
    );
    public final NumberSetting height = this.add(new NumberSetting("Height", "How tall the ribbon is, in blocks.", 0.6, 0.1, 2.0, 0.05));
    public final NumberSetting width = this.add(new NumberSetting("Width", "Width of the line style, in screen pixels.", 3.0, 1.0, 8.0, 0.5).suffix("px"));
    public final BooleanSetting hideFirstPerson = this.add(new BooleanSetting("Hide In First Person", "Hides your own trail while in first person.", false));
    public final BooleanSetting others = this.add(new BooleanSetting("Others", "Gives other players trails too.", false));
    private final Map<Integer, ArrayDeque<Vec3>> trails = new HashMap<>();

    public Trails() {
        super(Visuals.Group.WORLD, "Trails", "A fading ribbon behind you as you move.");
        instance = this;
    }


    @Override
    void tick() {
        if (mc.level != null && mc.player != null) {
            int max = this.length.get().intValue();
            List<Integer> seen = new ArrayList<>();

            for (Player player : mc.level.players()) {
                if (player == mc.player || this.others.get()) {
                    seen.add(player.getId());
                    ArrayDeque<Vec3> points = this.trails.computeIfAbsent(player.getId(), id -> new ArrayDeque<>());
                    Vec3 now = player.position();
                    if (points.isEmpty() || points.peekLast().distanceToSqr(now) > 4.0E-4) {
                        points.addLast(now);
                    } else if (!points.isEmpty()) {
                        points.pollFirst();
                    }

                    while (points.size() > max) {
                        points.pollFirst();
                    }
                }
            }

            this.trails.keySet().retainAll(seen);
        }
    }

    @Override
    void render(WorldOverlay.Frame frame) {
        if (this.isEnabled() && !this.trails.isEmpty()) {
            for (Entry<Integer, ArrayDeque<Vec3>> entry : this.trails.entrySet()) {
                if (mc.level.getEntity(entry.getKey()) instanceof Player player) {
                    boolean ownFirstPerson = player == mc.player && mc.options.getCameraType().isFirstPerson();
                    if (!ownFirstPerson || !this.hideFirstPerson.get()) {
                        Vec3 cam = WorldProjection.cameraPos();
                        List<Vec3> points = new ArrayList<>(entry.getValue());
                        points.add(WorldOverlay.lerped(player, frame.partialTick));
                        int n = points.size();
                        if (n >= 2) {
                            double h = this.height.get();
                            Iterator<Vec3> it = points.iterator();
                            Vec3 prev = it.next();

                            for (int i = 1; i < n; i++) {
                                Vec3 next = it.next();
                                if (ownFirstPerson && near(prev, cam) && near(next, cam)) {
                                    prev = next;
                                } else {
                                    float fade = (float)i / (n - 1);
                                    int c = WorldOverlay.color(this.colorMode, this.color, i * 0.02F);
                                    if (this.style.is("Ribbon")) {
                                        frame.quad(prev, next, next.add(0.0, h, 0.0), prev.add(0.0, h, 0.0), WorldOverlay.alpha(c, 0.45F * fade));
                                        frame.line(prev.x, prev.y + h, prev.z, next.x, next.y + h, next.z, 1.5F, WorldOverlay.alpha(c, 0.9F * fade));
                                    } else {
                                        double y = h * 0.5;
                                        frame.line(
                                            prev.x,
                                            prev.y + y,
                                            prev.z,
                                            next.x,
                                            next.y + y,
                                            next.z,
                                            this.width.get().floatValue() + 3.0F,
                                            WorldOverlay.alpha(c, 0.2F * fade)
                                        );
                                        frame.line(
                                            prev.x, prev.y + y, prev.z, next.x, next.y + y, next.z, this.width.get().floatValue(), WorldOverlay.alpha(c, 0.9F * fade)
                                        );
                                    }

                                    prev = next;
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static boolean near(Vec3 point, Vec3 cam) {
        double dx = point.x - cam.x;
        double dz = point.z - cam.z;
        return dx * dx + dz * dz < 2.25;
    }
}
