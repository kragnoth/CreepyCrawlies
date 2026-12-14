# Creepy Crawlies (NeoForge 1.21.1)

A client-only Halloween gag. Only the player with the mod sees anything; servers don't need it.

- **Inventory screens:** spiders and roaches crawl over any container screen. They wander, visit
  slots with items in them, scatter away from your cursor, and can be squished with a left click
  (the click is swallowed, so you won't grab the item under it).
- **Hand-off:** when you open an inventory, bugs near you climb up into it from the bottom of the
  screen. When you close it, every bug on the screen falls off you onto the ground.
- **In the world:** bugs walk on real block collision surfaces. They climb walls, cross ceilings,
  wrap over edges, and spiders lower themselves from ceilings on a silk thread.
- **Flies** buzz around your head during an episode.

## What they look like

Bugs use real mob models and textures:
- vanilla **spider** and **cave spider**, with their glowing eye layer
- vanilla **silverfish**

Resource packs that retexture those mobs retexture the bugs too.

With **Alex's Caves** installed (optional; it switches on automatically and can be turned off
in the config):
- **Gammaroaches** join the spiders and crawl everywhere, eyes glowing.
- **Gloomoths** circle your head instead of the plain flies.

No Alex's Caves textures are bundled; they are read from the installed mod.
- **Episodes:** by default the bugs come and go in random bouts. On Oct 31 they're always on, and
  there are twice as many.

Config: `config/creepycrawlies-client.toml`, or Mods → Creepy Crawlies → Config in-game.
Keybind: "Toggle creepy crawlies" (unbound by default, under Controls).

## Credits and licence

Mod code: MIT, by Kragnoth (coded with AI help). `AlexsCavesModels.java` ports the Gammaroach and
Gloomoth model geometry from [Alex's Caves](https://github.com/AlexModGuy/AlexsCaves) by
AlexModGuy and is under the LGPL, the same as Alex's Caves.

Build: `./gradlew build` → `build/libs/creepycrawlies-1.1.0.jar`. Test: `./gradlew runClient`.
