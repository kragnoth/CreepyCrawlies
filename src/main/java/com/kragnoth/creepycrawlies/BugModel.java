package com.kragnoth.creepycrawlies;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Untextured bits drawn into a POSITION_COLOR quad buffer: the fallback fly (when Alex's Caves
 * is not installed), silk threads, shadows and squish splats.
 */
public final class BugModel {
    private BugModel() {}

    // ------------------------------------------------------------------ fly

    public static void drawFly(PoseStack ps, VertexConsumer vc, float time, float light) {
        box(ps, vc, -0.09f, -0.07f, -0.16f, 0.09f, 0.07f, 0.10f, 0x141414, light, 1f);
        box(ps, vc, -0.07f, -0.06f, 0.10f, 0.07f, 0.06f, 0.19f, 0x1C1C1C, light, 1f);
        box(ps, vc, -0.075f, -0.02f, 0.13f, -0.03f, 0.05f, 0.20f, 0x6A1A10, light, 1f);
        box(ps, vc, 0.03f, -0.02f, 0.13f, 0.075f, 0.05f, 0.20f, 0x6A1A10, light, 1f);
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

    public static void thread(PoseStack ps, VertexConsumer vc, float length, float light) {
        box(ps, vc, -0.004f, 0f, -0.004f, 0.004f, length, 0.004f, 0xE6E6E6, Math.max(light, 0.6f), 0.55f);
    }

    // ------------------------------------------------------------------ helpers

    /** Flat-shaded box. Culling is off for the render type used, so winding does not matter. */
    public static void box(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1,
                           int rgb, float light, float alpha) {
        Matrix4f m = ps.last().pose();
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        int a = Mth.clamp((int) (alpha * 255f), 0, 255);
        // top
        quad(vc, m, r, g, b, a, light, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        // bottom
        quad(vc, m, r, g, b, a, light * 0.45f, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        // front / back
        quad(vc, m, r, g, b, a, light * 0.85f, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        quad(vc, m, r, g, b, a, light * 0.70f, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        // sides
        quad(vc, m, r, g, b, a, light * 0.75f, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
        quad(vc, m, r, g, b, a, light * 0.62f, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
    }

    /** Flat colored quad in the model's XZ plane at height y (used for shadows and splats). */
    public static void flat(PoseStack ps, VertexConsumer vc, float x0, float z0, float x1, float z1, float y, int rgb, float alpha) {
        Matrix4f m = ps.last().pose();
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        int a = Mth.clamp((int) (alpha * 255f), 0, 255);
        quad(vc, m, r, g, b, a, 1f, x0, y, z0, x0, y, z1, x1, y, z1, x1, y, z0);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, int r, int g, int b, int a, float shade,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz) {
        int sr = Mth.clamp((int) (r * shade), 0, 255);
        int sg = Mth.clamp((int) (g * shade), 0, 255);
        int sb = Mth.clamp((int) (b * shade), 0, 255);
        vc.addVertex(m, ax, ay, az).setColor(sr, sg, sb, a);
        vc.addVertex(m, bx, by, bz).setColor(sr, sg, sb, a);
        vc.addVertex(m, cx, cy, cz).setColor(sr, sg, sb, a);
        vc.addVertex(m, dx, dy, dz).setColor(sr, sg, sb, a);
    }
}
