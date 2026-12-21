# DeathSpiderXD Client 2.0.0

Client-side Fabric mod targeting Minecraft Java 1.21.11 and Java 21. Sodium is optional.

## Build

Run `gradle build` with JDK 21 or newer. The remapped mod JAR is written to `build/libs/`.
Install the JAR with Fabric Loader and Fabric API. Sodium-specific mixins are optional
and are skipped when Sodium is not installed.

## ClickGUI

- Press **H** to open or close the ClickGUI by default.
- Open **Settings** to choose another keyboard key, save/load a named profile, or reset all settings.
- Left-click a module to toggle it; right-click to open its settings.
- Search modules from the ClickGUI search field.
- X-Ray block settings include a searchable registry-wide block list, multi-select,
  select/clear all, outline color, and a 1–32 chunk radius.

Most settings save automatically under `.minecraft/config/deathspiderxd.txt`.
Selected X-Ray blocks are stored in `deathspiderxd-xray.txt`; profiles are stored in
`config/deathspiderxd-profiles/`.

## Safety and scope

Modules marked single-player only remain disabled outside an unpublished local world.
Combat target selection excludes player entities, and the mod does not obtain hidden
server data or bypass server-side checks. Multiplayer rendering and server
compatibility have not been verified in a live-server test.

Block discovery scans incrementally with a fixed per-tick budget and a bounded outline
cache. A large configured radius can therefore take longer to finish scanning.
