package com.kragnoth.creepycrawlies;

import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/**
 * The creepy crawlers. The enum holds each creature's built-in defaults (model, texture, size,
 * pace); everything the player can change lives in {@link BugSettings}, one per kind.
 * "Size" is the bug's length in blocks (world) or GUI pixels (screen), divided by 1.4.
 */
public enum BugKind {
    SPIDER("spider", Family.SPIDER, ModelLayers.SPIDER, "textures/entity/spider/spider.png", true, 1.625f,
            0.13f, 0.30f, 9f, 16f, 0.040f, 2.6f, 1.0f, 0x4F6A1E, 40, 70),
    CAVE_SPIDER("cave_spider", Family.SPIDER, ModelLayers.CAVE_SPIDER, "textures/entity/spider/cave_spider.png", true, 1.625f,
            0.10f, 0.22f, 8f, 13f, 0.060f, 3.0f, 1.0f, 0x3E6A5A, 15, 30),
    SILVERFISH("silverfish", Family.SILVERFISH, ModelLayers.SILVERFISH, "textures/entity/silverfish.png", false, 1.06f,
            0.10f, 0.20f, 8f, 13f, 0.070f, 3.4f, 1.5f, 0x8C8C7A, 20, 0),
    ENDERMITE("endermite", Family.ENDERMITE, ModelLayers.ENDERMITE, "textures/entity/endermite.png", false, 1.0f,
            0.08f, 0.18f, 7f, 11f, 0.075f, 3.6f, 1.5f, 0x6B3FA0, 6, 0),
    /** Alex's Caves Gammaroach; only used when Alex's Caves is installed. */
    GAMMAROACH("gammaroach", Family.ROACH, null, null, true, 2.0f,
            0.10f, 0.20f, 8f, 13f, 0.075f, 2.4f, 1.5f, 0x7FA02A, 20, 0);

    public enum Family { SPIDER, SILVERFISH, ENDERMITE, ROACH }

    public static final Identifier SPIDER_EYES = Identifier.withDefaultNamespace("textures/entity/spider_eyes.png");

    public final String id;
    public final Family family;
    @Nullable public final ModelLayerLocation layer;
    public final Identifier texture;
    public final boolean hasEyes;
    /** Length of the vanilla model in blocks at scale 1, used to normalise sizes. */
    public final float modelLength;
    public final float worldMin, worldMax, screenMin, screenMax;
    /** Blocks per tick at a mid-sized bug. */
    public final float speed;
    /** How fast the leg cycle runs relative to distance travelled. */
    public final float stride;
    /** Pace on screens relative to a spider. */
    public final float screenPace;
    public final int splat;
    public final int defaultWeight, defaultDropWeight;

    BugKind(String id, Family family, @Nullable ModelLayerLocation layer, @Nullable String texture, boolean hasEyes,
            float modelLength, float worldMin, float worldMax, float screenMin, float screenMax, float speed,
            float stride, float screenPace, int splat, int defaultWeight, int defaultDropWeight) {
        this.id = id;
        this.family = family;
        this.layer = layer;
        this.texture = texture == null ? AlexsCavesModels.GAMMAROACH : Identifier.withDefaultNamespace(texture);
        this.hasEyes = hasEyes;
        this.modelLength = modelLength;
        this.worldMin = worldMin;
        this.worldMax = worldMax;
        this.screenMin = screenMin;
        this.screenMax = screenMax;
        this.speed = speed;
        this.stride = stride;
        this.screenPace = screenPace;
        this.splat = splat;
        this.defaultWeight = defaultWeight;
        this.defaultDropWeight = defaultDropWeight;
    }

    public BugSettings cfg() {
        return CrawlerConfig.settings(this);
    }

    /** Alex's Caves bugs need that mod; everything else is always possible. */
    public boolean isInstalled() {
        return this != GAMMAROACH || AlexsCavesModels.available();
    }

    public static @Nullable BugKind byId(String id) {
        for (BugKind k : values()) if (k.id.equals(id)) return k;
        return null;
    }

    /** Picks a bug by spawn weight among the enabled kinds that pass {@code ok}; null if none. */
    public static @Nullable BugKind pick(RandomSource r, Predicate<BugKind> ok) {
        return pick(r, ok, k -> k.cfg().weight.get());
    }

    /** Like {@link #pick(RandomSource, Predicate)} but with a custom weight per kind. */
    public static @Nullable BugKind pick(RandomSource r, Predicate<BugKind> ok, ToIntFunction<BugKind> weight) {
        int total = 0;
        for (BugKind k : values()) if (usable(k, ok)) total += Math.max(0, weight.applyAsInt(k));
        if (total <= 0) return null;
        int roll = r.nextInt(total);
        for (BugKind k : values()) {
            if (!usable(k, ok)) continue;
            roll -= Math.max(0, weight.applyAsInt(k));
            if (roll < 0) return k;
        }
        return null;
    }

    private static boolean usable(BugKind k, Predicate<BugKind> ok) {
        return k.isInstalled() && k.cfg().enabled.get() && ok.test(k);
    }
}
