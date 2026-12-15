# Creepy Crawlies (NeoForge 26.1.2)

A client-side mod: only the player who has it sees anything, servers don't need it. Spiders,
silverfish and other creepy crawlies scuttle over your screens and your world, and **every
creature is configurable**.

- **Inventory screens:** bugs crawl over container screens, visit slots that hold items, scatter
  from your cursor and can be squished with a left click (the click is swallowed).
- **Hand-off:** open an inventory and nearby bugs climb up into it; close it and every bug falls
  off you onto the ground.
- **In the world:** bugs walk on real block collision surfaces, climb walls, cross ceilings, and
  spiders lower themselves from ceilings on a silk thread. Flies buzz around your head.
- **Creatures:** spider, cave spider, silverfish, endermite, plus Alex's Caves Gammaroaches and
  Gloomoths when that mod is installed. They use the real mob models and textures, so resource
  packs retexture them.

## Configuration

`config/creepycrawlies-client.toml`, or Mods → Creepy Crawlies → Config in-game.

- **General:** when they appear (always, random episodes, only in darkness, only underground,
  only when hurt), episode timing, overall intensity and spawn rate, Halloween multiplier.
- **World / Screens / Flies:** caps, spawn radius, lifetimes, scurry distance, which screens
  (containers, your inventory, all), squish marks, fly kind/size/speed/orbit.
- **Bug types (one section per creature):** enabled, spawn weight, size scale, tint colour,
  glowing eyes, squish colour, sound volume; in the world: size range, speed, wall climbing,
  ceiling-drop weight, light range, sky access, dimension whitelist/blacklist, cap; on screens:
  size range, speed, flees cursor and how far, visits items, squishable and how many hits, cap.

Keybind: "Toggle creepy crawlies" (unbound by default). Client command: `/crawlies spawn <type>
[count]`, `/crawlies clear`, `/crawlies toggle` for trying out your settings.

## Building

`./gradlew build` (Java 25) → `build/libs/creepycrawlies-<version>.jar`. Test: `./gradlew runClient`.
Config text (lang file and toml comments) is generated: edit `tools/gen_config_text.py`, run it.

## Credits and licence

Mod code: MIT, by Kragnoth (coded with AI help). `AlexsCavesModels.java` ports the Gammaroach and
Gloomoth model geometry from [Alex's Caves](https://github.com/AlexModGuy/AlexsCaves) by
AlexModGuy and is under the LGPL, the same as Alex's Caves.
