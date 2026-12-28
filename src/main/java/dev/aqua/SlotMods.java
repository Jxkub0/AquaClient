/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.List;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/** What the mixin of chests and inventories asks. While none of it is on, that is a glance at one field. */
public final class SlotMods {
    static final Glass GLASS = new Glass();
    static RaritySlots rarity;
    static WornSlots worn;
    static MatchingSlots matching;
    static ContainerSummary summary;
    private static SlotTweak[] more = {};
    private static boolean any;

    private SlotMods() {}

    static void changed() { any = rarity != null || worn != null || matching != null || summary != null || more.length > 0; }

    static void add(SlotTweak tweak) {
        more = java.util.Arrays.copyOf(more, more.length + 1);
        more[more.length - 1] = tweak;
        changed();
    }

    static void remove(SlotTweak tweak) {
        more = java.util.Arrays.stream(more).filter(m -> m != tweak).toArray(SlotTweak[]::new);
        changed();
    }

    static boolean hidden() { return Panic.hidden() || Shots.hiding(); }

    /** Behind the item of a slot, in the units of the game. */
    public static void behind(GuiGraphicsExtractor g, Slot slot, Slot hovered) {
        if (!any || hidden()) return;
        GLASS.g = g;
        if (!slot.hasItem()) {
            for (SlotTweak tweak : more) tweak.empty(slot);
            return;
        }
        ItemStack stack = slot.getItem();
        if (rarity != null) rarity.draw(stack, slot.x, slot.y);
        if (worn != null) worn.draw(stack, slot.x, slot.y);
        if (matching != null && hovered != null && hovered != slot && hovered.hasItem()) matching.draw(stack, hovered.getItem(), slot.x, slot.y);
        for (SlotTweak tweak : more) tweak.behind(stack, slot.x, slot.y);
    }

    /** Over the item. */
    public static void over(GuiGraphicsExtractor g, Slot slot) {
        if (more.length == 0 || !slot.hasItem() || hidden()) return;
        GLASS.g = g;
        for (SlotTweak tweak : more) tweak.over(slot.getItem(), slot.x, slot.y);
    }

    public static void above(GuiGraphicsExtractor g, AbstractContainerMenu menu, Slot hovered, int width, int height) {
        if (!any || hidden()) return;
        GLASS.g = g;
        for (SlotTweak tweak : more) tweak.below(menu, hovered, width, height);
        if (summary == null || menu instanceof InventoryMenu) return;
        summary.draw(menu, width);
    }

    static List<Visual> all() { return List.of(new RaritySlots(), new WornSlots(), new MatchingSlots(), new ContainerSummary()); }
}

final class RaritySlots extends Tweak {
    private final Setting<Double> strength = number("strength", "How strong the color is.", 0.35, 0.05, 1);
    private final Setting<Boolean> enchanted = flag("enchanted", "Mark enchanted things, too.", true);

    RaritySlots() { super(Visuals.Group.INTERFACE, "rarity-slots", "Slots glow in the color of what is rare or enchanted in them."); }

    @Override public void onActivate() {
        SlotMods.rarity = this;
        SlotMods.changed();
    }

    @Override public void onDeactivate() {
        SlotMods.rarity = null;
        SlotMods.changed();
    }

    void draw(ItemStack stack, int x, int y) {
        Rarity rarity = stack.getRarity();
        int c = switch (rarity) {
            case COMMON -> enchanted.get() && stack.has(DataComponents.STORED_ENCHANTMENTS) ? 0xFF5FE3F5 : 0;
            case UNCOMMON -> 0xFFFFE066;
            case RARE -> !enchanted.get() && stack.isEnchanted() ? 0 : 0xFF5FE3F5;
            case EPIC -> 0xFFD98CFF;
        };
        if (c != 0) SlotMods.GLASS.box(x, y, 16, 16, 4, Theme.alpha(c, strength.get().floatValue() * 0.6f), Theme.alpha(c, strength.get().floatValue()));
    }
}

final class WornSlots extends Tweak {
    private final Setting<Integer> below = count("below-percent", "From how many percent of durability down.", 20, 1, 90);

    WornSlots() { super(Visuals.Group.INTERFACE, "worn-slots", "Marks tools and armor that are about to break."); }

    @Override public void onActivate() {
        SlotMods.worn = this;
        SlotMods.changed();
    }

    @Override public void onDeactivate() {
        SlotMods.worn = null;
        SlotMods.changed();
    }

    void draw(ItemStack stack, int x, int y) {
        if (stack.isDamageableItem() && Readouts.left(stack) * 100 <= below.get()) SlotMods.GLASS.box(x, y, 16, 16, 4, 0x40FF6B78, 0xB0FF6B78);
    }
}

final class MatchingSlots extends Tweak {
    private final Setting<SettingColor> color = color("color", "Color of the mark.", CYAN);

    MatchingSlots() { super(Visuals.Group.INTERFACE, "matching-slots", "Point at something to light up every slot with more of the same."); }

    @Override public void onActivate() {
        SlotMods.matching = this;
        SlotMods.changed();
    }

    @Override public void onDeactivate() {
        SlotMods.matching = null;
        SlotMods.changed();
    }

    void draw(ItemStack stack, ItemStack like, int x, int y) {
        if (!stack.is(like.getItem())) return;
        int c = color.get().getPacked();
        SlotMods.GLASS.box(x, y, 16, 16, 4, Theme.alpha(c, 0.25f), Theme.alpha(c, 0.8f));
    }
}

final class ContainerSummary extends Tweak {
    private String said = "";
    private long at = -1;

    ContainerSummary() { super(Visuals.Group.INTERFACE, "container-summary", "How full the open chest is, and how much is in it."); }

    @Override public void onActivate() {
        SlotMods.summary = this;
        SlotMods.changed();
    }

    @Override public void onDeactivate() {
        SlotMods.summary = null;
        SlotMods.changed();
    }

    void draw(AbstractContainerMenu menu, int width) {
        if (at != HudOverlay.stamp()) {
            at = HudOverlay.stamp();
            int slots = 0, used = 0, items = 0;
            for (Slot slot : menu.slots) {
                if (slot.container instanceof Inventory) continue;
                slots++;
                if (!slot.hasItem()) continue;
                used++;
                items += slot.getItem().getCount();
            }
            said = slots < 5 ? "" : used + " / " + slots + " slots • " + items + " items";
        }
        if (said.isEmpty()) return;
        Glass p = SlotMods.GLASS;
        float w = p.textWidth(said, 8) + 14, x = (width - w) / 2f;
        p.glow(x, -17, w, 14, 7, Theme.accent(), 2);
        p.box(x, -17, w, 14, 7, Theme.frost(), Theme.edge());
        HudOverlay.text(p, said, x + 7, -10, 8, Theme.text());
    }
}
