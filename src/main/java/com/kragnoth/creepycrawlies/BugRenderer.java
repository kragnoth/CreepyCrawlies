package com.kragnoth.creepycrawlies;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.monster.endermite.EndermiteModel;
import net.minecraft.client.model.monster.silverfish.SilverfishModel;
import net.minecraft.client.model.monster.spider.SpiderModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;

/**
 * Draws bugs with real mob models and textures (vanilla spider, cave spider, silverfish and
 * endermite, so resource packs retexture the bugs too) plus the Alex's Caves Gammaroach and
 * Gloomoth when that mod is installed.
 *
 * Expects the pose in bug space (+Y up off the surface, +Z forward, feet at Y=0) scaled so one
 * unit equals the bug's size. Output goes to a {@link Sink}: the world sink defers the drawing to
 * the level's submit pass, the GUI sink draws straight into a picture-in-picture buffer.
 */
public final class BugRenderer {
    private static final Map<BugKind, EntityModel<? super LivingEntityRenderState>> VANILLA = new EnumMap<>(BugKind.class);
    private static final int WHITE = 0xFFFFFFFF;

    /** Paints one model layer into a vertex consumer. */
    public interface Painter {
        void paint(PoseStack ps, VertexConsumer vc, int light, int color);
    }

    /** Where painted layers go. */
    public interface Sink {
        void layer(RenderType type, int light, int color, Painter painter);
    }

    private BugRenderer() {}

    /** Deferred drawing through the level's submit system; {@code ps} is captured at each call. */
    public static Sink world(SubmitNodeCollector collector, PoseStack ps) {
        return (type, light, color, painter) -> collector.submitCustomGeometry(ps, type,
                (pose, vc) -> BugModel.run(pose, s -> painter.paint(s, vc, light, color)));
    }

    /** Immediate drawing into a buffer source (GUI picture-in-picture). */
    public static Sink immediate(MultiBufferSource buffers, PoseStack ps) {
        return (type, light, color, painter) -> painter.paint(ps, buffers.getBuffer(type), light, color);
    }

    private static EntityModel<? super LivingEntityRenderState> vanilla(BugKind kind) {
        return VANILLA.computeIfAbsent(kind, k -> {
            ModelPart root = Minecraft.getInstance().getEntityModels().bakeLayer(k.layer);
            return switch (k.family) {
                case SILVERFISH -> new SilverfishModel(root);
                case ENDERMITE -> new EndermiteModel(root);
                default -> new SpiderModel(root);
            };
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
    public static void draw(PoseStack ps, Sink sink, BugKind kind, float walkPhase, float moving, float time, int light) {
        BugSettings cfg = kind.cfg();
        int tint = cfg.tintArgb();
        ps.pushPose();
        toModelSpace(ps, kind.modelLength);
        if (kind.family == BugKind.Family.ROACH) {
            sink.layer(RenderTypes.entityCutout(AlexsCavesModels.GAMMAROACH), light, tint, (s, vc, l, c) -> {
                AlexsCavesModels.Roach roach = AlexsCavesModels.roach();
                roach.animate(walkPhase, moving, time);
                roach.root.render(s, vc, l, OverlayTexture.NO_OVERLAY, c);
            });
            if (cfg.glowingEyes.get()) {
                sink.layer(RenderTypes.eyes(AlexsCavesModels.GAMMAROACH_EYES), LightCoordsUtil.FULL_BRIGHT, WHITE, (s, vc, l, c) -> {
                    AlexsCavesModels.Roach roach = AlexsCavesModels.roach();
                    roach.animate(walkPhase, moving, time);
                    roach.root.render(s, vc, l, OverlayTexture.NO_OVERLAY, c);
                });
            }
        } else {
            EntityModel<? super LivingEntityRenderState> model = vanilla(kind);
            Painter body = (s, vc, l, c) -> {
                LivingEntityRenderState st = new LivingEntityRenderState();
                if (kind.family == BugKind.Family.SPIDER) {
                    st.walkAnimationPos = walkPhase;
                    st.walkAnimationSpeed = moving;
                } else {
                    // the wiggle runs on "age"; drive it by distance so it stops when the bug stops
                    st.ageInTicks = walkPhase * 0.9f;
                }
                model.setupAnim(st);
                model.renderToBuffer(s, vc, l, OverlayTexture.NO_OVERLAY, c);
            };
            sink.layer(model.renderType(kind.texture), light, tint, body);
            if (kind.hasEyes && cfg.glowingEyes.get()) {
                sink.layer(RenderTypes.eyes(BugKind.SPIDER_EYES), LightCoordsUtil.FULL_BRIGHT, WHITE, body);
            }
        }
        ps.popPose();
    }

    /** A Gloomoth in flight, nose along +Z. One unit = the moth's length. */
    public static void drawMoth(PoseStack ps, Sink sink, float time, int light) {
        ps.pushPose();
        toModelSpace(ps, 1.4f * 0.8f);
        ps.translate(0f, 0.4f, 0f); // centre the body on the flight point
        sink.layer(RenderTypes.entityCutout(AlexsCavesModels.GLOOMOTH), light, WHITE, (s, vc, l, c) -> {
            AlexsCavesModels.Moth moth = AlexsCavesModels.moth();
            moth.animate(time);
            moth.root.render(s, vc, l, OverlayTexture.NO_OVERLAY, c);
        });
        sink.layer(RenderTypes.eyes(AlexsCavesModels.GLOOMOTH_EYESPOTS), LightCoordsUtil.FULL_BRIGHT, WHITE, (s, vc, l, c) -> {
            AlexsCavesModels.Moth moth = AlexsCavesModels.moth();
            moth.animate(time);
            moth.root.render(s, vc, l, OverlayTexture.NO_OVERLAY, c);
        });
        ps.popPose();
    }
}
