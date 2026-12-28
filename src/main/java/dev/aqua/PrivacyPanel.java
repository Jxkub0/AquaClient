/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

/** The Panic & Stream page of the settings. */
final class PrivacyPanel {
    private static final float W = 326, C = 339;

    private PrivacyPanel() {}

    static void draw(HubScreen s) {
        Config.Data d = Config.data;
        boolean waiting = s.isBinding(Panic.KEY);
        s.box(142, 306, W, 46, 12, Theme.pill(), waiting ? Theme.specular() : Theme.edge());
        s.line("Panic / Hide Key", 156, 321, 15, Theme.text(), 150);
        s.line("Again restores", 156, 339, 12, Theme.dim(), 156);
        s.button(318, 314, 138, 30, waiting ? "Press a key..." : Panic.KEY.toString(), waiting, () -> s.bind(Panic.KEY, Panic::rebound));
        s.option("panic/vanilla", 142 + C, 306, W, "Fake Vanilla Panic", "Meteor's HUD and OpSec's chat vanish too", d.fakeVanillaPanic,
            () -> d.fakeVanillaPanic = !d.fakeVanillaPanic);
        s.option("panic/hud", 142 + 2 * C, 306, W, "Hide HUD on Panic", d.fakeVanillaPanic ? "Always, with Fake Vanilla" : "Also hides the HUD widgets", d.hideHudOnPanic || d.fakeVanillaPanic,
            () -> d.hideHudOnPanic = !d.hideHudOnPanic);

        s.box(142, 364, 1004, 178, 14, Theme.alpha(Theme.pill(), 0.6f), Theme.edge());
        s.line("Auto-Panic", 158, 382, 16, Theme.text(), 200);
        s.line(Panic.KEY.isSet() ? "Engages Fake Vanilla by itself; your panic key brings everything back" : "Needs a panic key, or there would be no way back", 270, 382, 13,
            Panic.KEY.isSet() ? Theme.dim() : Theme.AMBER, 700);
        s.option("panic/join", 156, 398, 312, "On Joining Listed Servers", "Those named below", d.panicOnJoin, () -> d.panicOnJoin = !d.panicOnJoin);
        s.option("panic/kick", 488, 398, 312, "On Kick or Disconnect", "Whatever server it was", d.panicOnKick, () -> d.panicOnKick = !d.panicOnKick);
        s.option("panic/staff", 820, 398, 312, "On Staff Alert", "Someone below shows up in the player list", d.panicOnStaff, () -> d.panicOnStaff = !d.panicOnStaff);
        s.line("Servers", 158, 466, 14, Theme.text(), 80);
        if (d.safeStream) {
            s.box(236, 450, 896, 32, 8, Theme.pill(), Theme.edge());
            s.line("Hidden by Safe Stream", 248, 466, 14, Theme.faint(), 600);
        } else s.field(s.panicServers, "play.example.net, example.org   (or * for all)", 236, 450, 896, 32, 14);
        s.line("Staff", 158, 510, 14, Theme.text(), 80);
        s.field(s.staffNames, "Names or ranks, such as Notch, [Admin], [Mod]", 236, 494, 896, 32, 14);

        s.option("stream", 142, 554, 665, "Safe Stream / Screenshot Mode", "Hides server IPs, coordinates, chat, and player names and skins. Every module stays on.", d.safeStream,
            SafeStream::toggle);
        s.button(820, 560, 326, 34, "Forget " + d.trustedServers.size() + " Trusted " + (d.trustedServers.size() == 1 ? "Server" : "Servers"), false, () -> {
            d.trustedServers.clear();
            Config.save();
        });
        s.fitted("Trusted servers are those where you ticked \"Don't ask again\" on the AquaSec warning.",
            644, 622, 12, Theme.faint(), 980);
    }
}
