#!/usr/bin/env python3
"""Single source of truth for config text.

Writes  src/main/resources/assets/creepycrawlies/lang/en_us.json
and      src/main/java/com/kragnoth/creepycrawlies/ConfigText.java  (comments for the .toml file)
and checks that every option path used in CrawlerConfig.java / BugSettings.java has an entry here.

Run from the repo root:  python3 tools/gen_config_text.py
"""
import json, re, sys, pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
MOD = "creepycrawlies"

KINDS = {
    "spider": "Spider",
    "cave_spider": "Cave Spider",
    "silverfish": "Silverfish",
    "endermite": "Endermite",
    "gammaroach": "Gammaroach (Alex's Caves)",
}

# path -> (label, tooltip)
G = {}
def sec(path, label, tip): G[path] = (label, tip)
def opt(path, label, tip): G[path] = (label, tip)

sec("general", "General", "When the creepy crawlies appear, and how often.")
opt("general.enabled", "Enabled", "Master switch for the whole mod.")
opt("general.mode", "Trigger", "ALWAYS: always around. EPISODES: come and go in random bouts. DARKNESS: only while you stand in a dark spot. UNDERGROUND: only while you are under cover and deep. LOW_HEALTH: only while you are hurt.")
opt("general.firstEpisodeDelay", "First episode delay (s)", "Seconds after joining a world before the first episode (EPISODES mode).")
opt("general.episodeGapMin", "Shortest gap (s)", "Shortest quiet gap between episodes, in seconds.")
opt("general.episodeGapMax", "Longest gap (s)", "Longest quiet gap between episodes, in seconds.")
opt("general.episodeLengthMin", "Shortest episode (s)", "Shortest episode, in seconds.")
opt("general.episodeLengthMax", "Longest episode (s)", "Longest episode, in seconds.")
opt("general.halloweenBoost", "Halloween boost", "On October 31st: always active, with the multiplier below.")
opt("general.halloweenMultiplier", "Halloween multiplier", "How many times more bugs there are on October 31st.")
opt("general.intensity", "Intensity", "Multiplies every bug count (world, screen and flies). 1.0 = the numbers you set.")
opt("general.spawnRate", "Spawn rate", "Multiplies how quickly new bugs show up while they are active.")
opt("general.darknessLight", "Darkness light level", "DARKNESS mode: bugs appear at or below this light level (0-15).")
opt("general.undergroundMaxY", "Underground max Y", "UNDERGROUND mode: you must be at or below this height and without sky access.")
opt("general.lowHealthPercent", "Low health (%)", "LOW_HEALTH mode: bugs appear at or below this percentage of your max health.")

sec("world", "In the world", "Bugs crawling over blocks, walls and ceilings.")
opt("world.worldBugs", "World bugs", "Bugs crawling around in the world.")
opt("world.maxWorldBugs", "Max world bugs", "Total number of bugs in the world at once (before intensity).")
opt("world.spawnRadius", "Spawn radius", "How far from you (blocks) bugs appear.")
opt("world.spawnBehind", "Spawn behind you", "Mostly spawn behind or beside you, so they are just there when you turn around.")
opt("world.climbWalls", "Climb walls", "Bugs climb walls and crawl on ceilings. Each bug type can also turn this off for itself.")
opt("world.ceilingDroppers", "Ceiling droppers", "Some bugs lower themselves from ceilings on a silk thread.")
opt("world.dropperChance", "Dropper chance (%)", "Chance that a new bug is a ceiling dropper (needs a bug type with a dropper weight).")
opt("world.lifetimeMin", "Shortest life (s)", "Shortest time a bug stays around once it is out of sight.")
opt("world.lifetimeMax", "Longest life (s)", "Longest time a bug stays around once it is out of sight.")
opt("world.scurryDistance", "Scurry distance", "Bugs run away from you when you get closer than this many blocks.")
opt("world.curiousPercent", "Curious bugs (%)", "Share of bugs that walk toward you instead of away.")

sec("screen", "On screens", "Bugs crawling over inventories.")
opt("screen.screenBugs", "Screen bugs", "Bugs crawl across inventory screens.")
opt("screen.screenScope", "Which screens", "CONTAINERS: any container screen. PLAYER_INVENTORY: only your own inventory. ALL: every screen (no slot visiting outside containers).")
opt("screen.maxScreenBugs", "Max screen bugs", "Number of bugs on a screen at once (before intensity).")
opt("screen.squishable", "Squishable", "Left-click a bug to squish it (the click is swallowed). Each bug type can turn this off for itself.")
opt("screen.dropOnClose", "Fall off on close", "When you close the screen the bugs fall off you into the world.")
opt("screen.splatSeconds", "Splat time (s)", "How long a squish mark stays on the screen.")

sec("flies", "Head flies", "The flies (or Gloomoths) that buzz around your head.")
opt("flies.headFlies", "Number of flies", "Flies buzzing around your head during an episode (before intensity).")
opt("flies.flyKind", "Fly kind", "AUTO: Gloomoths if Alex's Caves is on, otherwise flies. FLY or MOTH to force one.")
opt("flies.flySize", "Size", "Size multiplier for the flies.")
opt("flies.flySpeed", "Speed", "How fast they zip around.")
opt("flies.flyOrbit", "Orbit radius", "How far from your head they circle.")

sec("misc", "Sounds and mods", "Sounds and mod compatibility.")
opt("misc.sounds", "Sounds", "Skittering and squishing sounds.")
opt("misc.soundVolume", "Sound volume", "Master multiplier for every bug sound.")
opt("misc.alexsCaves", "Alex's Caves", "If Alex's Caves is installed: Gammaroaches join in and Gloomoths can replace the flies.")

sec("bugs", "Bug types", "One section per creature. Turn them off, change how often they show, how big and how fast they are, and where they appear.")
for k, name in KINDS.items():
    p = "bugs." + k
    sec(p, name, f"Everything about the {name}.")
    opt(p + ".enabled", "Enabled", "Allow this bug at all.")
    opt(p + ".weight", "Spawn weight", "How common it is compared with the other bugs (0 = never picked).")
    opt(p + ".sizeScale", "Size scale", "Multiplies this bug's size everywhere.")
    opt(p + ".tint", "Tint", "Colour multiplier as #RRGGBB. #FFFFFF leaves the texture alone.")
    opt(p + ".glowingEyes", "Glowing eyes", "Draw the glowing eye layer, if this creature has one.")
    opt(p + ".splatColor", "Squish colour", "Colour of the mark left when you squish it, as #RRGGBB.")
    opt(p + ".soundVolume", "Sound volume", "Volume multiplier for this bug's sounds.")
    sec(p + ".world", "In the world", "How this bug behaves in the world.")
    opt(p + ".world.enabled", "Appears in the world", "Allow this bug to crawl in the world.")
    opt(p + ".world.minSize", "Smallest size", "Smallest length in blocks (before the size scale).")
    opt(p + ".world.maxSize", "Largest size", "Largest length in blocks (before the size scale).")
    opt(p + ".world.speed", "Speed", "Walking speed multiplier.")
    opt(p + ".world.climbWalls", "Climbs walls", "May this bug climb walls and cross ceilings?")
    opt(p + ".world.ceilingDropWeight", "Dropper weight", "Weight for hanging from a ceiling thread when a dropper is spawned (0 = never).")
    opt(p + ".world.minLight", "Min light", "Only appears where the block light is at least this (0-15).")
    opt(p + ".world.maxLight", "Max light", "Only appears where the light is at most this (0-15). Set low for cave-dwellers.")
    opt(p + ".world.sky", "Sky access", "ANY, OPEN_SKY_ONLY (outdoors) or UNDER_COVER_ONLY (indoors / underground).")
    opt(p + ".world.dimensionWhitelist", "Only in dimensions", "Dimension ids this bug is limited to, e.g. minecraft:the_nether. Empty = everywhere.")
    opt(p + ".world.dimensionBlacklist", "Never in dimensions", "Dimension ids where this bug never appears.")
    opt(p + ".world.maxCount", "Max at once", "Cap for this bug type in the world.")
    sec(p + ".screen", "On screens", "How this bug behaves on inventory screens.")
    opt(p + ".screen.enabled", "Appears on screens", "Allow this bug on inventory screens.")
    opt(p + ".screen.minSize", "Smallest size", "Smallest size in GUI pixels (before the size scale).")
    opt(p + ".screen.maxSize", "Largest size", "Largest size in GUI pixels (before the size scale).")
    opt(p + ".screen.speed", "Speed", "Walking speed multiplier.")
    opt(p + ".screen.fleesCursor", "Flees the cursor", "Scatter away from your mouse pointer.")
    opt(p + ".screen.fleeRadius", "Flee radius", "How close (GUI pixels) the cursor has to get before it runs.")
    opt(p + ".screen.visitsItems", "Visits items", "Wander over to slots that hold items.")
    opt(p + ".screen.squishable", "Squishable", "May this bug be squished with a click?")
    opt(p + ".screen.squishHits", "Squish hits", "Clicks needed to squish it (tougher bugs need more).")
    opt(p + ".screen.maxCount", "Max at once", "Cap for this bug type on one screen.")

STATIC = {
    "key.categories.creepycrawlies": "Creepy Crawlies",
    "key.category.creepycrawlies.main": "Creepy Crawlies",
    "key.creepycrawlies.toggle": "Toggle creepy crawlies",
    "message.creepycrawlies.on": "Creepy crawlies: on",
    "message.creepycrawlies.off": "Creepy crawlies: off",
    "message.creepycrawlies.spawned": "Released %s bugs.",
    "message.creepycrawlies.cleared": "Cleared all bugs.",
    "message.creepycrawlies.unknown": "Unknown bug type: %s",
}

def main():
    lang = dict(STATIC)
    for path, (label, tip) in G.items():
        base = f"{MOD}.configuration.{path}"
        lang[base] = label
        lang[base + ".tooltip"] = tip
        if path.count(".") == 0 or path.endswith(".world") or path.endswith(".screen") or path.split(".")[0] == "bugs" and path.count(".") == 1:
            lang[base + ".title"] = label
    lang[f"{MOD}.configuration.title"] = "Creepy Crawlies"
    lang[f"{MOD}.configuration.section.{MOD}.client.toml"] = "Creepy Crawlies"
    lang[f"{MOD}.configuration.section.{MOD}.client.toml.title"] = "Creepy Crawlies"
    out = ROOT / "src/main/resources/assets/creepycrawlies/lang/en_us.json"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    # comments for the toml
    lines = ["package com.kragnoth.creepycrawlies;", "", "import java.util.Map;", "",
             "/** GENERATED by tools/gen_config_text.py: the .toml comment for every option. Do not edit. */",
             "final class ConfigText {", "    private static final Map<String, String> TEXT = Map.ofEntries("]
    items = []
    for path, (label, tip) in G.items():
        esc = tip.replace("\\", "\\\\").replace('"', '\\"')
        items.append(f'            Map.entry("{path}", "{esc}")')
    lines.append(",\n".join(items))
    lines += ["    );", "", "    static String of(String path) {", "        return TEXT.getOrDefault(path, path);", "    }", "", "    private ConfigText() {}", "}", ""]
    (ROOT / "src/main/java/com/kragnoth/creepycrawlies/ConfigText.java").write_text("\n".join(lines), encoding="utf-8")

    # validate against Java sources
    used = set()
    for fn in ("CrawlerConfig.java", "BugSettings.java"):
        f = ROOT / "src/main/java/com/kragnoth/creepycrawlies" / fn
        if not f.exists():
            continue
        src = f.read_text(encoding="utf-8")
        for m in re.finditer(r'\b(?:bool|integer|decimal|text|choice|strings|section)\(\s*b\s*,\s*(?:p\s*\+\s*)?"([A-Za-z_.]+)"', src):
            used.add(m.group(1))
    bad = False
    for u in sorted(used):
        full = [u] if u in G else [("bugs." + k + u) if u.startswith(".") else None for k in KINDS]
        if u.startswith("."):
            if any(("bugs." + k + u) not in G for k in KINDS):
                print("MISSING TEXT for per-bug option", u); bad = True
        elif u not in G:
            print("MISSING TEXT for", u); bad = True
    if bad:
        sys.exit(1)
    print(f"ok: {len(lang)} lang keys, {len(used)} option paths checked")

main()
