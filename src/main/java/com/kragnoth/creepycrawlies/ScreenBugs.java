package com.kragnoth.creepycrawlies;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import com.mojang.blaze3d.platform.Lighting;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Bugs crawling over inventory (container) screens. Positions are in GUI-scaled pixels.
 * When a container screen opens, nearby world bugs climb up into it; when it closes, every
 * screen bug falls off you onto the ground.
 */
public final class ScreenBugs {
    private static final List<ScreenBug> BUGS = new ArrayList<>();
    private static final List<Splat> SPLATS = new ArrayList<>();
    private static final RandomSource RANDOM = RandomSource.create();
    private static final float Z = 460f;
    @Nullable private static Screen boundScreen;
    private static int soundCooldown;

    private static final class ScreenBug {
        final BugKind kind;
        final float sizeT, size;
        float x, y, prevX, prevY;
        float angle, prevAngle;      // 0 = up the screen, clockwise positive
        float phase, prevPhase;
        int delay, pause;
        boolean entering = true;
        float targetX = Float.NaN, targetY = Float.NaN;

        ScreenBug(BugKind kind, float sizeT, float x, float y, float angle, int delay) {
            this.kind = kind;
            this.sizeT = sizeT;
            this.size = kind.screenSize(sizeT);
            this.x = prevX = x;
            this.y = prevY = y;
            this.angle = prevAngle = angle;
            this.delay = delay;
        }
    }

    private record Splat(float x, float y, float size, int color, float rot, int[] age) {}

    private ScreenBugs() {}

    static void clear() {
        BUGS.clear();
        SPLATS.clear();
        boundScreen = null;
    }

    // ------------------------------------------------------------------ tick

    static void tick(Minecraft mc) {
        Screen screen = mc.screen;
        boolean container = screen instanceof AbstractContainerScreen<?>;
        if (!container || !Hallucination.allowed() || !CrawlerConfig.SCREEN_BUGS.get()) {
            if (!BUGS.isEmpty() && mc.player != null && Hallucination.allowed()) {
                for (ScreenBug b : BUGS) WorldBugs.dropFromPlayer(mc.player, b.kind, b.sizeT);
            }
            BUGS.clear();
            SPLATS.clear();
            boundScreen = null;
            return;
        }
        if (screen != boundScreen) {
            boundScreen = screen;
            if (BUGS.isEmpty()) pullIntoScreen(mc, screen);
        }

        for (Iterator<Splat> it = SPLATS.iterator(); it.hasNext(); ) {
            Splat s = it.next();
            if (++s.age()[0] > 200) it.remove();
        }

        double mx = mc.mouseHandler.xpos() * screen.width / mc.getWindow().getScreenWidth();
        double my = mc.mouseHandler.ypos() * screen.height / mc.getWindow().getScreenHeight();
        boolean anyMoving = false;
        for (ScreenBug b : BUGS) {
            b.prevX = b.x;
            b.prevY = b.y;
            b.prevAngle = b.angle;
            b.prevPhase = b.phase;
            if (b.delay > 0) {
                b.delay--;
                continue;
            }
            anyMoving |= update(b, (AbstractContainerScreen<?>) screen, (float) mx, (float) my);
        }

        if (anyMoving && CrawlerConfig.SOUNDS.get() && --soundCooldown <= 0) {
            soundCooldown = 8 + RANDOM.nextInt(20);
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.SPIDER_STEP, 1.8f + RANDOM.nextFloat() * 0.4f, 0.12f));
        }
    }

    private static void pullIntoScreen(Minecraft mc, Screen screen) {
        if (mc.player == null) return;
        int max = Hallucination.scaled(CrawlerConfig.MAX_SCREEN_BUGS.get());
        List<WorldCrawler> near = WorldBugs.takeNear(mc.player.position(), 6.0, max);
        int i = 0;
        for (WorldCrawler w : near) {
            float dist = (float) w.pos.distanceTo(mc.player.position());
            BUGS.add(enterFromBottom(screen, w.kind, w.sizeT, (int) (dist * 6) + i * 4 + RANDOM.nextInt(10)));
            i++;
        }
        // a couple were already on you
        if (Hallucination.active() && BUGS.size() < max && RANDOM.nextFloat() < 0.65f) {
            int extra = Math.min(max - BUGS.size(), 1 + RANDOM.nextInt(3));
            for (int e = 0; e < extra; e++) {
                BUGS.add(enterFromBottom(screen, BugKind.random(RANDOM), RANDOM.nextFloat(), 20 + RANDOM.nextInt(80)));
            }
        }
    }

    private static ScreenBug enterFromBottom(Screen screen, BugKind kind, float sizeT, int delay) {
        float x = screen.width * (0.15f + RANDOM.nextFloat() * 0.7f);
        float y = screen.height + 14f;
        return new ScreenBug(kind, sizeT, x, y, (RANDOM.nextFloat() - 0.5f) * 0.8f, delay);
    }

    /** @return true if the bug moved */
    private static boolean update(ScreenBug b, AbstractContainerScreen<?> screen, float mx, float my) {
        float w = screen.width, h = screen.height;
        float dx = b.x - mx, dy = b.y - my;
        float mouseDist = Mth.sqrt(dx * dx + dy * dy);
        boolean flee = mouseDist < 26f + b.size;

        if (b.pause > 0 && !flee) {
            b.pause--;
            if (RANDOM.nextFloat() < 0.06f) b.angle += (RANDOM.nextFloat() - 0.5f) * 0.6f; // twitch
            return false;
        }
        b.pause = 0;
        if (!flee && !b.entering && RANDOM.nextFloat() < 0.008f) {
            b.pause = 15 + RANDOM.nextInt(60);
            return false;
        }

        // choose where to go
        Float desired = null;
        if (flee) {
            desired = headingTo(dx, dy);
            b.targetX = Float.NaN;
        } else if (b.entering) {
            if (b.y < h - 12f) b.entering = false;
            desired = 0f;
        } else {
            if (Float.isNaN(b.targetX) && RANDOM.nextFloat() < 0.012f) pickSlotTarget(b, screen);
            if (!Float.isNaN(b.targetX)) {
                float tx = b.targetX - b.x, ty = b.targetY - b.y;
                if (tx * tx + ty * ty < 9f) {
                    b.targetX = Float.NaN;
                    b.pause = 30 + RANDOM.nextInt(90);
                    return false;
                }
                desired = headingTo(tx, ty);
            }
            float m = 6f;
            if (b.x < m || b.x > w - m || b.y < m || b.y > h - m) desired = headingTo(w / 2 - b.x, h / 2 - b.y);
        }

        b.angle += (float) RANDOM.nextGaussian() * 0.16f;
        if (desired != null) b.angle = approachAngle(b.angle, desired, flee ? 0.45f : 0.18f);

        float speed = (0.9f + b.size * 0.08f) * (b.kind.isSpider() ? 1f : 1.5f) * (flee ? 3.2f : 1f);
        b.x += Mth.sin(b.angle) * speed;
        b.y -= Mth.cos(b.angle) * speed;
        b.phase += speed / b.size * b.kind.stride * 1.6f;
        return true;
    }

    private static void pickSlotTarget(ScreenBug b, AbstractContainerScreen<?> screen) {
        List<Slot> slots = screen.getMenu().slots;
        if (slots.isEmpty()) return;
        for (int tries = 0; tries < 8; tries++) {
            Slot s = slots.get(RANDOM.nextInt(slots.size()));
            if (s.hasItem() || tries > 5) {
                b.targetX = screen.getGuiLeft() + s.x + 8;
                b.targetY = screen.getGuiTop() + s.y + 8;
                return;
            }
        }
    }

    private static float headingTo(float dx, float dy) {
        return (float) Math.atan2(dx, -dy);
    }

    private static float approachAngle(float current, float target, float rate) {
        float diff = Mth.wrapDegrees((target - current) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
        return current + diff * rate;
    }

    // ------------------------------------------------------------------ squishing

    static void onMouseClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getButton() != 0 || !CrawlerConfig.SQUISHABLE.get() || BUGS.isEmpty()) return;
        float mx = (float) event.getMouseX(), my = (float) event.getMouseY();
        ScreenBug hit = null;
        float best = Float.MAX_VALUE;
        for (ScreenBug b : BUGS) {
            if (b.delay > 0) continue;
            float dx = b.x - mx, dy = b.y - my, d = dx * dx + dy * dy;
            float r = b.size * 0.75f + 2f;
            if (d < r * r && d < best) {
                best = d;
                hit = b;
            }
        }
        if (hit == null) return;
        BUGS.remove(hit);
        int color = hit.kind.splat;
        SPLATS.add(new Splat(hit.x, hit.y, hit.size, color, RANDOM.nextFloat() * Mth.TWO_PI, new int[1]));
        if (CrawlerConfig.SOUNDS.get()) {
            Minecraft mc = Minecraft.getInstance();
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.SLIME_SQUISH_SMALL, 1.3f + RANDOM.nextFloat() * 0.3f, 0.6f));
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.SPIDER_HURT, 2.0f, 0.15f));
        }
        event.setCanceled(true);
    }

    // ------------------------------------------------------------------ rendering

    static void render(ScreenEvent.Render.Post event) {
        if (BUGS.isEmpty() && SPLATS.isEmpty()) return;
        if (event.getScreen() != boundScreen) return;
        GuiGraphics g = event.getGuiGraphics();
        float pt = event.getPartialTick();
        float time = (Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getGameTime() : 0) + pt;

        MultiBufferSource.BufferSource buffers = g.bufferSource();
        PoseStack ps = g.pose();
        VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());

        for (Splat s : SPLATS) {
            float alpha = 0.85f * (1f - Math.max(0, s.age()[0] - 120) / 80f);
            ps.pushPose();
            ps.translate(s.x(), s.y(), Z - 2f);
            ps.mulPose(Axis.ZP.rotation(s.rot()));
            ps.mulPose(Axis.XP.rotationDegrees(90f));
            float r = s.size() * 0.55f;
            BugModel.flat(ps, vc, -r, -r * 0.7f, r, r * 0.7f, 0f, s.color(), alpha);
            BugModel.flat(ps, vc, -r * 0.6f, -r * 1.1f, r * 0.5f, r * 1.0f, 0.1f, s.color(), alpha);
            BugModel.flat(ps, vc, r * 0.7f, -r * 0.2f, r * 1.3f, r * 0.15f, 0.1f, s.color(), alpha * 0.9f);
            BugModel.flat(ps, vc, -r * 1.25f, r * 0.3f, -r * 0.8f, r * 0.6f, 0.1f, s.color(), alpha * 0.9f);
            ps.popPose();
        }

        buffers.endLastBatch();
        Lighting.setupForEntityInInventory();
        for (ScreenBug b : BUGS) {
            if (b.delay > 0) continue;
            float x = Mth.lerp(pt, b.prevX, b.x), y = Mth.lerp(pt, b.prevY, b.y);
            float angle = b.prevAngle + Mth.wrapDegrees((b.angle - b.prevAngle) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD * pt;
            ps.pushPose();
            ps.translate(x, y, Z);
            ps.mulPose(Axis.ZP.rotation(angle));
            ps.mulPose(Axis.XP.rotationDegrees(90f)); // model up -> toward the viewer, forward -> up the screen
            ps.scale(b.size, b.size, b.size);
            // soft shadow, nudged down-right
            ps.pushPose();
            ps.translate(0.12f, -0.02f, -0.12f);
            BugModel.flat(ps, buffers.getBuffer(RenderType.debugQuads()), -0.45f, -0.95f, 0.45f, 0.55f, 0f, 0x000000, 0.22f);
            ps.popPose();
            float moving = Mth.clamp((b.phase - b.prevPhase) * 4f, 0f, 1f);
            BugRenderer.draw(ps, buffers, b.kind, Mth.lerp(pt, b.prevPhase, b.phase), moving, time, LightTexture.FULL_BRIGHT);
            ps.popPose();
        }
        buffers.endLastBatch();
        Lighting.setupFor3DItems();
    }
}
