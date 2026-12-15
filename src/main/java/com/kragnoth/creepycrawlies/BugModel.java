package com.kragnoth.creepycrawlies;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.function.Consumer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Untextured bits drawn as coloured boxes through a 1x1 white texture: the fallback fly (when
 * Alex's Caves is not installed) and silk threads. Boxes are double sided.
 */
public final class BugModel {
    private static final Identifier WHITE = Identifier.fromNamespaceAndPath(CreepyCrawlies.MODID, "textures/misc/white.png");
    private static final PoseStack TMP = new PoseStack();
    private static RenderType layer;

    private BugModel() {}

    /** Translucent, lit, white-textured layer; vertex colour does the colouring. */
    public static RenderType layer() {
        if (layer == null) layer = RenderTypes.entityTranslucent(WHITE);
        return layer;
    }

    /** Runs {@code body} with a scratch PoseStack whose top is {@code pose} (for deferred geometry callbacks). */
    public static void run(PoseStack.Pose pose, Consumer<PoseStack> body) {
        TMP.pushPose();
        TMP.last().set(pose);
        body.accept(TMP);
        TMP.popPose();
    }

    // ------------------------------------------------------------------ fly

    public static void drawFly(PoseStack ps, VertexConsumer vc, float time, int light, int rgb) {
        box(ps, vc, -0.09f, -0.07f, -0.16f, 0.09f, 0.07f, 0.10f, tint(0x141414, rgb), light, 1f);
        box(ps, vc, -0.07f, -0.06f, 0.10f, 0.07f, 0.06f, 0.19f, tint(0x1C1C1C, rgb), light, 1f);
        box(ps, vc, -0.075f, -0.02f, 0.13f, -0.03f, 0.05f, 0.20f, tint(0x6A1A10, rgb), light, 1f);
        box(ps, vc, 0.03f, -0.02f, 0.13f, 0.075f, 0.05f, 0.20f, tint(0x6A1A10, rgb), light, 1f);
        float flap = Mth.sin(time * 2.6f) * 40f;
        for (int side = -1; side <= 1; side += 2) {
            ps.pushPose();
            ps.translate(side * 0.05f, 0.07f, 0.02f);
            ps.scale(side, 1f, 1f);
            ps.mulPose(Axis.ZP.rotationDegrees(10f + flap));
            ps.mulPose(Axis.YP.rotationDegrees(25f));
            box(ps, vc, 0f, 0f, -0.16f, 0.26f, 0.006f, 0.04f, 0xC8D0D4, light, 0.45f);
            ps.popPose();
        }
    }

    // ------------------------------------------------------------------ silk thread

    public static void thread(PoseStack ps, VertexConsumer vc, float length, int light) {
        box(ps, vc, -0.004f, 0f, -0.004f, 0.004f, length, 0.004f, 0xE6E6E6, light, 0.55f);
    }

    // ------------------------------------------------------------------ helpers

    private static int tint(int rgb, int multiplyRgb) {
        int r = ((rgb >> 16) & 0xFF) * ((multiplyRgb >> 16) & 0xFF) / 255;
        int g = ((rgb >> 8) & 0xFF) * ((multiplyRgb >> 8) & 0xFF) / 255;
        int b = (rgb & 0xFF) * (multiplyRgb & 0xFF) / 255;
        return (r << 16) | (g << 8) | b;
    }

    public static void box(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1,
                           int rgb, int light, float alpha) {
        PoseStack.Pose p = ps.last();
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        int a = Mth.clamp((int) (alpha * 255f), 0, 255);
        face(vc, p, r, g, b, a, light, 0, 1, 0, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        face(vc, p, r, g, b, a, light, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        face(vc, p, r, g, b, a, light, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        face(vc, p, r, g, b, a, light, 0, 0, -1, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        face(vc, p, r, g, b, a, light, 1, 0, 0, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
        face(vc, p, r, g, b, a, light, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
    }

    /** One quad, emitted for both windings so it shows whichever way the layer culls. */
    private static void face(VertexConsumer vc, PoseStack.Pose p, int r, int g, int b, int a, int light,
                             float nx, float ny, float nz,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz) {
        vert(vc, p, r, g, b, a, light, nx, ny, nz, ax, ay, az);
        vert(vc, p, r, g, b, a, light, nx, ny, nz, bx, by, bz);
        vert(vc, p, r, g, b, a, light, nx, ny, nz, cx, cy, cz);
        vert(vc, p, r, g, b, a, light, nx, ny, nz, dx, dy, dz);
        vert(vc, p, r, g, b, a, light, -nx, -ny, -nz, dx, dy, dz);
        vert(vc, p, r, g, b, a, light, -nx, -ny, -nz, cx, cy, cz);
        vert(vc, p, r, g, b, a, light, -nx, -ny, -nz, bx, by, bz);
        vert(vc, p, r, g, b, a, light, -nx, -ny, -nz, ax, ay, az);
    }

    private static void vert(VertexConsumer vc, PoseStack.Pose p, int r, int g, int b, int a, int light,
                             float nx, float ny, float nz, float x, float y, float z) {
        vc.addVertex(p.pose(), x, y, z).setColor(r, g, b, a).setUv(0.5f, 0.5f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
    }
}
