package com.kragnoth.creepycrawlies;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client config (config/creepycrawlies-client.toml). Editable in-game from the mod list. */
public final class CrawlerConfig {
    public enum Mode { ALWAYS, EPISODES }

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.EnumValue<Mode> MODE;
    public static final ModConfigSpec.IntValue FIRST_EPISODE_DELAY;
    public static final ModConfigSpec.IntValue EPISODE_GAP_MIN;
    public static final ModConfigSpec.IntValue EPISODE_GAP_MAX;
    public static final ModConfigSpec.IntValue EPISODE_LENGTH_MIN;
    public static final ModConfigSpec.IntValue EPISODE_LENGTH_MAX;
    public static final ModConfigSpec.BooleanValue HALLOWEEN_BOOST;

    public static final ModConfigSpec.BooleanValue WORLD_BUGS;
    public static final ModConfigSpec.IntValue MAX_WORLD_BUGS;
    public static final ModConfigSpec.IntValue SPAWN_RADIUS;
    public static final ModConfigSpec.BooleanValue CLIMB_WALLS;
    public static final ModConfigSpec.BooleanValue CEILING_DROPPERS;

    public static final ModConfigSpec.BooleanValue SCREEN_BUGS;
    public static final ModConfigSpec.IntValue MAX_SCREEN_BUGS;
    public static final ModConfigSpec.BooleanValue SQUISHABLE;

    public static final ModConfigSpec.IntValue HEAD_FLIES;
    public static final ModConfigSpec.BooleanValue ALEXS_CAVES;
    public static final ModConfigSpec.BooleanValue SOUNDS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.push("general");
        ENABLED = b.comment("Master switch.").translation(key("enabled")).define("enabled", true);
        MODE = b.comment("ALWAYS: bugs are always around. EPISODES: they come and go in bouts.")
                .translation(key("mode")).defineEnum("mode", Mode.EPISODES);
        FIRST_EPISODE_DELAY = b.comment("Seconds after joining a world before the first episode.")
                .translation(key("firstEpisodeDelay")).defineInRange("firstEpisodeDelay", 45, 0, 3600);
        EPISODE_GAP_MIN = b.comment("Shortest quiet gap between episodes, in seconds.")
                .translation(key("episodeGapMin")).defineInRange("episodeGapMin", 120, 5, 7200);
        EPISODE_GAP_MAX = b.comment("Longest quiet gap between episodes, in seconds.")
                .translation(key("episodeGapMax")).defineInRange("episodeGapMax", 420, 5, 7200);
        EPISODE_LENGTH_MIN = b.comment("Shortest episode, in seconds.")
                .translation(key("episodeLengthMin")).defineInRange("episodeLengthMin", 50, 5, 3600);
        EPISODE_LENGTH_MAX = b.comment("Longest episode, in seconds.")
                .translation(key("episodeLengthMax")).defineInRange("episodeLengthMax", 140, 5, 3600);
        HALLOWEEN_BOOST = b.comment("On October 31st: always active and twice as many bugs.")
                .translation(key("halloweenBoost")).define("halloweenBoost", true);
        b.pop();

        b.push("world");
        WORLD_BUGS = b.comment("Bugs crawling around in the world.").translation(key("worldBugs")).define("worldBugs", true);
        MAX_WORLD_BUGS = b.translation(key("maxWorldBugs")).defineInRange("maxWorldBugs", 14, 0, 200);
        SPAWN_RADIUS = b.comment("How far from you (blocks) bugs appear.")
                .translation(key("spawnRadius")).defineInRange("spawnRadius", 9, 3, 32);
        CLIMB_WALLS = b.comment("Bugs climb walls and crawl on ceilings.").translation(key("climbWalls")).define("climbWalls", true);
        CEILING_DROPPERS = b.comment("Spiders lower themselves from ceilings on a thread.")
                .translation(key("ceilingDroppers")).define("ceilingDroppers", true);
        b.pop();

        b.push("screen");
        SCREEN_BUGS = b.comment("Bugs crawl across inventory screens.").translation(key("screenBugs")).define("screenBugs", true);
        MAX_SCREEN_BUGS = b.translation(key("maxScreenBugs")).defineInRange("maxScreenBugs", 9, 0, 60);
        SQUISHABLE = b.comment("Left-click a bug on screen to squish it (the click is swallowed).")
                .translation(key("squishable")).define("squishable", true);
        b.pop();

        b.push("misc");
        HEAD_FLIES = b.comment("Flies (or Gloomoths) buzzing around your head during an episode.")
                .translation(key("headFlies")).defineInRange("headFlies", 3, 0, 20);
        SOUNDS = b.comment("Skittering and squishing sounds.").translation(key("sounds")).define("sounds", true);
        ALEXS_CAVES = b.comment("If Alex's Caves is installed: Gammaroaches join the spiders and Gloomoths replace the flies.")
                .translation(key("alexsCaves")).define("alexsCaves", true);
        b.pop();

        SPEC = b.build();
    }

    private static String key(String name) {
        return CreepyCrawlies.MODID + ".configuration." + name;
    }

    private CrawlerConfig() {}
}
