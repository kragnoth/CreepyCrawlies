package com.kragnoth.creepycrawlies;

import net.minecraft.client.model.geom.ModelLayerLocation;
import org.jetbrains.annotations.Nullable;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

/**
 * Bug types, each drawn with the matching vanilla entity model and texture.
 * "Size" is the bug's length in blocks (world) or GUI pixels (screen), divided by 1.4.
 */
public enum BugKind {
    SPIDER(ModelLayers.SPIDER, "textures/entity/spider/spider.png", true, 1.625f,
            0.13f, 0.30f, 9f, 16f, 0.040f, 2.6f, 0x4F6A1E),
    CAVE_SPIDER(ModelLayers.CAVE_SPIDER, "textures/entity/spider/cave_spider.png", true, 1.625f,
            0.10f, 0.22f, 8f, 13f, 0.060f, 3.0f, 0x3E6A5A),
    SILVERFISH(ModelLayers.SILVERFISH, "textures/entity/silverfish.png", false, 1.06f,
            0.10f, 0.20f, 8f, 13f, 0.070f, 3.4f, 0x8C8C7A),
    /** Alex's Caves Gammaroach; only used when Alex's Caves is installed. */
    GAMMAROACH(null, null, true, 2.0f,
            0.10f, 0.20f, 8f, 13f, 0.075f, 2.4f, 0x7FA02A);

    public static final ResourceLocation SPIDER_EYES = ResourceLocation.withDefaultNamespace("textures/entity/spider_eyes.png");

    @Nullable public final ModelLayerLocation layer;
    public final ResourceLocation texture;
    public final boolean glowingEyes;
    /** Length of the vanilla model in blocks at scale 1, used to normalise sizes. */
    public final float modelLength;
    public final float worldMin, worldMax, screenMin, screenMax;
    /** Blocks per tick at a mid-sized bug. */
    public final float speed;
    /** How fast the leg cycle runs relative to distance travelled. */
    public final float stride;
    /** Goo colour when squished. */
    public final int splat;

    BugKind(@Nullable ModelLayerLocation layer, @Nullable String texture, boolean glowingEyes, float modelLength,
            float worldMin, float worldMax, float screenMin, float screenMax, float speed, float stride, int splat) {
        this.layer = layer;
        this.texture = texture == null ? AlexsCavesModels.GAMMAROACH : ResourceLocation.withDefaultNamespace(texture);
        this.glowingEyes = glowingEyes;
        this.modelLength = modelLength;
        this.worldMin = worldMin;
        this.worldMax = worldMax;
        this.screenMin = screenMin;
        this.screenMax = screenMax;
        this.speed = speed;
        this.stride = stride;
        this.splat = splat;
    }

    public boolean isSpider() {
        return this == SPIDER || this == CAVE_SPIDER;
    }

    public float worldSize(float t) {
        return worldMin + (worldMax - worldMin) * t;
    }

    public float screenSize(float t) {
        return screenMin + (screenMax - screenMin) * t;
    }

    public static BugKind random(RandomSource r) {
        float f = r.nextFloat();
        if (AlexsCavesModels.available()) {
            return f < 0.40f ? SPIDER : f < 0.55f ? CAVE_SPIDER : f < 0.65f ? SILVERFISH : GAMMAROACH;
        }
        return f < 0.5f ? SPIDER : f < 0.75f ? CAVE_SPIDER : SILVERFISH;
    }
}
