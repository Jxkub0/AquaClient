/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.lang.management.ManagementFactory;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;
import java.util.Locale;
import meteordevelopment.meteorclient.settings.Setting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.Connection;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Pills that read one thing off the game. Like every pill they are only asked while they are on, a few times a second. */
final class Readouts {
    private static final String HIDDEN = "hidden";
    private static final List<IntegerProperty> AGES = List.of(BlockStateProperties.AGE_1, BlockStateProperties.AGE_2, BlockStateProperties.AGE_3,
        BlockStateProperties.AGE_4, BlockStateProperties.AGE_5, BlockStateProperties.AGE_7);
    private static final String[] MOONS = {"Full", "Waning gibbous", "Third quarter", "Waning crescent", "New", "Waxing crescent", "First quarter", "Waxing gibbous"};
    private static final String[] NOTES = {"F#", "G", "G#", "A", "A#", "B", "C", "C#", "D", "D#", "E", "F"};

    private Readouts() {}

    static String say(String format, Object... values) { return String.format(Locale.ROOT, format, values); }

    /** Ticks as minutes and seconds. */
    static String time(long ticks) {
        long s = Math.max(0, ticks) / 20;
        return s < 3600 ? say("%d:%02d", s / 60, s % 60) : say("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
    }

    /** What is left of something that wears out, 0..1, or 1 if it does not. */
    static float left(ItemStack stack) { return stack.isDamageableItem() ? 1 - (float) stack.getDamageValue() / stack.getMaxDamage() : 1; }

    /** An arrow for a point of the map, seen from where the player looks. */
    static String arrow(Player player, Vec3 to) {
        double yaw = Math.toDegrees(Math.atan2(player.getX() - to.x, to.z - player.getZ()));
        return new String[]{"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"}[Math.floorMod(Math.round(Mth.wrapDegrees((float) yaw - player.getYRot()) / 45), 8)];
    }

    private abstract static class Look extends Pill {
        Look(String name, String label, String description) { super(name, label, 2, description); }

        @Override final String now() {
            return mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? at(hit.getBlockPos(), mc.level.getBlockState(hit.getBlockPos())) : "";
        }

        /** What to say about this block, or an empty text for nothing. */
        abstract String at(BlockPos pos, BlockState state);
    }

    static List<HudVisual> all() {
        return List.of(
            new Pill("frame-time", "Frame", 5, "How long one frame takes, in milliseconds.") {
                @Override String now() {
                    int fps = Math.max(1, mc.getFps());
                    tint = fps < 30 ? Theme.WARN : fps < 60 ? Theme.AMBER : 0;
                    return say("%.1f ms", 1000f / fps);
                }
            },
            new Pill("chunk-position", "Chunk", 4, "Where you stand within your chunk.") {
                @Override String now() {
                    BlockPos at = mc.player.blockPosition();
                    return (at.getX() & 15) + " / " + (at.getY() & 15) + " / " + (at.getZ() & 15);
                }
            },
            new Pill("portal-coords", "Portal", 4, "Where a portal from here leads to in the Nether, or from there to the Overworld.") {
                @Override String now() {
                    if (Config.data.safeStream) return HIDDEN;
                    BlockPos at = mc.player.blockPosition();
                    if (mc.level.dimension() == Level.NETHER) return at.getX() * 8 + " / " + at.getZ() * 8;
                    return mc.level.dimension() == Level.OVERWORLD ? Math.floorDiv(at.getX(), 8) + " / " + Math.floorDiv(at.getZ(), 8) : "none here";
                }
            },
            new Pill("angle-display", "Angle", 1, "Your yaw and pitch to a hundredth of a degree.") {
                @Override String now() { return say("%.2f° / %.2f°", Mth.wrapDegrees(mc.player.getYRot()), mc.player.getXRot()); }
            },
            new Pill("dimension-display", "Dimension", 20, "The dimension you are in.") {
                @Override String now() {
                    String path = mc.level.dimension().identifier().getPath().replace("the_", "").replace('_', ' ');
                    return path.isEmpty() ? "Unknown" : Character.toUpperCase(path.charAt(0)) + path.substring(1);
                }
            },
            new Pill("date-display", "Date", 200, "Today's date, the way your computer writes it.") {
                @Override String now() { return LocalDate.now().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)); }
            },
            new Pill("weather-display", "Weather", 20, "Rain, snow or thunder where you are.") {
                @Override String now() {
                    if (!mc.level.isRaining()) return "Clear";
                    String falls = switch (mc.level.getPrecipitationAt(mc.player.blockPosition())) {
                        case RAIN -> "Rain";
                        case SNOW -> "Snow";
                        case NONE -> "Cloudy";
                    };
                    return mc.level.isThundering() ? "Thunder • " + falls : falls;
                }
            },
            new Pill("moon-phase", "Moon", 100, "Tonight's moon: the fuller, the more slimes in swamps.") {
                @Override String now() { return MOONS[(int) Math.floorMod(mc.level.getOverworldClockTime() / 24000, 8L)]; }
            },
            new Pill("entity-counter", "Entities", 10, "How many entities are loaded around you.") {
                @Override String now() { return String.valueOf(mc.level.getEntityCount()); }
            },
            new Pill("player-counter", "Players", 20, "How many players are on the server, and how many of them near you.") {
                @Override String now() { return mc.getConnection() == null ? "–" : mc.getConnection().getOnlinePlayers().size() + " • " + Math.max(0, mc.level.players().size() - 1) + " near"; }
            },
            new Pill("chunk-counter", "Chunks", 20, "How many chunks are loaded, and how far you see.") {
                @Override String now() { return mc.level.getChunkSource().getLoadedChunksCount() + " • " + mc.options.getEffectiveRenderDistance() + " far"; }
            },
            new Pill("packet-rate", "Packets", 20, "Packets per second from the server and to it.") {
                @Override String now() {
                    if (mc.getConnection() == null) return "–";
                    Connection line = mc.getConnection().getConnection();
                    return "↓ " + Math.round(line.getAverageReceivedPackets()) + "  ↑ " + Math.round(line.getAverageSentPackets());
                }
            },
            new Pill("cpu-display", "CPU", 40, "How busy your processor is, and the game's share of that.") {
                @Override String now() {
                    if (!(ManagementFactory.getOperatingSystemMXBean() instanceof com.sun.management.OperatingSystemMXBean os)) return "unknown";
                    long all = Math.round(os.getCpuLoad() * 100), own = Math.round(os.getProcessCpuLoad() * 100);
                    if (all < 0 || own < 0) return "unknown";
                    tint = all > 90 ? Theme.WARN : all > 75 ? Theme.AMBER : 0;
                    return all + "% • game " + own + "%";
                }
            },
            new Pill("software-display", "Runs on", 100, "What kind of server you are on.") {
                @Override String now() {
                    if (Config.data.safeStream) return HIDDEN;
                    String brand = mc.getConnection() == null ? null : mc.getConnection().serverBrand();
                    if (brand == null || brand.isBlank()) return "unknown";
                    String plain = brand.replaceAll("§.", "").strip();
                    return plain.length() > 28 ? plain.substring(0, 27) + "…" : plain;
                }
            },
            new Pill("game-mode-display", "Mode", 20, "Your game mode and the world's difficulty.") {
                @Override String now() {
                    return (mc.gameMode == null ? "–" : mc.gameMode.getPlayerMode().getShortDisplayName().getString()) + " • " + mc.level.getDifficulty().getDisplayName().getString();
                }
            },
            new Pill("custom-text", "", 20, "Words of your own on the HUD.") {
                private final Setting<String> words = text("words", "What it says.", "Aqua Client");

                @Override String now() { return words.get().length() > 80 ? words.get().substring(0, 80) : words.get(); }
            },
            new Pill("look-distance", "Distance", 2, "How far away the block or creature you look at is.") {
                private final Setting<Integer> far = count("range", "How far it reaches, in blocks.", 64, 8, 256);

                @Override String now() {
                    HitResult hit = mc.hitResult != null && mc.hitResult.getType() != HitResult.Type.MISS ? mc.hitResult : mc.player.pick(far.get(), 1, false);
                    return hit.getType() == HitResult.Type.MISS ? "far" : say("%.1f blocks", hit.getLocation().distanceTo(mc.player.getEyePosition()));
                }
            },
            new Pill("vehicle-speed", "Riding", 4, "How fast your boat, minecart or mount goes. Only shown while you ride.") {
                private Vec3 before;
                private long then;

                @Override String now() {
                    Entity ride = mc.player.getRootVehicle();
                    long stamp = HudOverlay.stamp(), passed = stamp - then;
                    then = stamp;
                    if (ride == mc.player) {
                        before = null;
                        return "";
                    }
                    Vec3 here = ride.position();
                    double way = before == null || passed <= 0 || passed > 20 ? 0 : Math.hypot(here.x - before.x, here.z - before.z);
                    before = here;
                    return say("%.1f b/s", passed <= 0 ? 0 : way * 20 / passed);
                }
            },
            new Pill("mount-stats", "Mount", 10, "Health, speed and jump height of the horse you ride.") {
                @Override String now() {
                    if (!(mc.player.getVehicle() instanceof AbstractHorse horse)) return "";
                    double v = horse.getAttributeValue(Attributes.JUMP_STRENGTH);
                    return say("%.0f hp • %.1f b/s • %.1f high", horse.getMaxHealth(), horse.getAttributeValue(Attributes.MOVEMENT_SPEED) * 42.16,
                        -0.1817584952 * v * v * v + 3.689713992 * v * v + 2.128599134 * v - 0.343930367);
                }
            },
            new Pill("elytra-status", "Elytra", 4, "Speed while gliding, and how long your elytra lasts.") {
                private final Setting<Boolean> flying = flag("only-while-gliding", "Leave it out on the ground.", true);

                @Override String now() {
                    ItemStack chest = mc.player.getItemBySlot(EquipmentSlot.CHEST);
                    boolean glides = mc.player.isFallFlying();
                    if (!glides && (flying.get() || !chest.has(DataComponents.GLIDER))) return "";
                    // A second of gliding costs a point of durability, and at the last one the wings stay shut.
                    int seconds = chest.isDamageableItem() ? chest.getMaxDamage() - chest.getDamageValue() - 1 : 0;
                    tint = seconds < 30 ? Theme.WARN : seconds < 90 ? Theme.AMBER : 0;
                    return (glides ? say("%.0f b/s • ", mc.player.getDeltaMovement().length() * 20) : "") + time(seconds * 20L);
                }
            },
            new Pill("fall-distance", "Fall", 1, "How deep you have fallen, and what that would cost.") {
                @Override String now() {
                    double deep = mc.player.fallDistance;
                    if (deep < 2) return "";
                    long hurt = Math.max(0, Math.round(Math.ceil(deep - mc.player.getAttributeValue(Attributes.SAFE_FALL_DISTANCE))));
                    tint = hurt >= mc.player.getHealth() ? Theme.WARN : hurt > 0 ? Theme.AMBER : 0;
                    return say("%.1f blocks • %.1f hearts", deep, hurt / 2f);
                }
            },
            new Pill("health-display", "Health", 1, "Your health in numbers, with absorption.") {
                @Override String now() {
                    float own = mc.player.getHealth(), more = mc.player.getAbsorptionAmount();
                    tint = own <= mc.player.getMaxHealth() * 0.25f ? Theme.WARN : own <= mc.player.getMaxHealth() * 0.5f ? Theme.AMBER : 0;
                    return say(more > 0 ? "%.1f + %.1f / %.0f" : "%.1f / %3$.0f", own, more, mc.player.getMaxHealth());
                }
            },
            new Pill("hunger-display", "Food", 5, "Hunger and saturation in numbers.") {
                @Override String now() {
                    int food = mc.player.getFoodData().getFoodLevel();
                    tint = food <= 6 ? Theme.WARN : food < 18 ? Theme.AMBER : 0;
                    return say("%d / 20 • %.1f", food, mc.player.getFoodData().getSaturationLevel());
                }
            },
            new Pill("air-display", "Air", 2, "How long you can hold your breath. Only shown under water.") {
                @Override String now() {
                    int air = mc.player.getAirSupply();
                    if (air >= mc.player.getMaxAirSupply()) return "";
                    tint = air < 60 ? Theme.WARN : air < 140 ? Theme.AMBER : 0;
                    return say("%.1f s", Math.max(0, air) / 20f);
                }
            },
            new Pill("armor-points", "Armor", 10, "Your armor and its toughness in numbers.") {
                @Override String now() { return say("%d • %.0f tough", mc.player.getArmorValue(), mc.player.getAttributeValue(Attributes.ARMOR_TOUGHNESS)); }
            },
            new Pill("experience-display", "XP", 5, "Your level, and how much is missing to the next one.") {
                @Override String now() {
                    int needs = mc.player.getXpNeededForNextLevel();
                    return "Level " + mc.player.experienceLevel + " • " + Math.round((1 - mc.player.experienceProgress) * needs) + " to go";
                }
            },
            new Pill("tool-durability", "Tool", 5, "How many uses what you hold still has.") {
                @Override String now() {
                    ItemStack held = mc.player.getMainHandItem();
                    if (!held.isDamageableItem()) return "";
                    float left = left(held);
                    tint = left < 0.1f ? Theme.WARN : left < 0.3f ? Theme.AMBER : 0;
                    return held.getMaxDamage() - held.getDamageValue() + " / " + held.getMaxDamage();
                }
            },
            new Pill("free-slots", "Free slots", 10, "How many slots of your inventory are empty.") {
                @Override String now() {
                    int free = 0;
                    for (int i = 0; i < 36; i++) if (mc.player.getInventory().getItem(i).isEmpty()) free++;
                    tint = free == 0 ? Theme.WARN : free < 4 ? Theme.AMBER : 0;
                    return String.valueOf(free);
                }
            },
            new Look("mining-time", "Mining", "How long the block you look at takes with what you hold.") {
                @Override String at(BlockPos pos, BlockState state) {
                    float step = state.getDestroyProgress(mc.player, mc.level, pos);
                    if (step <= 0) return "unbreakable";
                    boolean fits = !state.requiresCorrectToolForDrops() || mc.player.getMainHandItem().isCorrectToolForDrops(state);
                    tint = fits ? 0 : Theme.AMBER;
                    return (step >= 1 ? "instant" : say("%.2f s", Math.ceil(1 / step) / 20)) + (fits ? "" : " • drops nothing");
                }
            },
            new Look("crop-growth", "Growth", "How ripe the plant you look at is.") {
                @Override String at(BlockPos pos, BlockState state) {
                    for (IntegerProperty age : AGES)
                        if (state.hasProperty(age)) {
                            int now = state.getValue(age), most = age.getPossibleValues().getLast();
                            tint = now >= most ? Theme.CHECK : 0;
                            return now >= most ? "ripe" : now * 100 / most + "%";
                        }
                    return "";
                }
            },
            new Look("redstone-info", "Redstone", "Power, delay or fill level of the block you look at.") {
                @Override String at(BlockPos pos, BlockState state) {
                    if (state.hasProperty(BlockStateProperties.POWER)) return "power " + state.getValue(BlockStateProperties.POWER);
                    if (state.hasProperty(BlockStateProperties.DELAY)) return "delay " + state.getValue(BlockStateProperties.DELAY);
                    if (state.hasProperty(BlockStateProperties.LEVEL_COMPOSTER)) return "filled " + state.getValue(BlockStateProperties.LEVEL_COMPOSTER) + " / 8";
                    if (state.hasProperty(BlockStateProperties.LEVEL_HONEY)) return "honey " + state.getValue(BlockStateProperties.LEVEL_HONEY) + " / 5";
                    return state.hasProperty(BlockStateProperties.POWERED) ? state.getValue(BlockStateProperties.POWERED) ? "on" : "off" : "";
                }
            },
            new Look("note-info", "Note", "Pitch and instrument of the note block you look at.") {
                @Override String at(BlockPos pos, BlockState state) {
                    if (!state.hasProperty(BlockStateProperties.NOTE)) return "";
                    int note = state.getValue(BlockStateProperties.NOTE);
                    return NOTES[note % 12] + " (" + note + ") • " + state.getValue(BlockStateProperties.NOTEBLOCK_INSTRUMENT).getSerializedName().replace('_', ' ');
                }
            },
            new Pill("sleep-timer", "Night", 20, "How long until you can sleep, or until morning.") {
                @Override String now() {
                    long of = Math.floorMod(mc.level.getOverworldClockTime(), 24000L);
                    if (of >= 12542 && of < 23460) {
                        tint = Theme.AMBER;
                        return "morning in " + time(23460 - of);
                    }
                    return "in " + time(Math.floorMod(12542 - of, 24000L));
                }
            },
            new Pill("last-death", "Died at", 10, "Where you last died, how far that is, and which way.") {
                @Override String now() {
                    GlobalPos died = mc.player.getLastDeathLocation().orElse(null);
                    if (died == null) return "nowhere yet";
                    if (Config.data.safeStream) return HIDDEN;
                    if (died.dimension() != mc.level.dimension()) return "another dimension";
                    BlockPos at = died.pos();
                    return at.getX() + " / " + at.getY() + " / " + at.getZ() + " • " + Math.round(Math.sqrt(at.distSqr(mc.player.blockPosition()))) + " m " + arrow(mc.player, Vec3.atCenterOf(at));
                }
            },
            new Pill("spawn-compass", "Spawn", 5, "How far the world's spawn is, and which way.") {
                @Override String now() {
                    if (Config.data.safeStream) return HIDDEN;
                    var spawn = mc.level.getRespawnData();
                    if (spawn.dimension() != mc.level.dimension()) return "another dimension";
                    BlockPos at = spawn.pos();
                    return Math.round(Math.hypot(at.getX() - mc.player.getX(), at.getZ() - mc.player.getZ())) + " m " + arrow(mc.player, Vec3.atCenterOf(at));
                }
            },
            new Pill("shield-status", "Shield", 2, "Whether your shield is up, ready or knocked out.") {
                @Override String now() {
                    ItemStack shield = mc.player.getOffhandItem().has(DataComponents.BLOCKS_ATTACKS) ? mc.player.getOffhandItem() : mc.player.getMainHandItem();
                    if (!shield.has(DataComponents.BLOCKS_ATTACKS)) return "";
                    boolean out = mc.player.getCooldowns().isOnCooldown(shield), up = mc.player.isBlocking();
                    tint = out ? Theme.WARN : up ? Theme.CHECK : 0;
                    return out ? "disabled" : up ? "up" : "ready";
                }
            },
            new Pill("critical-indicator", "Critical", 1, "Lights up while a hit would be a critical one.") {
                @Override String now() {
                    boolean ready = mc.player.fallDistance > 0 && !mc.player.onGround() && !mc.player.onClimbable() && !mc.player.isInWater() && !mc.player.isPassenger()
                        && !mc.player.isSprinting() && mc.player.getAttackStrengthScale(0.5f) > 0.9f;
                    tint = ready ? Theme.CHECK : Theme.faint();
                    return ready ? "now" : "no";
                }
            },
            new Pill("attack-speed", "Attack", 10, "Damage and speed of what you hold.") {
                @Override String now() { return say("%.1f • %.2f per second", value(Attributes.ATTACK_DAMAGE), value(Attributes.ATTACK_SPEED)); }

                private double value(Holder<Attribute> of) { return mc.player.getAttributeValue(of); }
            });
    }

    /** What is left of a living thing's health, for a bar. */
    static float health(LivingEntity of) { return Math.clamp(of.getHealth() / Math.max(1, of.getMaxHealth()), 0, 1); }
}
