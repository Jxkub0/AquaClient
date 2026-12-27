# Build: produces both `build/libs/AquaClient vX.jar` (plain) and `build/libs/AquaClient vX (production).jar` (ProGuard-obfuscated).
# Aqua Client UI (MC 26.3, Fabric)
Live Meteor integration. Requires Meteor Client 26.3. Settings: config/aqua_client_config.json. Addon browser in the Settings tab downloads into mods/; restart to load.

Build: JDK 25, `./gradlew build` (or push to GitHub: Actions builds it). Jar: build/libs/.
Install: Fabric Loader + Fabric API + Meteor Client 26.3 + this jar. Right Shift opens.

HUD: Settings tab > Edit HUD. Drag widgets, right-click one to show or hide it. Stored under `hud` in the config file.
Profiles: Settings tab > Config Profiles. Saved to config/aqua_client_profiles/<name>.json: module toggles, keybinds, favorites, tab overrides, UI and HUD settings (not each module's own settings).
Keybinds: Settings tab > Keybinds. Rebind, then press a key (Esc cancels, Backspace or Delete clears).
Notifications: toasts in the bottom-right corner; switch them off in the Settings tab (`notifications` in the config file).
AquaSec: Settings tab > AquaSec, or the AquaSec card in the Player tab (left click: Spoof as Vanilla, right click: all settings). These are the settings of the bundled OpSec mod, stored in config/opsec.json.
Panic key: Settings tab > AquaSec, not set by default. Hides the menu, toasts and HUD widgets until pressed again or the game restarts (`panicKey` and `hideHudOnPanic` in the config file). Other mods' screens and HUDs stay as they are.

OpSec: by Aurick, https://github.com/aurickk/OpSec, GPL-3.0-only. `opsec/` holds our unofficial 26.3 port with its own licence; it is built as a separate mod and nested in the Aqua jar together with its source. See opsec/NOTICE.md.
Font: Inter (SIL OFL, see assets/aquaclient/font/ofl.txt).
