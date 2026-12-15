package com.kragnoth.creepycrawlies;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.ConfigValue;
import net.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import net.neoforged.neoforge.common.ModConfigSpec.EnumValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

import static com.kragnoth.creepycrawlies.CrawlerConfig.*;

/** Everything the player can change about one kind of bug (config section {@code bugs.<id>}). */
public final class BugSettings {
    public enum SkyRule { ANY, OPEN_SKY_ONLY, UNDER_COVER_ONLY }

    public final BugKind kind;
    public final BooleanValue enabled, glowingEyes;
    public final IntValue weight;
    public final DoubleValue sizeScale, soundVolume;
    public final ConfigValue<String> tint, splatColor;

    public final BooleanValue worldEnabled, climbWalls;
    public final DoubleValue worldMin, worldMax, worldSpeed;
    public final IntValue ceilingDropWeight, minLight, maxLight, maxWorld;
    public final EnumValue<SkyRule> sky;
    public final ConfigValue<List<? extends String>> dimWhitelist, dimBlacklist;

    public final BooleanValue screenEnabled, fleesCursor, visitsItems, squishable;
    public final DoubleValue screenMin, screenMax, screenSpeed;
    public final IntValue fleeRadius, squishHits, maxScreen;

    BugSettings(ModConfigSpec.Builder b, BugKind k) {
        this.kind = k;
        String p = "bugs." + k.id;
        section(b, p);
        enabled = bool(b, p + ".enabled", true);
        weight = integer(b, p + ".weight", k.defaultWeight, 0, 100);
        sizeScale = decimal(b, p + ".sizeScale", 1.0, 0.25, 4.0);
        tint = text(b, p + ".tint", "#FFFFFF");
        glowingEyes = bool(b, p + ".glowingEyes", true);
        splatColor = text(b, p + ".splatColor", String.format("#%06X", k.splat));
        soundVolume = decimal(b, p + ".soundVolume", 1.0, 0.0, 2.0);

        section(b, p + ".world");
        worldEnabled = bool(b, p + ".world.enabled", true);
        worldMin = decimal(b, p + ".world.minSize", k.worldMin, 0.02, 2.0);
        worldMax = decimal(b, p + ".world.maxSize", k.worldMax, 0.02, 2.0);
        worldSpeed = decimal(b, p + ".world.speed", 1.0, 0.1, 4.0);
        climbWalls = bool(b, p + ".world.climbWalls", true);
        ceilingDropWeight = integer(b, p + ".world.ceilingDropWeight", k.defaultDropWeight, 0, 100);
        minLight = integer(b, p + ".world.minLight", 0, 0, 15);
        maxLight = integer(b, p + ".world.maxLight", 15, 0, 15);
        sky = choice(b, p + ".world.sky", SkyRule.ANY);
        dimWhitelist = strings(b, p + ".world.dimensionWhitelist");
        dimBlacklist = strings(b, p + ".world.dimensionBlacklist");
        maxWorld = integer(b, p + ".world.maxCount", 100, 0, 200);
        b.pop();

        section(b, p + ".screen");
        screenEnabled = bool(b, p + ".screen.enabled", true);
        screenMin = decimal(b, p + ".screen.minSize", k.screenMin, 3.0, 64.0);
        screenMax = decimal(b, p + ".screen.maxSize", k.screenMax, 3.0, 64.0);
        screenSpeed = decimal(b, p + ".screen.speed", 1.0, 0.1, 4.0);
        fleesCursor = bool(b, p + ".screen.fleesCursor", true);
        fleeRadius = integer(b, p + ".screen.fleeRadius", 26, 0, 200);
        visitsItems = bool(b, p + ".screen.visitsItems", true);
        squishable = bool(b, p + ".screen.squishable", true);
        squishHits = integer(b, p + ".screen.squishHits", 1, 1, 10);
        maxScreen = integer(b, p + ".screen.maxCount", 60, 0, 60);
        b.pop();
        b.pop();
    }

    // ------------------------------------------------------------------ derived values

    public float worldSize(float t) {
        double lo = Math.min(worldMin.get(), worldMax.get()), hi = Math.max(worldMin.get(), worldMax.get());
        return (float) ((lo + (hi - lo) * t) * sizeScale.get());
    }

    public float screenSize(float t) {
        double lo = Math.min(screenMin.get(), screenMax.get()), hi = Math.max(screenMin.get(), screenMax.get());
        return (float) ((lo + (hi - lo) * t) * sizeScale.get());
    }

    /** Opaque ARGB tint for the model. */
    public int tintArgb() {
        return 0xFF000000 | parseRgb(tint.get(), 0xFFFFFF);
    }

    public int splatRgb() {
        return parseRgb(splatColor.get(), kind.splat);
    }

    /** True if this bug may spawn at {@code pos} in {@code level} (dimension, light and sky rules). */
    public boolean allowedAt(Level level, BlockPos pos) {
        if (!worldEnabled.get()) return false;
        String dim = level.dimension().identifier().toString();
        List<? extends String> white = dimWhitelist.get();
        if (!white.isEmpty() && !white.contains(dim)) return false;
        if (dimBlacklist.get().contains(dim)) return false;
        int light = level.getMaxLocalRawBrightness(pos);
        if (light < minLight.get() || light > maxLight.get()) return false;
        return switch (sky.get()) {
            case ANY -> true;
            case OPEN_SKY_ONLY -> level.canSeeSky(pos);
            case UNDER_COVER_ONLY -> !level.canSeeSky(pos);
        };
    }
}
