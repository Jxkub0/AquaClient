# OpSec for Minecraft 26.3 (Aqua Client port)

OpSec is written by **Aurick**: https://github.com/aurickk/OpSec
Licensed under the **GNU General Public License v3.0 only** (see `LICENSE`).

This folder is an **unofficial, modified port** of OpSec 1.1.7.1 (tag `V1.1.7.1`, which supports Minecraft up to 26.2).
It is not made, checked or supported by Aurick; please do not report its problems there. The licence covers this folder
and the `opsec` jar built from it. The jar carries this source in `META-INF/opsec-source`.

## Changes, December 2026, by Jxkub0 for Aqua Client
- Kept only the code for the newest Minecraft version, without the Stonecutter conditions for the older ones.
- Ported to 26.3: the renamed account services (`com.mojang.authlib.services`), the new resource pack suppliers and
  built-in pack classes, optional chat signatures, Fabric API's new key registration,
  SDL in place of GLFW and tinyfd for the mouse and the account import/export dialogs, and opening links.
- `YggdrasilUserApiServiceMixin` is now `UserApiServiceMixin`.
- Removed the Mod Menu entry, MixinSquared and the canceller of an old Meteor mixin, which did nothing on 26.1 and later.
- Removed the title screen splash text, which replaced all of the game's own.
- The update check and the jar integrity check are not started: both compare this jar with releases of the original.
- Added `AquaBridge`, through which another mod can read and change the settings, open the settings screen and mute
  OpSec's toasts and chat alerts, and `FileDialogs`.
