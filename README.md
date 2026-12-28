# Build: produces both `build/libs/AquaClient vX.jar` (plain) and `build/libs/AquaClient vX (production).jar` (ProGuard-obfuscated).
# Aqua Client UI (MC 26.3, Fabric)
Live Meteor integration. Requires Meteor Client 26.3. Settings: config/aqua_client_config.json. Addon browser in the Settings tab downloads into mods/; restart to load.

Build: JDK 25, `./gradlew build` (or push to GitHub: Actions builds it). Jar: build/libs/.
Install: Fabric Loader + Fabric API + Meteor Client 26.3 + this jar. Right Shift opens.

Visuals: left click a card to switch it, right click for its settings. The dropdown filters by group: HUD Widgets, Models, World & Combat, First Person, Atmosphere, Discord. Cards marked "Meteor" are Meteor's own modules, listed here as well. Our own visuals are stored under `visuals` in the config file.
Visual Source: the Meteor / Yart switch in the Visuals tab (`visualSource` in the config file, METEOR by default; the `55N` of older files still counts as `Yart`) picks one of two sets. What is on is swapped for its counterpart; what has none waits in `visualsPaused` until you switch back. HUD widgets, Discord and the Meteor modules without a Yart version stay in both.
Badges: `M` or `Y` on a card says whether the module belongs to Meteor or Yart. HUD widgets, Discord and other addons' modules have none.
Missing assets: if a model, shader or texture of a Yart visual does not load, the usual look is shown instead and a toast names it. Reloading the resources (F3 + T) tries again.
Characters: put .glb models into aqua-client/characters in the game folder for Yart's 3D Character.
Waypoints (Yart): press N to set one where you stand. Stored in config/aqua_client_waypoints.json, which profiles leave out.
Music & Lyrics: a HUD widget; with the chat open its buttons can be clicked. Windows: reads Spotify's window title and sends it media commands, so there is no cover or seeking there. Linux: any player, through `playerctl`, which has to be installed. macOS: Spotify and Apple Music through `osascript`; macOS asks once whether the game may control them (Privacy & Security > Automation). Apple Music has no cover here. Lyrics come from lrclib.net, which is told the song's title and artist (option `lyrics`).
Discord Presence: tells the Discord app on this computer what you play, over its local pipe, and nothing else. Discord titles the status with the name of the application whose ID is set in `application-id`.
HUD: Settings tab > Edit HUD. Drag widgets, right-click one to show or hide it. Stored under `hud` in the config file.
Profiles: Settings tab > Config Profiles. Saved to config/aqua_client_profiles/<name>.json: module toggles, keybinds, visuals and their settings, favorites, tab overrides, UI and HUD settings (not other modules' own settings).
Keybinds: Settings tab > Keybinds. Rebind, then press a key (Esc cancels, Backspace or Delete clears).
Notifications: toasts in the bottom-right corner; switch them off in the Settings tab (`notifications` in the config file).
AquaSec: Settings tab > AquaSec, or the AquaSec card in the Player tab (left click: Spoof as Vanilla, right click: all settings). These are the settings of the bundled OpSec mod, stored in config/opsec.json.
Joining a server: while Spoof as Vanilla is off, a dialog asks first (Turn On & Join, Join Anyway, Cancel). This includes Meteor's Auto Reconnect, which waits there for an answer. It is skipped while the panic key hides the client and when one server hands you on to another.
Panic key: Settings tab > AquaSec, not set by default. Hides the menu, toasts, HUD widgets and our visual effects until pressed again or the game restarts (`panicKey` and `hideHudOnPanic` in the config file). Other mods' screens and HUDs stay as they are.

OpSec: by Aurick, https://github.com/aurickk/OpSec, GPL-3.0-only. `opsec/` holds our unofficial 26.3 port with its own licence; it is built as a separate mod and nested in the Aqua jar together with its source. See opsec/NOTICE.md.
Yart visuals: the package `dev.aqua.n55`, its shaders and its totem skins come from 55N Client and are used with its author's permission.
Font: Inter (SIL OFL, see assets/aquaclient/font/ofl.txt).
