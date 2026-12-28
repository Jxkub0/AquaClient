package aurick.opsec.mod;

import aurick.opsec.mod.config.OpsecConfig;
import aurick.opsec.mod.config.OpsecConfigScreen;
import aurick.opsec.mod.config.SpoofSettings;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ObjectShare;
import net.minecraft.client.gui.screens.Screen;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Lets another mod show OpSec's settings in its own menu. Everything goes through Fabric Loader's object share
 * and uses JDK and Minecraft types only, so neither mod is compiled against the other.
 *
 * <p>Added for the Aqua Client port. Settings go by their name in opsec.json; modes are given as text.</p>
 */
public final class AquaBridge {
    private static volatile boolean toastsMuted, alertsMuted;

    private AquaBridge() {}

    static void publish() {
        ObjectShare share = FabricLoader.getInstance().getObjectShare();
        share.put("opsec:get", (Function<String, Object>) AquaBridge::get);
        share.put("opsec:set", (BiConsumer<String, Object>) AquaBridge::set);
        share.put("opsec:managed_by", (Function<String, String>) AquaBridge::managedBy);
        share.put("opsec:screen", (Function<Screen, Screen>) OpsecConfigScreen::new);
        share.put("opsec:mute_toasts", (Consumer<Boolean>) muted -> toastsMuted = muted);
        share.put("opsec:mute_alerts", (Consumer<Boolean>) muted -> alertsMuted = muted);
    }

    /** True while the other mod keeps the screen clear. Not saved, and the setting itself stays as it is. */
    public static boolean toastsMuted() { return toastsMuted; }

    /** The same for the messages in chat. */
    public static boolean alertsMuted() { return alertsMuted; }

    /** Null for a name OpSec does not know. */
    private static Object get(String name) {
        SpoofSettings s = OpsecConfig.getInstance().getSettings();
        return switch (name) {
            case "spoofAsVanilla" -> s.isSpoofAsVanilla();
            case "isolatePackCache" -> s.isIsolatePackCache();
            case "blockLocalPackUrls" -> s.isBlockLocalPackUrls();
            case "stripModShaders" -> s.isStripModShaders();
            case "translationProtection" -> s.isTranslationProtectionEnabled();
            case "fakeDefaultKeybinds" -> s.isFakeDefaultKeybinds();
            case "disableTelemetry" -> s.isDisableTelemetry();
            case "showAlerts" -> s.isShowAlerts();
            case "showToasts" -> s.isShowToasts();
            case "logDetections" -> s.isLogDetections();
            case "debugAlerts" -> s.isDebugAlerts();
            case "debugCommand" -> s.isDebugCommand();
            case "packStripMode" -> s.getPackStripMode().name();
            case "signingMode" -> s.getSigningMode().name();
            case "whitelistMode" -> s.getWhitelistMode().name();
            default -> null;
        };
    }

    /** Changes a setting and saves opsec.json, as OpSec's own screen does. */
    private static void set(String name, Object value) {
        OpsecConfig config = OpsecConfig.getInstance();
        SpoofSettings s = config.getSettings();
        switch (name) {
            case "spoofAsVanilla" -> s.setSpoofAsVanilla((Boolean) value);
            case "isolatePackCache" -> s.setIsolatePackCache((Boolean) value);
            case "blockLocalPackUrls" -> s.setBlockLocalPackUrls((Boolean) value);
            case "stripModShaders" -> s.setStripModShaders((Boolean) value);
            case "translationProtection" -> s.setTranslationProtection((Boolean) value);
            case "fakeDefaultKeybinds" -> s.setFakeDefaultKeybinds((Boolean) value);
            case "disableTelemetry" -> s.setDisableTelemetry((Boolean) value);
            case "showAlerts" -> s.setShowAlerts((Boolean) value);
            case "showToasts" -> s.setShowToasts((Boolean) value);
            case "logDetections" -> s.setLogDetections((Boolean) value);
            case "debugAlerts" -> s.setDebugAlerts((Boolean) value);
            case "debugCommand" -> s.setDebugCommand((Boolean) value);
            case "packStripMode" -> s.setPackStripMode(SpoofSettings.StripMode.valueOf((String) value));
            case "signingMode" -> s.setSigningMode(SpoofSettings.SigningMode.valueOf((String) value));
            case "whitelistMode" -> {
                SpoofSettings.WhitelistMode mode = SpoofSettings.WhitelistMode.valueOf((String) value);
                // "Block all" belongs to Spoof as Vanilla: neither goes without the other.
                if (s.isSpoofAsVanilla() || mode == SpoofSettings.WhitelistMode.OFF) return;
                s.setWhitelistMode(mode);
            }
            default -> throw new IllegalArgumentException("Unknown OpSec setting: " + name);
        }
        config.save();
    }

    /** The installed mod that does this job in OpSec's place, or null. */
    private static String managedBy(String name) {
        return switch (name) {
            case "signingMode" -> OpsecConfig.chatSigningManagerName();
            case "disableTelemetry" -> OpsecConfig.telemetryManagerName();
            case "spoofAsVanilla", "whitelistMode", "isolatePackCache", "blockLocalPackUrls", "translationProtection",
                 "fakeDefaultKeybinds", "packStripMode" ->
                OpsecConfig.EXPLOIT_PREVENTER_LOADED ? "ExploitPreventer" : null;
            default -> null;
        };
    }
}
