package com.kragnoth.creepycrawlies;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A client-only bug that walks on block collision surfaces: floors, walls and ceilings.
 * It is always attached to one face direction ({@link #normal}) and moves in that face's plane.
 * Walking into a wall climbs it; walking off an edge wraps around onto the side face.
 */
public final class WorldCrawler {
    enum State { CRAWL, FALL, DESCEND }

    final BugKind kind;
    final float sizeT;
    final float size;
    final boolean curious;

    State state;
    Vec3 pos, prevPos;
    Vec3 vel = Vec3.ZERO;
    Direction normal = Direction.UP;
    Vec3 heading;
    final Quaternionf rot = new Quaternionf();
    final Quaternionf prevRot = new Quaternionf();
    float walkPhase, prevWalkPhase;
    int pauseTicks;
    int age;
    final int life;
    boolean removed;
    @Nullable Vec3 anchor;   // silk thread anchor while descending
    int dangleTicks;
    float descendSpeed;

    WorldCrawler(BugKind kind, float sizeT, Vec3 pos, State state, RandomSource r) {
        this.kind = kind;
        this.sizeT = sizeT;
        this.size = kind.cfg().worldSize(sizeT);
        this.pos = pos;
        this.prevPos = pos;
        this.state = state;
        this.curious = r.nextInt(100) < CrawlerConfig.CURIOUS_PERCENT.get();
        float a = r.nextFloat() * (float) (Math.PI * 2);
        this.heading = new Vec3(Math.sin(a), 0, Math.cos(a));
        int lo = Math.min(CrawlerConfig.LIFETIME_MIN.get(), CrawlerConfig.LIFETIME_MAX.get());
        int hi = Math.max(CrawlerConfig.LIFETIME_MIN.get(), CrawlerConfig.LIFETIME_MAX.get());
        this.life = 20 * (lo + r.nextInt(hi - lo + 1));
        this.descendSpeed = 0.015f + r.nextFloat() * 0.02f;
        updateRotation(true);
        prevRot.set(rot);
    }

    // ------------------------------------------------------------------ tick

    void tick(Level level, Player player, RandomSource r) {
        prevPos = pos;
        prevRot.set(rot);
        prevWalkPhase = walkPhase;
        age++;
        if (!level.isLoaded(BlockPos.containing(pos))) {
            removed = true;
            return;
        }
        switch (state) {
            case CRAWL -> crawl(level, player, r);
            case FALL -> fall(level, r);
            case DESCEND -> descend(level, r);
        }
        updateRotation(false);
    }

    private void crawl(Level level, Player player, RandomSource r) {
        if (pauseTicks > 0) {
            pauseTicks--;
            if (r.nextFloat() < 0.08f) walkPhase += 0.6f; // twitch
            return;
        }
        if (r.nextFloat() < 0.012f) {
            pauseTicks = 10 + r.nextInt(50);
            return;
        }
        Vec3 n = vec(normal);

        // steering
        boolean scurry = false;
        Vec3 toPlayer = player.position().subtract(pos);
        double dist = toPlayer.length();
        Vec3 desired = null;
        if (dist < CrawlerConfig.SCURRY_DISTANCE.get() && (!curious || player.isSprinting())) {
            desired = toPlayer.scale(-1);
            scurry = true;
        } else if (curious && dist > 1.0 && dist < 9) {
            desired = toPlayer;
        }
        if (desired != null) {
            Vec3 d = tangent(desired, n);
            if (d.lengthSqr() > 1.0E-6) heading = heading.scale(0.86).add(d.normalize().scale(0.14));
        }
        heading = rotateAround(heading, n, (r.nextFloat() - 0.5f) * 0.45f);
        heading = tangentNormalized(heading, n, r);

        BugSettings cfg = kind.cfg();
        boolean climb = CrawlerConfig.CLIMB_WALLS.get() && cfg.climbWalls.get();
        double avg = (cfg.worldMin.get() + cfg.worldMax.get()) * 0.5 * cfg.sizeScale.get();
        double speed = kind.speed * cfg.worldSpeed.get() * Math.sqrt(size / avg) * (scurry ? 2.3 : 1.0);
        walkPhase += (float) (speed / size * kind.stride);

        if (climb && tryClimb(level, n, speed)) return;

        Vec3 next = pos.add(heading.scale(speed));
        if (isSolid(level, next.subtract(n.scale(0.06)))) {
            if (!climb && isSolid(level, next.add(n.scale(0.05)))) {
                heading = heading.scale(-1);
                return;
            }
            pos = next;
            return;
        }
        // lost support: on floors, usually turn back instead of going over the edge
        if (normal == Direction.UP && (!climb || r.nextFloat() < 0.55f)) {
            heading = rotateAround(heading.scale(-1), n, (r.nextFloat() - 0.5f) * 1.2f);
            return;
        }
        if (!climb || !wrapEdge(level, n, speed)) startFall(heading.scale(speed));
    }

    /** Concave corner: a wall right ahead along one tangent axis. Climb onto it. */
    private boolean tryClimb(Level level, Vec3 n, double speed) {
        Direction.Axis best = null;
        double bestC = 0;
        Vec3 bestProbe = null;
        for (Direction.Axis axis : Direction.Axis.values()) {
            if (axis == normal.getAxis()) continue;
            double c = heading.get(axis);
            if (Math.abs(c) < 0.1) continue;
            Vec3 probe = pos.add(unit(axis).scale(Math.signum(c) * (Math.abs(c) * speed + 0.05))).add(n.scale(0.05));
            if (isSolid(level, probe) && Math.abs(c) > Math.abs(bestC)) {
                best = axis;
                bestC = c;
                bestProbe = probe;
            }
        }
        if (best == null) {
            // diagonal corner or a post: just turn
            if (isSolid(level, pos.add(heading.scale(speed + 0.05)).add(n.scale(0.05)))) {
                heading = rotateAround(heading, n, (float) (Math.PI / 2));
                return true;
            }
            return false;
        }
        Direction towardWall = Direction.fromAxisAndDirection(best,
                bestC > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
        AABB wall = aabbAt(level, bestProbe);
        if (wall == null) return false;
        double plane = bestC > 0 ? wall.min(best) - 0.01 : wall.max(best) + 0.01;
        Direction.Axis other = otherAxis(normal.getAxis(), best);
        Vec3 newHeading = n.scale(0.9).add(unit(other).scale(heading.get(other) * 0.6));
        pos = pos.with(best, plane).add(n.scale(0.02));
        normal = towardWall.getOpposite();
        heading = newHeading.normalize();
        return true;
    }

    /** Convex edge: walked off the face. Wrap around onto the side face. */
    private boolean wrapEdge(Level level, Vec3 n, double speed) {
        Direction.Axis best = null;
        double bestC = 0;
        for (Direction.Axis axis : Direction.Axis.values()) {
            if (axis == normal.getAxis()) continue;
            double c = heading.get(axis);
            if (Math.abs(c) < 0.05) continue;
            Vec3 moved = pos.add(unit(axis).scale(c * speed + Math.signum(c) * 0.02));
            if (!isSolid(level, moved.subtract(n.scale(0.06))) && Math.abs(c) > Math.abs(bestC)) {
                best = axis;
                bestC = c;
            }
        }
        if (best == null) {
            heading = heading.scale(-1);
            return true;
        }
        AABB support = aabbAt(level, pos.subtract(n.scale(0.06)));
        if (support == null) return false;
        Direction outward = Direction.fromAxisAndDirection(best,
                bestC > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
        double plane = bestC > 0 ? support.max(best) + 0.01 : support.min(best) - 0.01;
        Vec3 newPos = pos.with(best, plane).subtract(n.scale(0.04));
        Vec3 outVec = vec(outward);
        if (!isSolid(level, newPos.subtract(outVec.scale(0.06)))) return false;
        Direction.Axis other = otherAxis(normal.getAxis(), best);
        Vec3 newHeading = n.scale(-0.9).add(unit(other).scale(heading.get(other) * 0.6));
        pos = newPos;
        normal = outward;
        heading = newHeading.normalize();
        return true;
    }

    void startFall(Vec3 initialVel) {
        state = State.FALL;
        vel = initialVel;
        anchor = null;
    }

    private void fall(Level level, RandomSource r) {
        vel = vel.add(0, -0.035, 0).scale(0.98);
        Vec3 next = pos.add(vel);
        if (isSolid(level, next)) {
            if (vel.y < 0) {
                AABB a = aabbAt(level, next);
                if (a != null && a.maxY - next.y < 0.6) {
                    land(new Vec3(next.x, a.maxY + 0.002, next.z), r);
                    return;
                }
            }
            vel = new Vec3(0, Math.min(vel.y, 0), 0);
            if (isSolid(level, pos.add(vel))) {
                removed = true; // wedged somewhere odd
                return;
            }
            next = pos.add(vel);
        }
        pos = next;
        if (age > life + 400 || pos.y < level.getMinY() - 8) removed = true;
    }

    private void descend(Level level, RandomSource r) {
        if (anchor == null) {
            startFall(Vec3.ZERO);
            return;
        }
        walkPhase += 0.05f;
        if (dangleTicks > 0) {
            dangleTicks--;
            return;
        }
        if (r.nextFloat() < 0.02f) dangleTicks = 20 + r.nextInt(60);
        Vec3 next = pos.add(0, -descendSpeed, 0);
        if (isSolid(level, next.subtract(0, 0.01, 0))) {
            AABB a = aabbAt(level, next.subtract(0, 0.01, 0));
            land(new Vec3(next.x, a != null ? a.maxY + 0.002 : next.y, next.z), r);
            return;
        }
        pos = next;
        if (anchor.y - pos.y > 24) startFall(Vec3.ZERO);
    }

    private void land(Vec3 at, RandomSource r) {
        pos = at;
        state = State.CRAWL;
        normal = Direction.UP;
        anchor = null;
        vel = Vec3.ZERO;
        float a = r.nextFloat() * (float) (Math.PI * 2);
        heading = new Vec3(Math.sin(a), 0, Math.cos(a));
        pauseTicks = 4 + r.nextInt(10);
    }

    // ------------------------------------------------------------------ orientation

    private void updateRotation(boolean snap) {
        Vec3 n = vec(normal);
        Vec3 h = tangent(heading, n);
        if (h.lengthSqr() < 1.0E-6) return;
        h = h.normalize();
        Vec3 right = n.cross(h);
        Matrix3f m = new Matrix3f(
                new Vector3f((float) right.x, (float) right.y, (float) right.z),
                new Vector3f((float) n.x, (float) n.y, (float) n.z),
                new Vector3f((float) h.x, (float) h.y, (float) h.z));
        Quaternionf target = new Quaternionf().setFromNormalized(m);
        if (snap) rot.set(target);
        else rot.slerp(target, 0.45f);
    }

    // ------------------------------------------------------------------ collision helpers

    static boolean isSolid(Level level, Vec3 p) {
        BlockPos bp = BlockPos.containing(p);
        BlockState state = level.getBlockState(bp);
        VoxelShape shape = state.getCollisionShape(level, bp);
        if (shape.isEmpty()) return false;
        if (state.isCollisionShapeFullBlock(level, bp)) return true;
        double lx = p.x - bp.getX(), ly = p.y - bp.getY(), lz = p.z - bp.getZ();
        for (AABB a : shape.toAabbs()) {
            if (a.contains(lx, ly, lz)) return true;
        }
        return false;
    }

    @Nullable
    static AABB aabbAt(Level level, Vec3 p) {
        BlockPos bp = BlockPos.containing(p);
        VoxelShape shape = level.getBlockState(bp).getCollisionShape(level, bp);
        if (shape.isEmpty()) return null;
        double lx = p.x - bp.getX(), ly = p.y - bp.getY(), lz = p.z - bp.getZ();
        for (AABB a : shape.toAabbs()) {
            if (a.contains(lx, ly, lz)) return a.move(bp);
        }
        return null;
    }

    static Vec3 vec(Direction d) {
        return new Vec3(d.getStepX(), d.getStepY(), d.getStepZ());
    }

    static Vec3 unit(Direction.Axis axis) {
        return switch (axis) {
            case X -> new Vec3(1, 0, 0);
            case Y -> new Vec3(0, 1, 0);
            case Z -> new Vec3(0, 0, 1);
        };
    }

    static Direction.Axis otherAxis(Direction.Axis a, Direction.Axis b) {
        for (Direction.Axis axis : Direction.Axis.values()) {
            if (axis != a && axis != b) return axis;
        }
        return Direction.Axis.Y;
    }

    static Vec3 tangent(Vec3 v, Vec3 n) {
        return v.subtract(n.scale(v.dot(n)));
    }

    static Vec3 tangentNormalized(Vec3 v, Vec3 n, RandomSource r) {
        Vec3 t = tangent(v, n);
        if (t.lengthSqr() < 1.0E-6) {
            Direction.Axis a = otherAxis(dominantAxis(n), Direction.Axis.values()[r.nextInt(3)]);
            t = tangent(unit(a), n);
            if (t.lengthSqr() < 1.0E-6) t = tangent(new Vec3(1, 1, 1), n);
        }
        return t.normalize();
    }

    /** Rodrigues rotation of v around unit axis k. */
    static Vec3 rotateAround(Vec3 v, Vec3 k, float angle) {
        double c = Math.cos(angle), s = Math.sin(angle);
        return v.scale(c).add(k.cross(v).scale(s)).add(k.scale(k.dot(v) * (1 - c)));
    }

    private static Direction.Axis dominantAxis(Vec3 v) {
        double ax = Math.abs(v.x), ay = Math.abs(v.y), az = Math.abs(v.z);
        if (ax >= ay && ax >= az) return Direction.Axis.X;
        return ay >= az ? Direction.Axis.Y : Direction.Axis.Z;
    }
}
