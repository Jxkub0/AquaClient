/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import dev.aqua.mixin.WindowAccessor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import meteordevelopment.meteorclient.events.entity.player.InteractBlockEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

/** A mod that adds to what the tooltip of an item says. The lines are made once for a stack and a moment, not for every frame. */
abstract class Tip extends Tweak {
    private static Tip[] on = {};
    private static ItemStack last = ItemStack.EMPTY;
    private static List<Component> from = List.of(), made = List.of();
    private static long at;

    Tip(String name, String description) { super(Visuals.Group.INTERFACE, name, description); }

    @Override public void onActivate() {
        on = java.util.Arrays.copyOf(on, on.length + 1);
        on[on.length - 1] = this;
        last = ItemStack.EMPTY;
    }

    @Override public void onDeactivate() {
        on = java.util.Arrays.stream(on).filter(t -> t != this).toArray(Tip[]::new);
        last = ItemStack.EMPTY;
        from = made = List.of();
    }

    /** Adds to the lines, or changes them. The first is the name. */
    abstract void edit(ItemStack stack, List<Component> lines);

    static Component dim(String text) { return Component.literal(text).withStyle(ChatFormatting.GRAY); }
    /** Darker than the rest, but not as dark as the game's own: that cannot be read on glass. */
    static Component faint(String text) { return Component.literal(text).withColor(0x8198A8); }

    static List<Component> apply(ItemStack stack, List<Component> lines) {
        if (on.length == 0 || stack.isEmpty() || SlotMods.hidden()) return lines;
        if (stack == last && at == HudOverlay.stamp() && from.size() == lines.size()) return made;
        List<Component> out = new ArrayList<>(lines);
        for (Tip tip : on) {
            try {
                tip.edit(stack, out);
            } catch (RuntimeException e) {
                // Servers make up items that the game itself would never make.
            }
        }
        last = stack;
        from = lines;
        at = HudOverlay.stamp();
        return made = out;
    }
}

/** A picture in a tooltip, which is its own drawing. */
interface Picture extends TooltipComponent, ClientTooltipComponent {}

/** The twenty inventory mods of 1.2.5. */
final class InventorySet {
    private static boolean told;

    private InventorySet() {}

    /** Tells the game how to draw our pictures; once, and not before one is wanted. */
    static void pictures() {
        if (told) return;
        told = true;
        ClientTooltipComponentCallback.EVENT.register(data -> data instanceof Picture picture ? picture : null);
    }

    static String number(double v) { return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.1f", v); }

    static List<Visual> all() {
        return List.of(new ShulkerPreview(), new EnchantmentDescriptions(),
            new Tip("food-values", "How much hunger and saturation a food gives back, in its tooltip.") {
                private final Setting<Boolean> time = flag("eating-time", "Add how long it takes to eat.", false);

                @Override void edit(ItemStack stack, List<Component> lines) {
                    FoodProperties food = stack.get(DataComponents.FOOD);
                    if (food == null) return;
                    var eaten = stack.get(DataComponents.CONSUMABLE);
                    lines.add(dim("+" + food.nutrition() + " hunger • +" + InventorySet.number(food.saturation()) + " saturation"
                        + (time.get() && eaten != null ? " • " + InventorySet.number(eaten.consumeSeconds()) + " s" : "")));
                }
            },
            new Tip("durability-tooltip", "How much of a tool or piece of armor is left, as a number and in percent.") {
                @Override void edit(ItemStack stack, List<Component> lines) {
                    if (!stack.isDamageableItem()) return;
                    int most = stack.getMaxDamage(), left = most - stack.getDamageValue(), percent = Math.round(100f * left / most);
                    lines.add(Component.literal("Durability " + left + " / " + most + " • " + percent + "%")
                        .withStyle(percent <= 10 ? ChatFormatting.RED : percent <= 35 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
                }
            },
            new EffectBars(), new GlassDebug(), new ContainerSearch(), new SlotCounter(), new MapPreview(),
            new Tip("banner-layers", "How many patterns a banner or shield has.") {
                @Override void edit(ItemStack stack, List<Component> lines) {
                    BannerPatternLayers layers = stack.get(DataComponents.BANNER_PATTERNS);
                    if (!(stack.getItem() instanceof BannerItem) && (layers == null || layers.layers().isEmpty())) return;
                    int n = layers == null ? 0 : layers.layers().size();
                    lines.add(dim(n == 0 ? "No patterns" : n + (n == 1 ? " pattern" : " patterns") + (n >= 6 ? " • the loom adds no more" : " • room for " + (6 - n))));
                    if (n > 0) lines.add(faint("Place it, or put it in a loom, to see it large"));
                }
            },
            new Tip("repair-cost", "What the anvil adds for earlier repairs, and how many there were.") {
                @Override void edit(ItemStack stack, List<Component> lines) {
                    int cost = stack.getOrDefault(DataComponents.REPAIR_COST, 0);
                    if (!stack.isDamageableItem() && !stack.isEnchanted() && cost == 0) return;
                    int times = 0;
                    // Every use of an anvil doubles it and adds one.
                    for (int c = 0; c < cost && times < 31; c = AnvilMenu.calculateIncreasedRepairCost(c)) times++;
                    lines.add(cost >= 39 ? Component.literal("Anvil: too expensive now").withStyle(ChatFormatting.RED)
                        : dim(cost == 0 ? "Anvil: never used" : "Anvil: +" + cost + (cost == 1 ? " level" : " levels") + " • used " + times + "×"));
                }
            },
            new Tip("bundle-capacity", "How full a bundle is and what is most of it; how many pages a book has.") {
                @Override void edit(ItemStack stack, List<Component> lines) {
                    BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
                    if (bundle != null) {
                        int full = bundle.weight().result().map(w -> (int) Math.round(w.doubleValue() * 64)).orElse(0);
                        lines.add(dim(full + " / 64 full • " + bundle.size() + (bundle.size() == 1 ? " stack" : " stacks")));
                        List<ItemStack> most = bundle.itemCopies().sorted((a, b) -> b.getCount() - a.getCount()).limit(3).toList();
                        for (ItemStack s : most) lines.add(faint(s.getCount() + " × " + s.getHoverName().getString()));
                        if (bundle.size() > 3) lines.add(faint("and " + (bundle.size() - 3) + " more"));
                    }
                    var written = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
                    if (written != null) lines.add(dim(written.pages().size() + (written.pages().size() == 1 ? " page" : " pages")));
                    var writable = stack.get(DataComponents.WRITABLE_BOOK_CONTENT);
                    if (writable != null) lines.add(dim(writable.pages().size() + " / 100 pages"));
                }
            },
            new ArmorSummary(), new TradeComparison(), new BrewingHints(), new FuelTime(), new SlotHighlights(),
            new Tip("item-identifier", "The name of an item in the game's files, below its tooltip.") {
                private final Setting<Boolean> tags = flag("tags", "The groups it is in, while you hold Shift.", true);

                @Override void edit(ItemStack stack, List<Component> lines) {
                    // F3 + H says it already.
                    if (!mc.options.advancedItemTooltips) lines.add(faint(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()));
                    if (!tags.get()) return;
                    var all = stack.typeHolder().tags().toList();
                    if (all.isEmpty()) return;
                    if (!mc.hasShiftDown()) lines.add(faint(all.size() + (all.size() == 1 ? " tag • Shift" : " tags • Shift")));
                    else for (int i = 0; i < Math.min(12, all.size()); i++) lines.add(faint("#" + all.get(i).location()));
                }
            },
            new Tip("disc-info", "Song, composer and length of a music disc.") {
                @Override void edit(ItemStack stack, List<Component> lines) {
                    var disc = stack.get(DataComponents.JUKEBOX_PLAYABLE);
                    if (disc == null) return;
                    var song = disc.song().value();
                    String said = song.description().getString();
                    int dash = said.indexOf(" - ");
                    long seconds = Math.round(song.lengthInSeconds());
                    // The game's own line says both in one.
                    lines.removeIf(l -> l.getString().equals(said));
                    if (dash < 0) lines.add(dim(said));
                    else {
                        lines.add(dim("Song: " + said.substring(dash + 3)));
                        lines.add(dim("By " + said.substring(0, dash)));
                    }
                    lines.add(dim("Length: " + HudSet.clock(seconds)));
                }
            },
            new TitleCopy());
    }
}

/** The contents of a shulker box as a grid of glass, in the color of the box. */
final class ShulkerPreview extends Tip {
    private final Setting<Boolean> list = flag("hide-list", "Leave out the game's own list of what is in it.", true);
    private final Setting<Boolean> chests = flag("other-containers", "Chests, barrels and the like that keep their contents, too.", true);
    private ItemContainerContents known;
    private Grid grid;

    ShulkerPreview() { super("shulker-preview", "Shows what is in a shulker box as a small frosted grid in its tooltip."); }

    @Override public void onActivate() {
        super.onActivate();
        InventorySet.pictures();
        Hooks.shulkers = this;
    }

    @Override public void onDeactivate() {
        super.onDeactivate();
        Hooks.shulkers = null;
        known = null;
        grid = null;
    }

    private ItemContainerContents contents(ItemStack stack) {
        ItemContainerContents inside = stack.get(DataComponents.CONTAINER);
        if (inside == null || inside.size() == 0 || !(stack.getItem() instanceof BlockItem box) || !chests.get() && !(box.getBlock() instanceof ShulkerBoxBlock)) return null;
        return inside.nonEmptyItems().iterator().hasNext() ? inside : null;
    }

    @Override void edit(ItemStack stack, List<Component> lines) {
        if (list.get() && contents(stack) != null) lines.removeIf(l -> l.getContents() instanceof TranslatableContents words && words.getKey().startsWith("item.container."));
    }

    TooltipComponent picture(ItemStack stack) {
        ItemContainerContents inside = contents(stack);
        if (inside == null) return null;
        if (inside == known) return grid;
        known = inside;
        NonNullList<ItemStack> items = NonNullList.withSize(Math.clamp((inside.size() + 8) / 9 * 9, 27, 54), ItemStack.EMPTY);
        inside.copyInto(items);
        var dye = stack.getItem() instanceof BlockItem box && box.getBlock() instanceof ShulkerBoxBlock shulker ? shulker.getColor() : null;
        return grid = new Grid(items, dye == null ? 0xFFB48CDC : dye.getTextureDiffuseColor());
    }

    private record Grid(List<ItemStack> items, int color) implements Picture {
        @Override public int getHeight(Font font) { return items.size() / 9 * 18 + 8; }
        @Override public int getWidth(Font font) { return 9 * 18 + 4; }

        @Override public void extractImage(Font font, int x, int y, int w, int h, GuiGraphicsExtractor g) {
            Glass p = SlotMods.GLASS;
            p.g = g;
            int rows = items.size() / 9;
            p.box(x, y + 1, 9 * 18 + 4, rows * 18 + 4, 5, Theme.alpha(color, 0.16f), Theme.alpha(Theme.blend(color, 0xFFFFFFFF, 0.5f), 0.55f));
            for (int i = 0; i < items.size(); i++) {
                int cx = x + 2 + i % 9 * 18, cy = y + 3 + i / 9 * 18;
                p.box(cx + 0.5f, cy + 0.5f, 17, 17, 3, Theme.alpha(0xFFFFFFFF, 0.07f), Theme.alpha(0xFFFFFFFF, 0.14f));
                ItemStack s = items.get(i);
                if (s.isEmpty()) continue;
                g.item(s, cx + 1, cy + 1);
                g.itemDecorations(font, s, cx + 1, cy + 1);
            }
        }
    }
}

final class EnchantmentDescriptions extends Tip {
    private static final Map<String, String> SAY = new HashMap<>();

    static {
        String[] all = {"protection", "Less damage from almost everything", "fire_protection", "Less damage from fire, and you burn shorter", "feather_falling", "Less damage from falling",
            "blast_protection", "Less damage and knockback from explosions", "projectile_protection", "Less damage from arrows and other shots", "respiration", "Breathe longer under water",
            "aqua_affinity", "Mine at full speed under water", "thorns", "Sometimes hurts whoever hits you", "depth_strider", "Walk faster under water", "frost_walker", "Water turns to ice under your feet",
            "binding_curse", "Cannot be taken off once worn", "soul_speed", "Walk faster on soul sand and soul soil", "swift_sneak", "Walk faster while sneaking", "sharpness", "More damage to everything",
            "smite", "More damage to the undead", "bane_of_arthropods", "More damage to spiders and insects, and slows them", "knockback", "Pushes what you hit further away", "fire_aspect", "Sets what you hit on fire",
            "looting", "Mobs drop more", "sweeping_edge", "Sweeping hits do more damage", "efficiency", "Mines faster", "silk_touch", "Blocks drop themselves", "unbreaking", "Lasts longer",
            "fortune", "Ores and crops drop more", "power", "Arrows do more damage", "punch", "Arrows push further away", "flame", "Arrows set things on fire", "infinity", "Shoots without using up normal arrows",
            "luck_of_the_sea", "Better chances for treasure", "lure", "Fish bite sooner", "loyalty", "The trident comes back to you", "impaling", "More damage to creatures of the sea",
            "riptide", "Throws you along with it, in water or rain", "channeling", "Calls lightning during thunderstorms", "multishot", "Shoots three arrows at once", "quick_charge", "Loads faster",
            "piercing", "Arrows go through several targets", "density", "The mace does more damage the further you fall", "breach", "Armor protects less against the mace",
            "wind_burst", "Throws you up again after a smash", "mending", "Experience repairs it", "vanishing_curse", "Is gone when you die", "lunge", "The spear pulls you forward"};
        for (int i = 0; i < all.length; i += 2) SAY.put(all[i], all[i + 1]);
    }

    private final Setting<Boolean> books = flag("only-books", "Only on enchanted books.", false);

    EnchantmentDescriptions() { super("enchantment-descriptions", "Says in one line below each enchantment what it does."); }

    @Override void edit(ItemStack stack, List<Component> lines) {
        describe(stack.get(DataComponents.STORED_ENCHANTMENTS), lines);
        if (!books.get()) describe(stack.get(DataComponents.ENCHANTMENTS), lines);
    }

    private static void describe(ItemEnchantments all, List<Component> lines) {
        if (all == null) return;
        for (var e : all.entrySet()) {
            Holder<Enchantment> kind = e.getKey();
            String line = Enchantment.getFullname(kind, e.getIntValue()).getString(), says = kind.unwrapKey().map(k -> {
                String own = "enchantment." + k.identifier().getNamespace() + "." + k.identifier().getPath() + ".desc";
                // Mods and packs may bring their own words along.
                return net.minecraft.locale.Language.getInstance().has(own) ? I18n.get(own) : k.identifier().getNamespace().equals("minecraft") ? SAY.get(k.identifier().getPath()) : null;
            }).orElse(null);
            if (says == null) continue;
            for (int i = 1; i < lines.size(); i++)
                if (lines.get(i).getString().equals(line)) {
                    lines.add(i + 1, faint(" " + says));
                    break;
                }
        }
    }
}

/** How much of an effect is left of what it began with. The game does not say the latter, so the longest seen counts. */
final class EffectBars extends Tweak {
    final Setting<Boolean> hud = flag("hud", "On the Potion Effects widget, too.", true);
    private final Map<Holder<MobEffect>, Integer> longest = new HashMap<>();

    EffectBars() { super(Visuals.Group.INTERFACE, "effect-bars", "Slim bars that show how much of each potion effect is left."); }

    @Override public void onActivate() { Hooks.effectBars = this; }

    @Override public void onDeactivate() {
        Hooks.effectBars = null;
        longest.clear();
    }

    float left(MobEffectInstance e) {
        if (e.isInfiniteDuration()) return 1;
        int most = longest.merge(e.getEffect(), e.getDuration(), Math::max);
        // Drunk again with less left than before: it started over.
        if (mc.player != null && longest.size() > mc.player.getActiveEffects().size() + 4) longest.keySet().removeIf(k -> !mc.player.hasEffect(k));
        return Math.clamp((float) e.getDuration() / most, 0, 1);
    }

    static int color(MobEffectInstance e) { return 0xFF000000 | Theme.blend(e.getEffect().value().getColor() | 0xFF000000, 0xFFFFFFFF, 0.25f); }

    void draw(GuiGraphicsExtractor g, MobEffectInstance e, int x, int y, int w) {
        if (SlotMods.hidden()) return;
        SlotMods.GLASS.g = g;
        Widgets.bar(SlotMods.GLASS, x + 5, y + 27, w - 10, 2, left(e), color(e));
    }
}

/** What F3 says, in groups on glass instead of two walls of text. The charts stay as they are. */
final class GlassDebug extends Tweak {
    private static final class Pane {
        final String title;
        final List<String> names = new ArrayList<>(), values = new ArrayList<>();

        Pane(String title) { this.title = title; }

        void row(String name, String value) {
            names.add(name);
            values.add(value);
        }
    }

    private static final Glass GLASS = new Glass();
    private final Setting<Double> size = number("size", "How large it is.", 1, 0.6, 1.6);
    private final Setting<Boolean> properties = flag("block-states", "What state the block you look at is in.", true);
    private List<Pane> left = List.of(), right = List.of();
    private long at = -1;

    GlassDebug() { super(Visuals.Group.INTERFACE, "glass-debug", "The F3 screen as a few tidy cards of glass: place, world, speed and what you look at."); }

    @Override public void onActivate() { Hooks.debug = this; }

    @Override public void onDeactivate() {
        Hooks.debug = null;
        left = right = List.of();
    }

    boolean replaces() { return mc.player != null && mc.level != null && mc.debugEntries.isOverlayVisible() && !hidden() && !Shots.hiding(); }

    private void collect() {
        if (at == HudOverlay.stamp()) return;
        at = HudOverlay.stamp();
        boolean secret = Config.data.safeStream || mc.showOnlyReducedInfo();
        BlockPos me = mc.player.blockPosition();
        Pane place = new Pane("Place"), world = new Pane("World"), speed = new Pane("Performance"), target = new Pane("Target");
        place.row("XYZ", secret ? HudSet.HIDDEN : String.format(Locale.ROOT, "%.3f / %.3f / %.3f", mc.player.getX(), mc.player.getY(), mc.player.getZ()));
        if (!secret) {
            place.row("Block", me.getX() + " " + me.getY() + " " + me.getZ());
            place.row("Chunk", (me.getX() >> 4) + " " + (me.getZ() >> 4) + "  in " + (me.getX() & 15) + " " + (me.getZ() & 15) + "  r." + (me.getX() >> 9) + "." + (me.getZ() >> 9));
        }
        float yaw = net.minecraft.util.Mth.wrapDegrees(mc.player.getYRot());
        place.row("Facing", String.format(Locale.ROOT, "%s  %.1f / %.1f", HudSet.wind(yaw), yaw, mc.player.getXRot()));

        world.row("Biome", mc.level.getBiome(me).unwrapKey().map(k -> k.identifier().getPath()).orElse("unknown"));
        world.row("Dimension", secret && !mc.level.dimension().identifier().getNamespace().equals("minecraft") ? HudSet.HIDDEN : mc.level.dimension().identifier().getPath());
        world.row("Light", mc.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, me) + " block, " + mc.level.getBrightness(net.minecraft.world.level.LightLayer.SKY, me) + " sky");
        long time = mc.level.getOverworldClockTime();
        world.row("Day", Math.floorDiv(time, 24000L) + "  " + String.format(Locale.ROOT, "%02d:%02d", (Math.floorMod(time, 24000L) / 1000 + 6) % 24, Math.floorMod(time, 1000L) * 60 / 1000));
        world.row("Difficulty", mc.level.getDifficulty().getDisplayName().getString());

        Runtime r = Runtime.getRuntime();
        long used = r.totalMemory() - r.freeMemory();
        speed.row("FPS", String.valueOf(mc.getFps()));
        speed.row("Memory", used * 100 / r.maxMemory() + "%  " + (used >> 20) + " / " + (r.maxMemory() >> 20) + " MB");
        speed.row("Entities", mc.gameRenderer.gameRenderState().levelRenderState.lastEntityRenderStateCount + " / " + mc.level.getEntityCount());
        speed.row("Chunks", mc.level.getChunkSource().getLoadedChunksCount() + " loaded");
        if (!mc.isLocalServer()) speed.row("Ping", meteordevelopment.meteorclient.utils.player.PlayerUtils.getPing() + " ms");
        speed.row("Java", System.getProperty("java.version"));

        if (WorldSet.aimedAt() != null) {
            var on = WorldSet.aimedAt();
            target.row("Entity", BuiltInRegistries.ENTITY_TYPE.getKey(on.getType()).getPath());
            if (on instanceof net.minecraft.world.entity.LivingEntity living) target.row("Health", String.format(Locale.ROOT, "%.1f / %.1f", living.getHealth(), living.getMaxHealth()));
        } else if (WorldSet.aimed() != null) {
            BlockPos on = WorldSet.aimed();
            var state = mc.level.getBlockState(on);
            target.row("Block", BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
            if (!secret) target.row("At", on.getX() + " " + on.getY() + " " + on.getZ());
            if (properties.get()) state.getValues().limit(6).forEach(v -> target.row(v.property().getName(), v.valueName()));
            if (!state.getFluidState().isEmpty()) target.row("Fluid", BuiltInRegistries.FLUID.getKey(state.getFluidState().getType()).getPath());
        } else target.row("Nothing", "in reach");
        left = List.of(place, world);
        right = List.of(speed, target);
    }

    void draw(GuiGraphicsExtractor g, boolean leftSide) {
        collect();
        g.pose().pushMatrix();
        // Whatever scale F3 is set to, ours is the one of the rest of the client.
        g.pose().identity();
        float scale = Math.min(g.guiWidth() / 1288f, g.guiHeight() / 724f) * size.get().floatValue(), w = 290;
        g.pose().scale(scale, scale);
        GLASS.g = g;
        float x = leftSide ? 10 : g.guiWidth() / scale - w - 10, y = 10;
        for (Pane pane : leftSide ? left : right) {
            float h = 32 + pane.names.size() * 17;
            HudVisual.panel(GLASS, x, y, w, h, 13);
            // Read in front of a bright sky, too.
            GLASS.box(x, y, w, h, 13, 0x73101A26, 0);
            GLASS.text(pane.title, x + 14, y + 15, 14, Theme.accent());
            for (int i = 0; i < pane.names.size(); i++) {
                float cy = y + 33 + i * 17;
                GLASS.text(pane.names.get(i), x + 14, cy, 12, Theme.dim());
                GLASS.line(pane.values.get(i), x + 96, cy, 12, Theme.text(), w - 108);
            }
            y += h + 8;
        }
        g.pose().popMatrix();
    }
}

/** A field below chests and the inventory. What does not match goes dark. */
final class ContainerSearch extends SlotTweak {
    private final Setting<Boolean> inside = flag("look-inside", "Shulker boxes and bundles match by what is in them, too.", true);
    private final Setting<Boolean> keep = flag("keep-text", "Keep the words when you close the screen.", false);
    private final Map<ItemStack, Boolean> known = new IdentityHashMap<>();
    private EditBox box;
    private Screen on;
    private String wanted = "";
    private long at;

    ContainerSearch() { super("container-search", "A search field on chests and your inventory. What does not match goes dark. Ctrl F jumps into it."); }

    @Override public void onActivate() {
        super.onActivate();
        Hooks.search = this;
    }

    @Override public void onDeactivate() {
        super.onDeactivate();
        Hooks.search = null;
        if (box != null) {
            box.visible = false;
            box.setFocused(false);
        }
        box = null;
        on = null;
        wanted = "";
        known.clear();
    }

    /** A new field for a screen that opens, or null. */
    EditBox open(Screen screen) {
        if (!(screen instanceof AbstractContainerScreen<?>) || screen instanceof CreativeModeInventoryScreen || Panic.hidden()) return null;
        if (screen != on && !keep.get()) wanted = "";
        on = screen;
        WindowAccessor window = (WindowAccessor) screen;
        int w = Math.min(120, window.aqua$width() - 40), y = Math.min(screen.height - 18, window.aqua$top() + window.aqua$height() + 4);
        box = new EditBox(mc.font, window.aqua$left() + (window.aqua$width() - w) / 2, y, w, 16, Component.literal("Search"));
        box.setMaxLength(50);
        box.setHint(Component.literal("Search"));
        box.setValue(wanted);
        box.setResponder(s -> {
            wanted = s.strip().toLowerCase(Locale.ROOT);
            known.clear();
        });
        wanted = wanted.strip().toLowerCase(Locale.ROOT);
        known.clear();
        return box;
    }

    /** Whether the key was for the field. Letters must not close the screen or move things. */
    boolean key(Screen screen, KeyEvent event) {
        if (screen != on || box == null) return false;
        if (!box.isFocused()) {
            if (event.key() != com.mojang.blaze3d.platform.InputConstants.KEY_F || !event.hasControlDownWithQuirk()) return false;
            screen.setFocused(box);
            return true;
        }
        if (event.isEscape()) {
            screen.setFocused(null);
            box.setFocused(false);
            return true;
        }
        box.keyPressed(event);
        return true;
    }

    @Override void below(AbstractContainerMenu menu, Slot hovered, int width, int height) {
        if (box == null || mc.gui.screen() != on) return;
        // The recipe book pushes the window aside.
        WindowAccessor window = (WindowAccessor) on;
        box.setX(window.aqua$left() + (width - box.getWidth()) / 2);
        box.setY(Math.min(on.height - 18, window.aqua$top() + height + 4));
    }

    /** A click beside the field gives the keys back to the game. */
    void clicked(MouseButtonEvent event) { if (box != null && box.isFocused() && !box.isMouseOver(event.x(), event.y())) box.setFocused(false); }

    private boolean matches(ItemStack s) {
        if (HudOverlay.stamp() - at > 20) {
            at = HudOverlay.stamp();
            known.clear();
        }
        Boolean is = known.get(s);
        if (is == null) known.put(s, is = says(s) || inside.get() && within(s));
        return is;
    }

    private boolean says(ItemStack s) {
        return s.getHoverName().getString().toLowerCase(Locale.ROOT).contains(wanted) || s.getItemName().getString().toLowerCase(Locale.ROOT).contains(wanted)
            || BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().replace('_', ' ').contains(wanted);
    }

    private boolean within(ItemStack s) {
        ItemContainerContents box = s.get(DataComponents.CONTAINER);
        if (box != null && box.nonEmptyItemCopyStream().anyMatch(this::says)) return true;
        BundleContents bundle = s.get(DataComponents.BUNDLE_CONTENTS);
        return bundle != null && bundle.itemCopies().anyMatch(this::says);
    }

    private boolean searches() { return !wanted.isEmpty() && mc.gui.screen() == on; }

    @Override void over(ItemStack stack, int x, int y) {
        if (!searches()) return;
        if (matches(stack)) SlotMods.GLASS.box(x - 0.5f, y - 0.5f, 17, 17, 3, 0, Theme.accent());
        else SlotMods.GLASS.g.fill(x, y, x + 16, y + 16, 0xB0101824);
    }

    @Override void empty(Slot slot) { if (searches()) SlotMods.GLASS.g.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0x70101824); }
}

final class SlotCounter extends SlotTweak {
    private final Setting<Boolean> own = flag("inventory", "Your own inventory, too.", true);
    private final Setting<Boolean> free = flag("free-slots", "Say how many are free instead of how many are taken.", false);
    private final String[] said = {"", ""};
    private long at = -1;
    private AbstractContainerMenu of;

    SlotCounter() { super("slot-counter", "A small badge on chests and your inventory with how many slots are taken."); }

    @Override void below(AbstractContainerMenu menu, Slot hovered, int width, int height) {
        if (menu != of || HudOverlay.stamp() - at >= 4 || HudOverlay.stamp() < at) {
            of = menu;
            at = HudOverlay.stamp();
            int[] taken = new int[2], all = new int[2];
            for (Slot slot : menu.slots) {
                boolean mine = slot.container instanceof Inventory;
                // Armor and the off hand are no storage.
                if (mine && slot.getContainerSlot() >= 36) continue;
                all[mine ? 1 : 0]++;
                if (slot.hasItem()) taken[mine ? 1 : 0]++;
            }
            // Anvils, furnaces and crafting are no storage either.
            if (menu instanceof InventoryMenu || all[0] < 5 || menu instanceof net.minecraft.world.inventory.AbstractCraftingMenu) all[0] = 0;
            for (int i = 0; i < 2; i++) said[i] = all[i] == 0 ? "" : free.get() ? all[i] - taken[i] + " free" : taken[i] + " / " + all[i];
        }
        if (!said[0].isEmpty()) badge(said[0], width - 7, 9.5f);
        if (own.get() && !said[1].isEmpty()) badge(said[1], width - 7, menu instanceof InventoryMenu ? 74 : height - 89);
    }

    private static void badge(String says, float right, float cy) {
        Glass p = SlotMods.GLASS;
        float w = p.textWidth(says, 7.5f) + 9;
        p.box(right - w, cy - 5.5f, w, 11, 5.5f, Theme.frost(), Theme.edge());
        p.text(says, right - w + 4.5f, cy, 7.5f, Theme.text());
    }
}

final class MapPreview extends Tweak {
    private final Setting<Integer> size = count("size", "How large the picture is.", 80, 48, 128);
    private final Setting<Boolean> marks = flag("markers", "Players, banners and other marks on it.", true);

    MapPreview() { super(Visuals.Group.INTERFACE, "map-preview", "Shows a filled map in its tooltip. Not in Safe Stream, as maps give places away."); }

    @Override public void onActivate() {
        InventorySet.pictures();
        Hooks.maps = this;
    }

    @Override public void onDeactivate() { Hooks.maps = null; }

    TooltipComponent picture(ItemStack stack) {
        var id = stack.get(DataComponents.MAP_ID);
        MapItemSavedData data = id == null || mc.level == null || Config.data.safeStream ? null : MapItem.getSavedData(id, mc.level);
        if (data == null) return null;
        MapRenderState state = new MapRenderState();
        mc.getMapRenderer().extractRenderState(id, data, state);
        if (!marks.get()) state.decorations.clear();
        return new Sheet(state, size.get());
    }

    private record Sheet(MapRenderState state, int size) implements Picture {
        @Override public int getHeight(Font font) { return size + 8; }
        @Override public int getWidth(Font font) { return size + 4; }

        @Override public void extractImage(Font font, int x, int y, int w, int h, GuiGraphicsExtractor g) {
            Glass p = SlotMods.GLASS;
            p.g = g;
            p.box(x, y + 1, size + 4, size + 4, 5, Theme.frost(), Theme.edge());
            g.pose().pushMatrix();
            g.pose().translate(x + 2, y + 3);
            g.pose().scale(size / 128f, size / 128f);
            g.map(state);
            g.pose().popMatrix();
        }
    }
}

/** Armor, toughness and what protection adds up to, above the inventory. */
final class ArmorSummary extends SlotTweak {
    private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private final Setting<Integer> hit = count("example-hit", "The percentage is for a hit of this much damage.", 10, 1, 50);
    private String says = "";
    private long at = -1;

    ArmorSummary() { super("armor-summary", "How well your armor protects you, above the inventory: armor, toughness, protection and all of it in percent."); }

    @Override void below(AbstractContainerMenu menu, Slot hovered, int width, int height) {
        if (!(menu instanceof InventoryMenu) || mc.player == null) return;
        if (HudOverlay.stamp() - at >= 5 || HudOverlay.stamp() < at) {
            at = HudOverlay.stamp();
            double armor = mc.player.getAttributeValue(Attributes.ARMOR), tough = mc.player.getAttributeValue(Attributes.ARMOR_TOUGHNESS), damage = hit.get();
            int points = 0;
            for (EquipmentSlot slot : WORN)
                for (var e : mc.player.getItemBySlot(slot).getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet())
                    if (e.getKey().is(Enchantments.PROTECTION)) points += e.getIntValue();
            // The game's own sums: armor first, then what the enchantments leave.
            double after = damage * (1 - Math.clamp(armor - damage / (2 + tough / 4), armor * 0.2, 20) / 25) * (1 - Math.min(20, points) / 25.0);
            says = InventorySet.number(armor) + " armor • " + InventorySet.number(tough) + " tough • EPF " + Math.min(20, points) + " • " + Math.round((1 - after / damage) * 100) + "% less";
        }
        Glass p = SlotMods.GLASS;
        float w = p.textWidth(says, 8.5f) + 18, x = (width - w) / 2;
        HudVisual.panel(p, x, -19, w, 15, 7.5f);
        p.text(says, x + 9, -11.5f, 8.5f, Theme.text());
    }
}

/** Compares every trade with its normal price, and with the best you have seen for the same thing. */
final class TradeComparison extends Tweak {
    private final Setting<Boolean> seen = flag("compare-villagers", "Compare with other villagers of this session, too.", true);
    private final Map<String, Double> best = new HashMap<>();

    TradeComparison() { super(Visuals.Group.INTERFACE, "trade-comparison", "Tints the trades of villagers: green for a good price, red for one that went up."); }

    @Override public void onActivate() { Hooks.trades = this; }

    @Override public void onDeactivate() {
        Hooks.trades = null;
        best.clear();
        price = new IdentityHashMap<>();
    }

    private IdentityHashMap<MerchantOffer, String> price = new IdentityHashMap<>();

    void row(GuiGraphicsExtractor g, MerchantOffer offer, int x, int y) {
        if (SlotMods.hidden() || offer.isOutOfStock()) return;
        int now = offer.getCostA().getCount(), usual = offer.getBaseCostA().getCount();
        double each = (double) now / Math.max(1, offer.getResult().getCount());
        int tint = now < usual ? 0xFF6BE58F : now > usual ? 0xFFFF7A86 : 0;
        if (seen.get()) {
            // What it is, and what it is paid with. Enchanted things differ too much.
            String what = price.computeIfAbsent(offer, o -> o.getResult().isEnchanted() || o.getResult().is(Items.ENCHANTED_BOOK) ? ""
                : BuiltInRegistries.ITEM.getKey(o.getResult().getItem()) + "<" + BuiltInRegistries.ITEM.getKey(o.getCostA().getItem()));
            if (price.size() > 400) price.clear();
            if (!what.isEmpty()) {
                double lowest = best.merge(what, each, Math::min);
                if (tint == 0 && each > lowest * 1.05) tint = Theme.AMBER;
            }
        }
        if (tint == 0) return;
        SlotMods.GLASS.g = g;
        SlotMods.GLASS.box(x - 4, y - 1, 86, 18, 6, Theme.alpha(tint, 0.2f), Theme.alpha(tint, 0.65f));
    }
}

final class BrewingHints extends Tip {
    private static final Map<String, String> MADE = new HashMap<>();

    static {
        String[] all = {"mundane", "Water Bottle + Redstone or most other things", "thick", "Water Bottle + Glowstone Dust", "awkward", "Water Bottle + Nether Wart", "night_vision", "Awkward + Golden Carrot",
            "invisibility", "Night Vision + Fermented Spider Eye", "leaping", "Awkward + Rabbit's Foot", "fire_resistance", "Awkward + Magma Cream", "swiftness", "Awkward + Sugar",
            "slowness", "Swiftness or Leaping + Fermented Spider Eye", "turtle_master", "Awkward + Turtle Shell", "water_breathing", "Awkward + Pufferfish", "healing", "Awkward + Glistering Melon Slice",
            "harming", "Healing or Poison + Fermented Spider Eye", "poison", "Awkward + Spider Eye", "regeneration", "Awkward + Ghast Tear", "strength", "Awkward + Blaze Powder",
            "weakness", "Water Bottle + Fermented Spider Eye", "slow_falling", "Awkward + Phantom Membrane", "wind_charged", "Awkward + Breeze Rod", "weaving", "Awkward + Cobweb",
            "oozing", "Awkward + Slime Block", "infested", "Awkward + Stone"};
        for (int i = 0; i < all.length; i += 2) MADE.put(all[i], all[i + 1]);
    }

    BrewingHints() { super("brewing-hints", "Says in the tooltip of a potion how it is brewed."); }

    @Override void edit(ItemStack stack, List<Component> lines) {
        PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
        if (potion == null || potion.potion().isEmpty() || stack.is(Items.TIPPED_ARROW)) return;
        String name = potion.potion().get().unwrapKey().map(k -> k.identifier().getNamespace().equals("minecraft") ? k.identifier().getPath() : "").orElse(""), kind = name;
        String more = "";
        if (name.startsWith("long_")) {
            kind = name.substring(5);
            more = " + Redstone";
        } else if (name.startsWith("strong_")) {
            kind = name.substring(7);
            more = " + Glowstone Dust";
        }
        String how = MADE.get(kind);
        if (how == null) return;
        String last = stack.is(Items.SPLASH_POTION) ? " + Gunpowder" : stack.is(Items.LINGERING_POTION) ? " + Gunpowder + Dragon's Breath" : "";
        lines.add(faint("Brew: " + how + more + last));
    }
}

final class FuelTime extends Tip {
    /** How long the game's own fuels burn, by the name of the value in its data. In ticks. */
    private static final Map<String, Integer> TICKS = Map.ofEntries(Map.entry("time_bamboo", 50), Map.entry("time_blaze_rod", 2400), Map.entry("time_boats", 1200), Map.entry("time_coal", 1600),
        Map.entry("time_coal_block", 16000), Map.entry("time_dried_kelp_block", 4001), Map.entry("time_dry_plants", 100), Map.entry("time_hanging_signs", 800), Map.entry("time_lava_bucket", 20000),
        Map.entry("time_roots", 300), Map.entry("time_wood_blocks", 300), Map.entry("time_wood_items_extra_small", 100), Map.entry("time_wood_items_large", 200), Map.entry("time_wood_items_small", 300),
        Map.entry("time_wood_slabs", 150), Map.entry("time_wool", 100), Map.entry("time_wool_carpets", 67), Map.entry("time_wool_slabs", 50));
    private final Setting<Boolean> all = flag("whole-stack", "Add it for the whole stack.", true);

    FuelTime() { super("fuel-time", "How long a fuel burns in a furnace, and how many things it smelts."); }

    @Override void edit(ItemStack stack, List<Component> lines) {
        CookingFuel fuel = stack.get(DataComponents.COOKING_FUEL);
        if (fuel == null) return;
        int ticks = switch (fuel.burnTime()) {
            case ResolvableInt.Constant fixed -> fixed.value();
            case ResolvableInt.Reference named -> TICKS.getOrDefault(named.key().identifier().getPath().replaceAll(".*/", ""), 0);
            default -> 0;
        };
        if (ticks <= 0) return;
        lines.add(dim("Fuel: " + InventorySet.number(ticks / 20.0) + " s • smelts " + InventorySet.number(Math.floor(ticks / 20.0) / 10)));
        if (all.get() && stack.getCount() > 1) lines.add(faint("All " + stack.getCount() + ": smelts " + InventorySet.number(Math.floor(ticks / 20.0 * stack.getCount()) / 10)));
    }
}

final class SlotHighlights extends SlotTweak {
    private final Setting<Boolean> none = flag("empty-slots", "Mark slots with nothing in them.", true);
    private final Setting<SettingColor> noneColor = color("empty-color", "Color of empty slots.", CYAN);
    private final Setting<Boolean> full = flag("full-stacks", "Mark stacks that hold no more.", true);
    private final Setting<SettingColor> fullColor = color("full-color", "Color of full stacks.", new SettingColor(120, 230, 150));
    private final Setting<Double> strength = number("strength", "How strong the marks are.", 0.18, 0.03, 0.8);

    SlotHighlights() { super("slot-highlights", "Soft marks on empty slots and on full stacks while you sort your things."); }

    @Override void behind(ItemStack stack, int x, int y) {
        if (full.get() && stack.getMaxStackSize() > 1 && stack.getCount() >= stack.getMaxStackSize()) mark(x, y, fullColor.get().getPacked());
    }

    @Override void empty(Slot slot) { if (none.get()) mark(slot.x, slot.y, noneColor.get().getPacked()); }

    private void mark(int x, int y, int color) {
        float a = strength.get().floatValue();
        SlotMods.GLASS.box(x, y, 16, 16, 3, Theme.alpha(color, a), Theme.alpha(color, Math.min(1, a * 1.6f)));
    }
}

/** Copies what a container is called and where it stands. */
final class TitleCopy extends SlotTweak {
    private final Setting<Boolean> where = flag("coordinates", "Copy where it stands, too.", true);
    private BlockPos clicked;
    private long at;
    private Screen on;
    private float x;
    private float hover;

    TitleCopy() { super("title-copy", "A small button beside the title of a container that copies its name and coordinates."); }

    @Override public void onActivate() {
        super.onActivate();
        Hooks.copy = this;
    }

    @Override public void onDeactivate() {
        super.onDeactivate();
        Hooks.copy = null;
        on = null;
    }

    @EventHandler
    private void onInteract(InteractBlockEvent event) {
        clicked = event.result.getBlockPos().immutable();
        at = System.nanoTime();
    }

    @Override void below(AbstractContainerMenu menu, Slot hovered, int width, int height) {
        Screen screen = mc.gui.screen();
        if (menu instanceof InventoryMenu || menu instanceof net.minecraft.world.inventory.MerchantMenu || screen == null) return;
        if (screen != on) {
            on = screen;
            // Opened by hand a moment ago, or by a command.
            if (System.nanoTime() - at > 5_000_000_000L) clicked = null;
        }
        x = Math.min(width - 60, ((WindowAccessor) screen).aqua$title() + mc.font.width(VanillaGlass.lettering(screen.getTitle().getVisualOrderText())) + 4);
        Glass p = SlotMods.GLASS;
        double mx = mc.mouseHandler.getScaledXPos(mc.getWindow()) - ((WindowAccessor) screen).aqua$left(), my = mc.mouseHandler.getScaledYPos(mc.getWindow()) - ((WindowAccessor) screen).aqua$top();
        hover = Glass.ease(hover, within(mx, my) ? 1 : 0, 16);
        p.box(x, 4, 11, 11, 3.5f, Theme.blend(Theme.pill(), Theme.active(), hover), Theme.edge());
        p.box(x + 3, 6.2f, 4.4f, 5, 1, 0, Theme.text());
        p.box(x + 4.4f, 7.6f, 4.4f, 5, 1, Theme.frost(), Theme.text());
    }

    private boolean within(double mx, double my) { return mx >= x && mx < x + 11 && my >= 4 && my < 15; }

    /** Whether the click was for the button. */
    boolean click(Screen screen, MouseButtonEvent event) {
        if (screen != on || SlotMods.hidden() || event.button() != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) return false;
        WindowAccessor window = (WindowAccessor) screen;
        if (!within(event.x() - window.aqua$left(), event.y() - window.aqua$top())) return false;
        String says = screen.getTitle().getString();
        if (where.get() && clicked != null && mc.level != null) says += " @ " + WorldSet.place(clicked) + " (" + mc.level.dimension().identifier().getPath() + ")";
        mc.keyboardHandler.setClipboard(says);
        Toasts.push(name, "Copied", Toasts.Kind.GOOD);
        return true;
    }
}
