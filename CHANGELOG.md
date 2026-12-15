# Changelog

## 2.0.0 - Minecraft 26.1.2 / NeoForge 26.1.2.130
- Ported from 1.21.1: Java 25, ModDevGradle 2.0.150, new render pipeline (world bugs through
  `SubmitCustomGeometryEvent`, screen bugs as picture-in-picture renderers, `GuiGraphicsExtractor`,
  `Identifier`, new model classes).
- Per-creature configuration (`bugs.<type>.*`): spawn weight, size, tint, speed, light/sky/dimension
  rules, wall climbing, ceiling drops, cursor fleeing, squish toughness, caps, volume.
- New global options: trigger modes (darkness, underground, low health), intensity, spawn rate,
  Halloween multiplier, screen scope, lifetimes, fly kind/size/speed/orbit.
- New creature: Endermite.
- New `/crawlies` client command.

## 1.1.0
- Last 1.21.1 release.
