package com.kragnoth.creepycrawlies;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A few flies orbiting the player's head on lazy, jittery loops. Purely visual. */
public final class HeadFlies {
    private static final List<Fly> FLIES = new ArrayList<>();
    private static final RandomSource RANDOM = RandomSource.create();
    private static final float SCALE = 0.11f;
    private static final float MOTH_SCALE = 0.17f;

    private static final class Fly {
        final float radius = (0.45f + RANDOM.nextFloat() * 0.45f) * (float) CrawlerConfig.FLY_ORBIT.get().doubleValue();
        final float w1 = (0.09f + RANDOM.nextFloat() * 0.08f) * (float) CrawlerConfig.FLY_SPEED.get().doubleValue() * (RANDOM.nextBoolean() ? 1 : -1);
        final float w2 = 0.05f + RANDOM.nextFloat() * 0.07f;
        final float phase = RANDOM.nextFloat() * Mth.TWO_PI;
        final float yOffset = (RANDOM.nextFloat() - 0.3f) * 0.35f;
        Vec3 pos, prevPos;
        int t;
        int dartTicks;
        Vec3 dart = Vec3.ZERO;
        boolean leaving;

        Fly(Vec3 start) {
            pos = prevPos = start;
        }
    }

    private HeadFlies() {}

    static boolean hasFlies() {
        return !FLIES.isEmpty();
    }

    static void clear() {
        FLIES.clear();
    }

    static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || !Hallucination.allowed()) {
            FLIES.clear();
            return;
        }
        int wanted = Hallucination.active() ? Hallucination.scaled(CrawlerConfig.HEAD_FLIES.get()) : 0;
        Vec3 center = player.getEyePosition().add(0, 0.15, 0);

        int staying = 0;
        for (Fly f : FLIES) if (!f.leaving) staying++;
        if (staying < wanted && RANDOM.nextFloat() < 0.05f) {
            float a = RANDOM.nextFloat() * Mth.TWO_PI;
            FLIES.add(new Fly(center.add(Math.cos(a) * 6, 1.5, Math.sin(a) * 6)));
        } else if (staying > wanted) {
            for (Fly f : FLIES) {
                if (!f.leaving) {
                    f.leaving = true;
                    float a = RANDOM.nextFloat() * Mth.TWO_PI;
                    f.dart = new Vec3(Math.cos(a), 0.4, Math.sin(a)).normalize().scale(0.35);
                    break;
                }
            }
        }

        FLIES.removeIf(f -> f.leaving && f.pos.distanceToSqr(center) > 100);
        for (Fly f : FLIES) {
            f.prevPos = f.pos;
            f.t++;
            if (f.leaving) {
                f.pos = f.pos.add(f.dart);
                continue;
            }
            if (f.dartTicks > 0) {
                f.dartTicks--;
                f.pos = f.pos.add(f.dart);
                continue;
            }
            if (RANDOM.nextFloat() < 0.01f) {
                f.dartTicks = 4 + RANDOM.nextInt(6);
                f.dart = new Vec3(RANDOM.nextGaussian(), RANDOM.nextGaussian() * 0.4, RANDOM.nextGaussian()).normalize().scale(0.18);
            }
            float ang = f.t * f.w1 + f.phase;
            Vec3 target = center.add(
                    Math.cos(ang) * f.radius,
                    Math.sin(f.t * f.w2 + f.phase) * 0.22 + f.yOffset,
                    Math.sin(ang) * f.radius * 0.85);
            target = target.add(RANDOM.nextGaussian() * 0.04, RANDOM.nextGaussian() * 0.04, RANDOM.nextGaussian() * 0.04);
            f.pos = f.pos.lerp(target, 0.3);
        }
    }

    private static boolean moths() {
        return switch (CrawlerConfig.FLY_KIND.get()) {
            case MOTH -> AlexsCavesModels.installed();
            case FLY -> false;
            case AUTO -> AlexsCavesModels.available();
        };
    }

    static void render(PoseStack ps, SubmitNodeCollector collector, BugRenderer.Sink sink, Vec3 cam, float pt, float time, Level level) {
        boolean moths = moths();
        float sizeMul = (float) CrawlerConfig.FLY_SIZE.get().doubleValue();
        for (Fly f : FLIES) {
            Vec3 p = f.prevPos.lerp(f.pos, pt);
            Vec3 dir = f.pos.subtract(f.prevPos);
            ps.pushPose();
            ps.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
            if (dir.lengthSqr() > 1.0E-6) {
                Vector3f d = new Vector3f((float) dir.x, (float) dir.y, (float) dir.z).normalize();
                ps.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 0, 1), d));
            }
            int light = LevelRenderer.getLightCoords(level, BlockPos.containing(p));
            if (moths) {
                // Gloomoths are drawn to you like a lamp
                float s = MOTH_SCALE * sizeMul;
                ps.scale(s, s, s);
                BugRenderer.drawMoth(ps, sink, time + f.phase * 10f, light);
            } else {
                float s = SCALE * sizeMul;
                ps.scale(s, s, s);
                float t = time + f.phase * 10f;
                collector.submitCustomGeometry(ps, BugModel.layer(),
                        (pose, vc) -> BugModel.run(pose, st -> BugModel.drawFly(st, vc, t, light, 0xFFFFFF)));
            }
            ps.popPose();
        }
    }
}
