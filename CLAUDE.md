# Aqua Client Rules
- **Project:** Custom Fabric client for Minecraft 26.3 built on top of Meteor Client (JDK 25, GitHub Actions `.jar` build).
- **Repo:** `git@github.com:Jxkub0/AquaClient.git` (branch `main`).
- **Design System (Strict):** Clear frosted "Liquid Glass" UI with 1px specular white inner borders, Inter font, subtle cyan/violet ambient glow orbs behind glass, and NO solid colored button fills (all buttons, pills, sliders, and dropdowns remain clear frosted glass). The only exception is `PreJoinScreen`, which must look like one of Minecraft's own menus.
- **Top Branding:** Centered header reading `Aqua Client` with `[username] • 26.3` directly underneath (version number only, without the word "Minecraft").
- **Config:** `config/aqua_client_config.json` (stores `setupCompleted`, glass style, theme mode, accent glow, button size, corner rounding, blur depth, font size, animation speed, favorites, custom tab overrides, HUD layout, `visuals` (our visual modules: on/off, key, options), `visualSource` (METEOR or Yart; the older 55N still loads as Yart) and `visualsPaused`, `panicKey`, `hideHudOnPanic`, layout (`layout`, `custom`, `tabColumns`, `uiScale`, `spacing`, `autoCompact`), theme presets, `trustedServers`, `notes`, `serverProfiles`, `crosshairs`, `panicGuard`, the `glass*` options, and the panic and stream options).
- **Layouts:** The menu is drawn into the zones of `Layouts`; anything new in `HubScreen` has to work in all three presets and in the designer.
- **Vanilla UI:** `VanillaGlass` (with `WindowSkin` for container pictures) draws Minecraft's own interface as glass. Each part has its toggle in Settings > Glass UI; `VanillaGlass.begin()` works out once per frame what is on. Off, hidden by panic, or on `PreJoinScreen` the game must look untouched.
- **Mod Hub:** `ModHubScreen.CATALOG` lists modules by name. New Hub mods extend `HudVisual`, `Pill` or `Tweak`; while off they may hold no listener and cost no more than a null check in a mixin.
- **Personal data:** notes, server profiles, crosshair presets and the panic lock never go into a config code.
- **Exports:** Everything that is exported goes through `Share` as a named `.txt`. A config code may only hold what `SHARED` and `shareable` allow: never servers, names, texts, positions or keys.
- **Hot paths:** Nothing in `draw`/`render`/`tick` may build strings, lists or lambdas anew each frame without need; HUD texts are cached per tick.
- **AquaSec:** The settings UI of the bundled OpSec mod (`opsec/`, GPL-3.0-only, by Aurick; its settings live in `config/opsec.json`). Keep it a separate, unobfuscated nested mod with its licence and source, and talk to it only through Fabric Loader's object share (`AquaSec.java`, `AquaBridge.java`).
- **Yart visuals:** (called 55N until 1.1.5; always say Yart in the UI) `dev.aqua.n55` is ported from 55N Client with its author's permission. Never bring over its licence check, config server, PowerShell media script, or any Discord feature other than Rich Presence. Whatever loads a model, shader or texture there falls back through `Fallback` when it is missing or broken; its shaders are registered as optional. What fails while drawing stays off behind a `Fallback.Gate` until the next resource reload.
- **Autonomous Workflow:**
  1. Inspect the repository directly and edit files in place.
  2. Bump the patch version (`v1.0.x` -> `v1.0.x+1`, rolling `v1.0.9` -> `v1.1.0`) in `gradle.properties` and `fabric.mod.json`.
  3. Verify compilation/imports, Mixin targets, and ProGuard rules for JDK 25 and fix any errors before committing.
  4. Do NOT create or return `.zip` files.
  5. Run `git add -A && git commit -m "Aqua Client v1.0.x: <summary>" && git push origin main` so GitHub Actions builds the `.jar` automatically.
  6. Reply with only a short summary of changes, the commit hash, and confirmation of the push.
