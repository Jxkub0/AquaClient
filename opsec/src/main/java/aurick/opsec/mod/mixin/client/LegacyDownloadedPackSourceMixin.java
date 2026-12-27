package aurick.opsec.mod.mixin.client;

import net.minecraft.network.protocol.PacketUtils;
import org.spongepowered.asm.mixin.Mixin;

// 1.20.3+: per-account cache isolation is handled by DownloadQueueMixin on the
// multi-pack code path, and lang-strip is handled by DownloadedPackSourceMixin's
// loadRequestedPacks wrap. Empty stub on a stable always-present class so the
// mixins.json entry resolves cleanly on every build target.
@Mixin(PacketUtils.class)
public abstract class LegacyDownloadedPackSourceMixin {
}
