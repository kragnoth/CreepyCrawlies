package com.kragnoth.creepycrawlies;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Client config (config/creepycrawlies-client.toml), editable in-game from the mod list.
 * Option text comes from tools/gen_config_text.py (lang file and {@link ConfigText}).
 */
public final class CrawlerConfig {
    public enum Mode { ALWAYS, EPISODES, DARKNESS, UNDERGROUND, LOW_HEALTH }
    public enum ScreenScope { CONTAINERS, PLAYER_INVENTORY, ALL }
    public enum FlyKind { AUTO, FLY, MOTH }

    public static final ModConfigSpec SPEC;
    private static final Map<BugKind, BugSettings> BUGS = new EnumMap<>(BugKind.class);

    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.EnumValue<Mode> MODE;
    public static final ModConfigSpec.IntValue FIRST_EPISODE_DELAY, EPISODE_GAP_MIN, EPISODE_GAP_MAX,
            EPISODE_LENGTH_MIN, EPISODE_LENGTH_MAX, HALLOWEEN_MULTIPLIER, DARKNESS_LIGHT, UNDERGROUND_MAX_Y, LOW_HEALTH_PERCENT;
    public static final ModConfigSpec.BooleanValue HALLOWEEN_BOOST;
    public static final ModConfigSpec.DoubleValue INTENSITY, SPAWN_RATE;

    public static final ModConfigSpec.BooleanValue WORLD_BUGS, SPAWN_BEHIND, CLIMB_WALLS, CEILING_DROPPERS;
    public static final ModConfigSpec.IntValue MAX_WORLD_BUGS, SPAWN_RADIUS, DROPPER_CHANCE, LIFETIME_MIN, LIFETIME_MAX, CURIOUS_PERCENT;
    public static final ModConfigSpec.DoubleValue SCURRY_DISTANCE;

    public static final ModConfigSpec.BooleanValue SCREEN_BUGS, SQUISHABLE, DROP_ON_CLOSE;
    public static final ModConfigSpec.EnumValue<ScreenScope> SCREEN_SCOPE;
    public static final ModConfigSpec.IntValue MAX_SCREEN_BUGS, SPLAT_SECONDS;

    public static final ModConfigSpec.IntValue HEAD_FLIES;
    public static final ModConfigSpec.EnumValue<FlyKind> FLY_KIND;
    public static final ModConfigSpec.DoubleValue FLY_SIZE, FLY_SPEED, FLY_ORBIT;

    public static final ModConfigSpec.BooleanValue SOUNDS, ALEXS_CAVES;
    public static final ModConfigSpec.DoubleValue SOUND_VOLUME;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        section(b, "general");
        ENABLED = bool(b, "general.enabled", true);
        MODE = choice(b, "general.mode", Mode.EPISODES);
        FIRST_EPISODE_DELAY = integer(b, "general.firstEpisodeDelay", 45, 0, 3600);
        EPISODE_GAP_MIN = integer(b, "general.episodeGapMin", 120, 5, 7200);
        EPISODE_GAP_MAX = integer(b, "general.episodeGapMax", 420, 5, 7200);
        EPISODE_LENGTH_MIN = integer(b, "general.episodeLengthMin", 50, 5, 3600);
        EPISODE_LENGTH_MAX = integer(b, "general.episodeLengthMax", 140, 5, 3600);
        HALLOWEEN_BOOST = bool(b, "general.halloweenBoost", true);
        HALLOWEEN_MULTIPLIER = integer(b, "general.halloweenMultiplier", 2, 1, 10);
        INTENSITY = decimal(b, "general.intensity", 1.0, 0.1, 5.0);
        SPAWN_RATE = decimal(b, "general.spawnRate", 1.0, 0.1, 5.0);
        DARKNESS_LIGHT = integer(b, "general.darknessLight", 7, 0, 15);
        UNDERGROUND_MAX_Y = integer(b, "general.undergroundMaxY", 50, -64, 320);
        LOW_HEALTH_PERCENT = integer(b, "general.lowHealthPercent", 50, 1, 100);
        b.pop();

        section(b, "world");
        WORLD_BUGS = bool(b, "world.worldBugs", true);
        MAX_WORLD_BUGS = integer(b, "world.maxWorldBugs", 14, 0, 200);
        SPAWN_RADIUS = integer(b, "world.spawnRadius", 9, 3, 32);
        SPAWN_BEHIND = bool(b, "world.spawnBehind", true);
        CLIMB_WALLS = bool(b, "world.climbWalls", true);
        CEILING_DROPPERS = bool(b, "world.ceilingDroppers", true);
        DROPPER_CHANCE = integer(b, "world.dropperChance", 12, 0, 100);
        LIFETIME_MIN = integer(b, "world.lifetimeMin", 40, 5, 600);
        LIFETIME_MAX = integer(b, "world.lifetimeMax", 120, 5, 600);
        SCURRY_DISTANCE = decimal(b, "world.scurryDistance", 1.8, 0.0, 8.0);
        CURIOUS_PERCENT = integer(b, "world.curiousPercent", 35, 0, 100);
        b.pop();

        section(b, "screen");
        SCREEN_BUGS = bool(b, "screen.screenBugs", true);
        SCREEN_SCOPE = choice(b, "screen.screenScope", ScreenScope.CONTAINERS);
        MAX_SCREEN_BUGS = integer(b, "screen.maxScreenBugs", 9, 0, 60);
        SQUISHABLE = bool(b, "screen.squishable", true);
        DROP_ON_CLOSE = bool(b, "screen.dropOnClose", true);
        SPLAT_SECONDS = integer(b, "screen.splatSeconds", 10, 1, 120);
        b.pop();

        section(b, "flies");
        HEAD_FLIES = integer(b, "flies.headFlies", 3, 0, 20);
        FLY_KIND = choice(b, "flies.flyKind", FlyKind.AUTO);
        FLY_SIZE = decimal(b, "flies.flySize", 1.0, 0.25, 3.0);
        FLY_SPEED = decimal(b, "flies.flySpeed", 1.0, 0.25, 3.0);
        FLY_ORBIT = decimal(b, "flies.flyOrbit", 1.0, 0.5, 2.5);
        b.pop();

        section(b, "misc");
        SOUNDS = bool(b, "misc.sounds", true);
        SOUND_VOLUME = decimal(b, "misc.soundVolume", 1.0, 0.0, 2.0);
        ALEXS_CAVES = bool(b, "misc.alexsCaves", true);
        b.pop();

        section(b, "bugs");
        for (BugKind k : BugKind.values()) BUGS.put(k, new BugSettings(b, k));
        b.pop();

        SPEC = b.build();
    }

    public static BugSettings settings(BugKind kind) {
        return BUGS.get(kind);
    }

    // ------------------------------------------------------------------ builder helpers

    private static String last(String path) {
        return path.substring(path.lastIndexOf('.') + 1);
    }

    static String key(String path) {
        return CreepyCrawlies.MODID + ".configuration." + path;
    }

    static void section(ModConfigSpec.Builder b, String path) {
        b.comment(ConfigText.of(path)).translation(key(path)).push(last(path));
    }

    static ModConfigSpec.BooleanValue bool(ModConfigSpec.Builder b, String path, boolean def) {
        return b.comment(ConfigText.of(path)).translation(key(path)).define(last(path), def);
    }

    static ModConfigSpec.IntValue integer(ModConfigSpec.Builder b, String path, int def, int min, int max) {
        return b.comment(ConfigText.of(path)).translation(key(path)).defineInRange(last(path), def, min, max);
    }

    static ModConfigSpec.DoubleValue decimal(ModConfigSpec.Builder b, String path, double def, double min, double max) {
        return b.comment(ConfigText.of(path)).translation(key(path)).defineInRange(last(path), def, min, max);
    }

    static ModConfigSpec.ConfigValue<String> text(ModConfigSpec.Builder b, String path, String def) {
        return b.comment(ConfigText.of(path)).translation(key(path))
                .define(last(path), def, o -> o instanceof String s && s.matches("#?[0-9a-fA-F]{6}"));
    }

    static <E extends Enum<E>> ModConfigSpec.EnumValue<E> choice(ModConfigSpec.Builder b, String path, E def) {
        return b.comment(ConfigText.of(path)).translation(key(path)).defineEnum(last(path), def);
    }

    static ModConfigSpec.ConfigValue<List<? extends String>> strings(ModConfigSpec.Builder b, String path) {
        return b.comment(ConfigText.of(path)).translation(key(path))
                .defineListAllowEmpty(last(path), List.of(), () -> "minecraft:overworld", o -> o instanceof String);
    }

    static int parseRgb(String s, int fallback) {
        try {
            return Integer.parseInt(s.startsWith("#") ? s.substring(1) : s, 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private CrawlerConfig() {}
}
