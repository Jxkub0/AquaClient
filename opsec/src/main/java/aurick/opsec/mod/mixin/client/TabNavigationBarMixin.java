package aurick.opsec.mod.mixin.client;

import net.minecraft.network.protocol.PacketUtils;
import org.spongepowered.asm.mixin.Mixin;

// 1.20.5+: TabNavigationBar.render no longer paints a solid-black header background
// behind the tab buttons (the dirt renderBackground shows through naturally), so
// nothing to suppress. Empty mixin into a stable always-present class so the entry
// stays in opsec.client.mixins.json across all versions.
@Mixin(PacketUtils.class)
public class TabNavigationBarMixin {
}
