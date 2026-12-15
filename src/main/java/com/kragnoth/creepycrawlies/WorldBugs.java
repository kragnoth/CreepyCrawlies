package com.kragnoth.creepycrawlies;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.jspecify.annotations.Nullable;
import org.joml.Quaternionf;
import java.util.function.Predicate;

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
        if (Hallucination.active() && BUGS.size() < max && RANDOM.nextFloat() < 0.06f * CrawlerConfig.SPAWN_RATE.get()) {
            if (CrawlerConfig.CEILING_DROPPERS.get() && RANDOM.nextInt(100) < CrawlerConfig.DROPPER_CHANCE.get()) spawnDropper(level, player);
            else spawnOnGround(level, player);
        }

        if (CrawlerConfig.SOUNDS.get() && --soundCooldown <= 0) {
            soundCooldown = 6 + RANDOM.nextInt(14);
            WorldCrawler near = nearest(eye, 4.0);
            if (near != null && near.state == WorldCrawler.State.CRAWL && near.pauseTicks == 0) {
                SoundEvent ev = RANDOM.nextFloat() < 0.85f ? SoundEvents.SPIDER_STEP : SoundEvents.SILVERFISH_AMBIENT;
                float vol = (0.05f + near.size * 0.2f) * (float) (CrawlerConfig.SOUND_VOLUME.get() * near.kind.cfg().soundVolume.get());
                if (vol > 0.001f) mc.getSoundManager().play(new SimpleSoundInstance(ev, SoundSource.AMBIENT,
                        vol, 1.7f + RANDOM.nextFloat() * 0.4f, RANDOM,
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

    static int count(BugKind kind) {
        int n = 0;
        for (WorldCrawler b : BUGS) if (b.kind == kind) n++;
        return n;
    }

    static int size() {
        return BUGS.size();
    }

    /** Releases a bug on the ground near the player (used by the command). */
    static boolean spawnNear(Level level, LocalPlayer player, BugKind kind) {
        for (int attempt = 0; attempt < 12; attempt++) {
            double a = RANDOM.nextDouble() * Math.PI * 2;
            double d = 1.5 + RANDOM.nextDouble() * 3.0;
            Vec3 floor = findFloor(level, player.getX() + Math.cos(a) * d, player.getZ() + Math.sin(a) * d, player.getY() + 3, player.getY() - 4);
            if (floor != null) {
                BUGS.add(new WorldCrawler(kind, RANDOM.nextFloat(), floor, WorldCrawler.State.CRAWL, RANDOM));
                return true;
            }
        }
        return false;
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
            float yaw = CrawlerConfig.SPAWN_BEHIND.get()
                    ? (player.getYRot() + 90f + (RANDOM.nextFloat() < 0.8f ? 180f : 0f) + (RANDOM.nextFloat() - 0.5f) * 200f) * Mth.DEG_TO_RAD
                    : RANDOM.nextFloat() * Mth.TWO_PI;
            double dist = 2.5 + RANDOM.nextDouble() * (radius - 2.5);
            double x = player.getX() + Math.cos(yaw) * dist;
            double z = player.getZ() + Math.sin(yaw) * dist;
            Vec3 floor = findFloor(level, x, z, player.getY() + 3, player.getY() - 5);
            if (floor != null) {
                BlockPos at = BlockPos.containing(floor);
                BugKind kind = BugKind.pick(RANDOM, k -> k.cfg().worldEnabled.get() && count(k) < k.cfg().maxWorld.get()
                        && k.cfg().allowedAt(level, at));
                if (kind == null) return;
                BUGS.add(new WorldCrawler(kind, RANDOM.nextFloat(), floor, WorldCrawler.State.CRAWL, RANDOM));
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
                BlockPos at = BlockPos.containing(ceiling.subtract(0, 1, 0));
                BugKind kind = BugKind.pick(RANDOM, k -> k.cfg().worldEnabled.get() && count(k) < k.cfg().maxWorld.get()
                        && k.cfg().allowedAt(level, at), k -> k.cfg().ceilingDropWeight.get());
                if (kind == null) return;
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
        if (!CrawlerConfig.WORLD_BUGS.get() || !kind.cfg().worldEnabled.get()) return;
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
    static List<WorldCrawler> takeNear(Vec3 center, double radius, int max, Predicate<WorldCrawler> filter) {
        List<WorldCrawler> near = new ArrayList<>();
        for (WorldCrawler bug : BUGS) {
            if (bug.state != WorldCrawler.State.DESCEND && bug.pos.distanceTo(center) <= radius && filter.test(bug)) near.add(bug);
        }
        near.sort(Comparator.comparingDouble(b -> b.pos.distanceToSqr(center)));
        if (near.size() > max) near = new ArrayList<>(near.subList(0, max));
        BUGS.removeAll(near);
        return near;
    }

    // ------------------------------------------------------------------ rendering

    static void render(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || (BUGS.isEmpty() && !HeadFlies.hasFlies())) return;

        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 cam = event.getLevelRenderState().cameraRenderState.pos;
        SubmitNodeCollector collector = event.getSubmitNodeCollector();
        PoseStack ps = event.getPoseStack();
        BugRenderer.Sink sink = BugRenderer.world(collector, ps);
        float time = (level.getGameTime() % 24000L) + pt;

        for (WorldCrawler bug : BUGS) {
            Vec3 p = bug.prevPos.lerp(bug.pos, pt);
            if (p.distanceToSqr(cam) > 64 * 64) continue;
            BlockPos lightPos = BlockPos.containing(p.add(WorldCrawler.vec(bug.normal).scale(0.3)));
            int packedLight = LevelRenderer.getLightCoords(level, lightPos);

            if (bug.state == WorldCrawler.State.DESCEND && bug.anchor != null) {
                ps.pushPose();
                double tip = p.y + bug.size * 1.4;
                ps.translate(p.x - cam.x, tip - cam.y, p.z - cam.z);
                float len = (float) Math.max(0, bug.anchor.y - tip);
                collector.submitCustomGeometry(ps, BugModel.layer(),
                        (pose, vc) -> BugModel.run(pose, s -> BugModel.thread(s, vc, len, packedLight)));
                ps.popPose();
            }

            ps.pushPose();
            ps.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
            Quaternionf q = new Quaternionf(bug.prevRot).slerp(bug.rot, pt);
            ps.mulPose(q);
            if (bug.state == WorldCrawler.State.DESCEND) {
                // hang head-down from the thread, slowly turning
                ps.translate(0, bug.size * 0.5, 0);
                ps.mulPose(Axis.YP.rotation(time * 0.02f + bug.sizeT * 6f));
                ps.mulPose(Axis.XP.rotationDegrees(90f));
            }
            ps.scale(bug.size, bug.size, bug.size);
            float moving = Mth.clamp((bug.walkPhase - bug.prevWalkPhase) * 4f, 0f, 1f);
            BugRenderer.draw(ps, sink, bug.kind, Mth.lerp(pt, bug.prevWalkPhase, bug.walkPhase), moving, time, packedLight);
            ps.popPose();
        }

        HeadFlies.render(ps, collector, sink, cam, pt, time, level);
    }
}
