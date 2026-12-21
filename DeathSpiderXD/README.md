# DEATHSPIDERXD CLIENT (0.1.0)
Minecraft 1.21.11, Fabric, Java 21. Source compatibility is configured for Java 21.

## Build the JAR
- GitHub: upload this folder's contents (including .github) to a new repository,
  open Actions > build > Run workflow, then download the DeathSpiderXD-jar artifact.
- PC: install JDK 21 and Gradle 9.8 or newer, then run `gradle build`.
  The installable remapped JAR is `build/libs/DeathSpiderXD-Client.jar`.
  Put it in `mods/` together with Fabric API.

## Use
Right Shift opens the GUI. Left-click toggles, right-click changes level (1-3).
X-Ray blocks: `config/deathspiderxd-xray.txt` (restart after editing).
X-Ray and cheat modules only work in single-player worlds not opened to LAN.
Right-click X-Ray to choose ores and outline strength. Cyan outlines cover a 16-block radius.
Optional Sodium hooks target the `BlockRenderer.renderModel` and
`AbstractBlockRenderContext.isFaceCulled` paths in Sodium 0.8.15 for Minecraft
1.21.11. The hooks are optional and do not disable Sodium. Compatibility is
source-targeted; a launch test with Sodium is still required. Fluids still render.
If blocks do not hide with Sodium on, check `logs/latest.log`.

## Not included
Crystal Aura, Anchor Aura, Speed, Freecam, Chest/Storage/Block ESP, Tracers,
Custom Nametags, Waypoints, Block Highlighter, HUD Editor, X-Ray transparency, separate Combat Information panel.

## Requirements
Minecraft 1.21.11, Java 21, Fabric Loader 0.19.3+, Fabric API 0.141.4+1.21.11. Sodium 0.8.15 is optional.
