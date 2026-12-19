# Clockwork Nightmare (Fabric, Minecraft 26.4.1, Java 25)

An original time-spirit power-up inspired by the "clock goddess with time bullets" archetype.

## Build
1. Easiest: go to https://fabricmc.net/develop/template, generate a blank project for 26.4.1
   (this gives you the Gradle wrapper), then copy this project's `src/` folder over its `src/`
   and replace its `fabric.mod.json` values if needed. Or use this folder directly after running
   `gradle wrapper --gradle-version 9.8.0` with Gradle installed.
2. Needs JDK 25. Run `./gradlew build`. Jar lands in `build/libs/`.
3. Dev test: `./gradlew runClient`.

## Play
- Find it in the Tools & Utilities creative tab, or craft it: gold in the corners, redstone top/bottom middle, obsidian left/right, glowstone block in the center, or `/give @s clockwork_nightmare:midnight_hourglass`.
- Right-click: become the Hour Spirit (spectral clock appears behind you, passive speed, shadow aura).
- Sneak + right-click: cycle power. Right-click: cast.
  - I Quickening: big speed/haste/jump boost
  - II Slowing Shot: hitscan bullet that drags a target's time (heavy slow + weakness)
  - IV Rewind: snap back to where you were ~5s ago and recover lost health
  - VII Stasis: freeze everything within 8 blocks briefly
  - XII Dismiss: return to normal

## Upload to Modrinth
Project type Mod, loader Fabric, game version 26.4.1, dependency Fabric API.
