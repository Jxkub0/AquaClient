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
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class DxmyTotems extends Nova {
    private static final Map<String, String> STYLES = new LinkedHashMap<>();
    public final ModeSetting style = this.add(
        new ModeSetting("Style", "Which totem you see in your hand, your inventory and when one pops.", "Midnight", STYLES.keySet().toArray(String[]::new))
    );
    public final BooleanSetting smallPop = this.add(
        new BooleanSetting("Small Pop", "Shrinks the totem that fills the screen when one pops, so you can still see the fight.", false)
    );

    public DxmyTotems() {
        super(Visuals.Group.MODELS, "Dxmy's Totems", "Swaps the totem of undying for one of Dxmy's totems. Only you see it.");
    }

    public static Identifier model(ItemStack stack, Identifier original) {
        DxmyTotems totems = Nova.get(DxmyTotems.class);
        if (totems != null && totems.isEnabled() && stack.is(Items.TOTEM_OF_UNDYING)) {
            String id = STYLES.getOrDefault(totems.style.get(), "midnight");
            Identifier model = Identifier.fromNamespaceAndPath("aquaclient", "totem/" + id + (totems.smallPop.get() ? "_small" : ""));
            if (Fallback.whole(model)) return model;
            Fallback.report("The " + totems.style.get() + " totem didn't load", "showing the usual one", null);
            return original;
        } else {
            return original;
        }
    }

    static {
        STYLES.put("Classic", "vanilla");
        STYLES.put("Faded", "vanilla_faded");
        STYLES.put("Blue & Purple", "blue_purple");
        STYLES.put("Midnight", "midnight");
        STYLES.put("Lavender", "lavender");
        STYLES.put("Purple", "purple");
        STYLES.put("White & Purple", "white_purple");
        STYLES.put("Ghost", "white_grey");
        STYLES.put("Angel", "angel");
        STYLES.put("Smoke", "transparent_grey");
        STYLES.put("Shadow", "pacho_black");
        STYLES.put("Frost", "pacho_blue");
        STYLES.put("Axolotl", "axolotl");
        STYLES.put("Rainbow", "rainbow");
        STYLES.put("Bat", "deception_yellow");
        STYLES.put("Kitty", "kitty");
        STYLES.put("KFC", "kfc");
        STYLES.put("Gold Statue", "gold_statue");
    }
}
