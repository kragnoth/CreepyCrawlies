package com.kragnoth.creepycrawlies;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/** Owns, spawns, ticks and renders all bugs in the world. */
public final class WorldBugs {
    private static final List<WorldCrawler> BUGS = new ArrayList<>();
    private static final RandomSource RANDOM = RandomSource.create();
    private static int soundCooldown;

    private WorldBugs() {}

    static void clear() {
        BUGS.clear();
    }

    // ------------------------------------------------------------------ tick

    static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null) return;
        if (!Hallucination.allowed() || !CrawlerConfig.WORLD_BUGS.get()) {
            BUGS.clear();
            return;
        }

        Vec3 eye = player.getEyePosition();
        double despawnSq = Math.pow(CrawlerConfig.SPAWN_RADIUS.get() * 2.5 + 8, 2);
        for (Iterator<WorldCrawler> it = BUGS.iterator(); it.hasNext(); ) {
            WorldCrawler bug = it.next();
            bug.tick(level, player, RANDOM);
            if (bug.state == WorldCrawler.State.CRAWL && bug.age > bug.life && !inView(player, bug.pos)) bug.removed = true;
            if (bug.removed || bug.pos.distanceToSqr(eye) > despawnSq) it.remove();
        }

        int max = Hallucination.scaled(CrawlerConfig.MAX_WORLD_BUGS.get());
        if (Hallucination.active() && BUGS.size() < max && RANDOM.nextFloat() < 0.06f) {
            if (CrawlerConfig.CEILING_DROPPERS.get() && RANDOM.nextFloat() < 0.12f) spawnDropper(level, player);
            else spawnOnGround(level, player);
        }

        if (CrawlerConfig.SOUNDS.get() && --soundCooldown <= 0) {
            soundCooldown = 6 + RANDOM.nextInt(14);
            WorldCrawler near = nearest(eye, 4.0);
            if (near != null && near.state == WorldCrawler.State.CRAWL && near.pauseTicks == 0) {
                SoundEvent ev = RANDOM.nextFloat() < 0.85f ? SoundEvents.SPIDER_STEP : SoundEvents.SILVERFISH_AMBIENT;
                mc.getSoundManager().play(new SimpleSoundInstance(ev, SoundSource.AMBIENT,
                        0.05f + near.size * 0.2f, 1.7f + RANDOM.nextFloat() * 0.4f, RANDOM,
                        near.pos.x, near.pos.y, near.pos.z));
            }
        }
    }

    private static boolean inView(LocalPlayer player, Vec3 p) {
        Vec3 to = p.subtract(player.getEyePosition());
        double len = to.length();
        if (len < 1.0E-3) return true;
        return to.scale(1 / len).dot(player.getViewVector(1f)) > 0.45 && len < 20;
    }

    @Nullable
    private static WorldCrawler nearest(Vec3 from, double maxDist) {
        WorldCrawler best = null;
        double bestSq = maxDist * maxDist;
        for (WorldCrawler bug : BUGS) {
            double d = bug.pos.distanceToSqr(from);
            if (d < bestSq) {
                bestSq = d;
                best = bug;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ spawning

    private static void spawnOnGround(Level level, LocalPlayer player) {
        int radius = CrawlerConfig.SPAWN_RADIUS.get();
        for (int attempt = 0; attempt < 6; attempt++) {
            // mostly behind or beside the player, so they are "just there" when you turn around
            float yaw = (player.getYRot() + 90f + (RANDOM.nextFloat() < 0.8f ? 180f : 0f)
                    + (RANDOM.nextFloat() - 0.5f) * 200f) * Mth.DEG_TO_RAD;
            double dist = 2.5 + RANDOM.nextDouble() * (radius - 2.5);
            double x = player.getX() + Math.cos(yaw) * dist;
            double z = player.getZ() + Math.sin(yaw) * dist;
            Vec3 floor = findFloor(level, x, z, player.getY() + 3, player.getY() - 5);
            if (floor != null) {
                BUGS.add(new WorldCrawler(BugKind.random(RANDOM), RANDOM.nextFloat(), floor, WorldCrawler.State.CRAWL, RANDOM));
                return;
            }
        }
    }

    private static void spawnDropper(Level level, LocalPlayer player) {
        for (int attempt = 0; attempt < 4; attempt++) {
            double x = player.getX() + (RANDOM.nextDouble() - 0.5) * 6;
            double z = player.getZ() + (RANDOM.nextDouble() - 0.5) * 6;
            Vec3 ceiling = findCeiling(level, x, z, player.getEyeY(), player.getEyeY() + 7);
            if (ceiling != null) {
                BugKind kind = RANDOM.nextFloat() < 0.7f ? BugKind.SPIDER : BugKind.CAVE_SPIDER;
                WorldCrawler bug = new WorldCrawler(kind, RANDOM.nextFloat(), ceiling.subtract(0, 0.05, 0),
                        WorldCrawler.State.DESCEND, RANDOM);
                bug.pos = bug.prevPos = ceiling.subtract(0, bug.size * 1.5 + 0.05, 0);
                bug.anchor = ceiling;
                BUGS.add(bug);
                return;
            }
        }
    }

    @Nullable
    static Vec3 findFloor(Level level, double x, double z, double yTop, double yBottom) {
        for (int y = Mth.floor(yTop); y >= Mth.floor(yBottom); y--) {
            BlockPos bp = BlockPos.containing(x, y, z);
            if (!level.isLoaded(bp)) return null;
            VoxelShape shape = level.getBlockState(bp).getCollisionShape(level, bp);
            if (shape.isEmpty()) continue;
            double top = bp.getY() + shape.max(Direction.Axis.Y);
            Vec3 p = new Vec3(x, top + 0.002, z);
            if (WorldCrawler.isSolid(level, new Vec3(x, top - 0.01, z))
                    && !WorldCrawler.isSolid(level, p) && !WorldCrawler.isSolid(level, p.add(0, 0.3, 0))
                    && level.getFluidState(BlockPos.containing(p)).isEmpty()) {
                return p;
            }
        }
        return null;
    }

    @Nullable
    static Vec3 findCeiling(Level level, double x, double z, double yBottom, double yTop) {
        for (int y = Mth.floor(yBottom); y <= Mth.floor(yTop); y++) {
            BlockPos bp = BlockPos.containing(x, y, z);
            if (!level.isLoaded(bp)) return null;
            VoxelShape shape = level.getBlockState(bp).getCollisionShape(level, bp);
            if (shape.isEmpty()) continue;
            double bottom = bp.getY() + shape.min(Direction.Axis.Y);
            if (bottom - yBottom < 1.5) return null; // too low to be dramatic
            return WorldCrawler.isSolid(level, new Vec3(x, bottom + 0.01, z)) ? new Vec3(x, bottom, z) : null;
        }
        return null;
    }

    // ------------------------------------------------------------------ hand-off from the screen

    /** Bugs that were on your inventory screen tumble off you onto the ground. */
    static void dropFromPlayer(LocalPlayer player, BugKind kind, float sizeT) {
        if (!CrawlerConfig.WORLD_BUGS.get()) return;
        float a = RANDOM.nextFloat() * Mth.TWO_PI;
        Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
        Vec3 at = player.position().add(out.scale(0.25)).add(0, 0.6 + RANDOM.nextDouble() * 0.9, 0);
        if (WorldCrawler.isSolid(player.level(), at)) at = player.position().add(0, 0.2, 0);
        WorldCrawler bug = new WorldCrawler(kind, sizeT, at, WorldCrawler.State.FALL, RANDOM);
        bug.startFall(out.scale(0.06 + RANDOM.nextDouble() * 0.06).add(0, 0.08, 0));
        bug.heading = out;
        BUGS.add(bug);
    }

    /** Takes the bugs closest to the player out of the world, nearest first. */
    static List<WorldCrawler> takeNear(Vec3 center, double radius, int max) {
        List<WorldCrawler> near = new ArrayList<>();
        for (WorldCrawler bug : BUGS) {
            if (bug.state != WorldCrawler.State.DESCEND && bug.pos.distanceTo(center) <= radius) near.add(bug);
        }
        near.sort(Comparator.comparingDouble(b -> b.pos.distanceToSqr(center)));
        if (near.size() > max) near = new ArrayList<>(near.subList(0, max));
        BUGS.removeAll(near);
        return near;
    }

    // ------------------------------------------------------------------ rendering

    static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || (BUGS.isEmpty() && !HeadFlies.hasFlies())) return;

        float pt = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack ps = new PoseStack();
        float time = (level.getGameTime() % 24000L) + pt;

        for (WorldCrawler bug : BUGS) {
            Vec3 p = bug.prevPos.lerp(bug.pos, pt);
            AABB box = new AABB(p, p).inflate(bug.size * 1.5 + 0.1);
            if (!event.getFrustum().isVisible(box)) continue;
            BlockPos lightPos = BlockPos.containing(p.add(WorldCrawler.vec(bug.normal).scale(0.3)));
            float light = light(level, lightPos);
            int packedLight = LevelRenderer.getLightColor(level, lightPos);

            if (bug.state == WorldCrawler.State.DESCEND && bug.anchor != null) {
                ps.pushPose();
                double tip = p.y + bug.size * 1.4;
                ps.translate(p.x - cam.x, tip - cam.y, p.z - cam.z);
                BugModel.thread(ps, buffers.getBuffer(RenderType.debugQuads()), (float) Math.max(0, bug.anchor.y - tip), light);
                ps.popPose();
            }

            ps.pushPose();
            ps.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
            Quaternionf q = new Quaternionf(bug.prevRot).slerp(bug.rot, pt);
            ps.mulPose(q);
            if (bug.state == WorldCrawler.State.DESCEND) {
                // hang head-down from the thread, slowly turning
                ps.translate(0, bug.size * 0.5, 0);
                ps.mulPose(com.mojang.math.Axis.YP.rotation(time * 0.02f + bug.sizeT * 6f));
                ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90f));
            }
            ps.scale(bug.size, bug.size, bug.size);
            float moving = Mth.clamp((bug.walkPhase - bug.prevWalkPhase) * 4f, 0f, 1f);
            BugRenderer.draw(ps, buffers, bug.kind, Mth.lerp(pt, bug.prevWalkPhase, bug.walkPhase), moving, time, packedLight);
            ps.popPose();
        }

        HeadFlies.render(ps, buffers, cam, pt, time, level);
        buffers.endLastBatch();
    }

    static float light(Level level, BlockPos pos) {
        int raw = level.getMaxLocalRawBrightness(pos);
        return 0.18f + 0.82f * (raw / 15f);
    }
}
