package com.kragnoth.creepycrawlies;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.SilverfishModel;
import net.minecraft.client.model.SpiderModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;

/**
 * Draws bugs with real mob models and textures: vanilla spider, cave spider and silverfish
 * (so resource packs that retexture those mobs retexture the bugs too), plus the Alex's Caves
 * Gammaroach and Gloomoth when that mod is installed.
 *
 * Expects the pose in bug space (+Y up off the surface, +Z forward, feet at Y=0) scaled so one
 * unit equals the bug's {@code size}; converts to entity model space internally.
 *
 * Note: every getBuffer call below may end the previous batch, so callers must not hold on to
 * a VertexConsumer across calls into this class.
 */
public final class BugRenderer {
    private static final Map<BugKind, HierarchicalModel<Entity>> VANILLA = new EnumMap<>(BugKind.class);
    private static final RenderType SPIDER_EYES = RenderType.eyes(BugKind.SPIDER_EYES);
    private static final int EYES_LIGHT = 0xF00000;
    private static final int WHITE = 0xFFFFFFFF;

    private BugRenderer() {}

    private static HierarchicalModel<Entity> vanilla(BugKind kind) {
        return VANILLA.computeIfAbsent(kind, k -> {
            ModelPart root = Minecraft.getInstance().getEntityModels().bakeLayer(k.layer);
            return k == BugKind.SILVERFISH ? new SilverfishModel<>(root) : new SpiderModel<>(root);
        });
    }

    /** Converts bug space to entity-model space (Y down, model faces -Z, feet at y = 1.501). */
    private static void toModelSpace(PoseStack ps, float modelLength) {
        float s = 1.4f / modelLength;
        ps.scale(s, -s, -s);
        ps.translate(0f, -1.501f, 0f);
    }

    /**
     * @param walkPhase distance-driven animation phase
     * @param moving    0..1, how much the legs should swing
     * @param time      ticks, for idle motion (antennae)
     */
    public static void draw(PoseStack ps, MultiBufferSource buffers, BugKind kind, float walkPhase, float moving,
                            float time, int packedLight) {
        ps.pushPose();
        toModelSpace(ps, kind.modelLength);
        if (kind == BugKind.GAMMAROACH) {
            AlexsCavesModels.Roach roach = AlexsCavesModels.roach();
            roach.animate(walkPhase, moving, time);
            roach.root.render(ps, buffers.getBuffer(RenderType.entityCutoutNoCull(AlexsCavesModels.GAMMAROACH)),
                    packedLight, OverlayTexture.NO_OVERLAY, WHITE);
            roach.root.render(ps, buffers.getBuffer(RenderType.eyes(AlexsCavesModels.GAMMAROACH_EYES)),
                    EYES_LIGHT, OverlayTexture.NO_OVERLAY, WHITE);
        } else {
            HierarchicalModel<Entity> model = vanilla(kind);
            if (kind == BugKind.SILVERFISH) {
                // the silverfish wiggle runs on "age"; drive it by distance so it stops when the bug stops
                model.setupAnim(null, 0f, 0f, walkPhase * 0.9f, 0f, 0f);
            } else {
                model.setupAnim(null, walkPhase, moving, 0f, 0f, 0f);
            }
            model.renderToBuffer(ps, buffers.getBuffer(RenderType.entityCutoutNoCull(kind.texture)),
                    packedLight, OverlayTexture.NO_OVERLAY, WHITE);
            if (kind.glowingEyes) {
                model.renderToBuffer(ps, buffers.getBuffer(SPIDER_EYES), EYES_LIGHT, OverlayTexture.NO_OVERLAY, WHITE);
            }
        }
        ps.popPose();
    }

    /** A Gloomoth in flight, nose along +Z. One unit = the moth's length. */
    public static void drawMoth(PoseStack ps, MultiBufferSource buffers, float time, int packedLight) {
        ps.pushPose();
        toModelSpace(ps, 1.4f * 0.8f);
        ps.translate(0f, 0.4f, 0f); // centre the body on the flight point
        AlexsCavesModels.Moth moth = AlexsCavesModels.moth();
        moth.animate(time);
        moth.root.render(ps, buffers.getBuffer(RenderType.entityCutoutNoCull(AlexsCavesModels.GLOOMOTH)),
                packedLight, OverlayTexture.NO_OVERLAY, WHITE);
        moth.root.render(ps, buffers.getBuffer(RenderType.eyes(AlexsCavesModels.GLOOMOTH_EYESPOTS)),
                EYES_LIGHT, OverlayTexture.NO_OVERLAY, WHITE);
        ps.popPose();
    }
}
