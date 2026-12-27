package dev.aqua;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;

public class AquaClient implements ClientModInitializer {
    private boolean prompted;

    @Override
    public void onInitializeClient() {
        Config.load();
        // First launch: show the wizard once over the title screen.
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!prompted && !Config.data.setupCompleted && mc.gui.screen() instanceof TitleScreen) {
                prompted = true;
                mc.gui.setScreen(new SetupScreen());
            }
        });
        // With Meteor installed, its Right Shift bind is redirected by GuiMixin instead.
        if (FabricLoader.getInstance().isModLoaded("meteor-client")) return;
        KeyMapping open = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aquaclient.open",
            InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT,
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("aquaclient", "main"))));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (open.consumeClick()) if (mc.gui.screen() == null) mc.gui.setScreen(screen());
        });
    }

    public static Screen screen() {
        return Config.data.setupCompleted ? new HubScreen() : new SetupScreen();
    }
}
