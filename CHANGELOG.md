# Changelog

Every release is exactly one step of `+0.0.1` after the one before it, and 9 rolls over: `1.2.8`, `1.2.9`, `1.3.0`. The build checks that (`checkVersion` in `build.gradle`): the newest entry here, `mod_version` in `gradle.properties` and `version` in `fabric.mod.json` have to be the same number.

## About 1.1.6 and 1.2.0

`1.2.0` came directly after `1.1.6`. There was no `1.1.7`, `1.1.8` or `1.1.9`, and nothing is missing between the two. The numbers below are the published ones and stay as they are, because `main` is not rewritten; the last column says which number each release would have had without the jump. No git tags or GitHub releases existed for any of them, so none had to be renamed.

| Release | Commit | Published as | In a straight line |
|---|---|---|---|
| 10 | `cd8181f` | 1.1.6 | 1.1.6 |
| 11 | `234785f` | 1.2.0 | 1.1.7 |
| 12 | `1e3a976` | 1.2.1 | 1.1.8 |
| 13 | `f2d9c31` | 1.2.2 | 1.1.9 |

From 1.2.2 on the published numbers go on in steps of `+0.0.1`.

## 1.2.8
- The Yart button in the header opens Yart's own menu from any tab: all of its visuals and nothing else. Pointing at one says what it does. Search, groups and "All Off" stay within Yart there. "Meteor" or the Visuals tab leads back.
- Fixed: Yart visuals that did nothing or went off again. They only worked while the switch was on Yart, so going back to Meteor, using a key or switching them on in another menu put them off. The switch is now only a view; Yart and Meteor visuals can be on side by side. Only two that do the same (Trails and Light Trail) still replace each other, and a toast says so.

## 1.2.7
- Addon browser: a click on an addon opens its preview sheet with icon, stars, downloads, screenshots from its page, every feature by category (each with its own "only this one" button), and notes about conflicts or a missing 26.3 jar. The pictures are only loaded while you look at them.
- Mod Hub: 47 entries that did the same as another are now part of it, as a style or a switch. 288 entries instead of 335, nothing lost: what you had on, its options, its key and its place move over by themselves. Searching the old names still finds them.
- Profiles also remember which addons and single features are in use. "Share" copies a profile as a code, "Import Share Code" loads one; addons you don't have are offered for download.
- Addon updates: a cyan dot on the Mod Hub button says that there is a newer 26.3 release. "Update" is in the preview sheet, "Update All" above the list. It asks at most every six hours, and only while one of our menus opens.
- Settings > Theme: a live preview of a HUD pill, a button and a chat line, a slider for the edge light, and Glass Quality.
- Ctrl+K in the Aqua Menu, the ClickGUI or the Mod Hub searches modules, mods, addons and their features, settings pages and HUD elements at once. The key can be changed in Settings > Keybinds.
- Settings > Share & Backup > Backup History: the last five states of all your settings, kept by themselves, each with Restore. A file that already exists is only replaced after you say so.

## 1.2.6
- Aqua Menu: Right Ctrl opens three glass buttons in the middle of the screen, for the Mod Hub, the Module Selector and the Settings. The key is on top of the list in Settings > Keybinds; if something else has Right Ctrl already, that keeps it until you pick a key.
- Its title, tagline, status and hint can say whatever you like, with size, alignment, glow and color, or be hidden. `{name}`, `{fps}`, `{time}`, `{server}` and others are filled in.
- The pencil in its corner can be dragged anywhere. A click on it opens the editor: move, rename and reorder the buttons, change the texts of the ClickGUI, Mod Hub, gallery, settings and HUD panels, and put the pages of the settings into your own order. Reset to Default is one click and can be undone.
- Edit HUD: Minecraft's own scoreboard, hotbar, hearts, boss bars, titles and more can be dragged, resized and hidden like our widgets.

## 1.2.5
- Mod Hub: 100 new built-in mods, 335 in all, 20 for each category. Each costs nothing while it is off.
- HUD: pick-up feed, clocks, sparklines for frames and ping, saturation bar, battery and more; the server's action bar can be moved and styled.
- PvP: combo streak, last reach, attack ring, damage arc, cooldowns, a see-through shield, and a flash color for what you hit.
- Survival: build limit, chunk grid, slime chunks, light numbers, beacon and spawner ranges, badges for villagers, horses, hives and furnaces.
- Inventory & UI: a glass F3, shulker box and map previews, a search field on chests, and more to read in tooltips.
- Camera: bobber opacity, fog, field of view, view bobbing, rain density, darkness, portals, stars and more, each with a slider.
- Good to know: servers do not send everything. The world seed, bees in a hive, exact breeding and furnace times are only known in singleplayer; elsewhere the mods estimate them or leave them out.

## 1.2.4
- Glass chat: Minecraft's chat on one frosted pane in our font, a soft light under the message below the mouse and a button that copies it. Its own switch in Settings > Glass UI.
- Screenshot gallery: your F2 pictures with previews, full view, copy to clipboard, delete and open folder. From the Mod Hub, the pause menu, the header of the menu, Settings > Glass UI or a key of your choice.
- Panorama maker: takes a 360° panorama in any world or on any server and puts it behind the title screen. Only the camera turns, the server is told nothing, and moving, getting hurt or Esc stops it.
- Mod Hub: 41 new built-in mods, 235 in all. Each costs nothing while it is off.

## 1.2.3
- Addon downloads: Entity List and others with one jar per Minecraft version failed, because the catalog's "latest" file was the one for 26.4.1. The jar for 26.3 is picked now, addons that have one are no longer hidden, and errors say what is wrong.
- Mod Hub: 119 new built-in mods, 194 in all. Each costs nothing while it is off.
- Launchers: the mods folder is taken from the loader, folders that a launcher keeps locked and blocked connections are explained in the menu, saving works on disks without atomic moves, and the mod has an icon.
- Fixed: the hit marker of the crosshair designer was drawn off the crosshair at some GUI scales, and the menu's search shows matches in the name first.

## 1.2.2
- Version numbers: this file, a strict rule in `CLAUDE.md` and a check in the build.
- Mod Hub and addon browser: searching for a feature lists every bundle and addon that has it, with a button that enables or installs just that feature.
- Faster: ESP outlines, storage scans, glass windows, and the blur of the Balanced and Lite qualities.

## 1.2.1
- Mod Hub, glass for all of Minecraft's own interface, panic lock, options for slow computers.

## 1.2.0
- New look and layouts, layout designer, HUD editor, warning before joining a server unprotected. Followed 1.1.6 directly, see above.

## 1.1.6
- All of Yart's visuals, badges, fallbacks for missing assets, Linux and macOS.

## 1.1.5
- The visual source switch is called Yart, more ESP, waypoints.

## 1.1.4
- Second set of visuals, Music HUD, Discord Rich Presence.

## 1.1.3
- Visuals tab.

## 1.1.2
- OpSec as AquaSec.

## 1.1.1
- Conflicting modules switch each other off.

## 1.1.0
- Profiles and Swarm no longer get around the conflict locks.

## 1.0.9
- Shorter header, remaining gaps in the conflict locks closed.

## 1.0.8
- Jars are named after their version, conflict locks for keybinds.

## 1.0.7
- Notifications, animations, keybind manager.
