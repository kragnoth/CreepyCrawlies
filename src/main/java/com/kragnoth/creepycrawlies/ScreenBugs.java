package com.kragnoth.creepycrawlies;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.jspecify.annotations.Nullable;

/**
 * Bugs crawling over screens. Positions are in GUI-scaled pixels. When a screen opens, nearby
 * world bugs climb up into it; when it closes, every screen bug falls off you onto the ground.
 */
public final class ScreenBugs {
    private static final List<ScreenBug> BUGS = new ArrayList<>();
    private static final List<Splat> SPLATS = new ArrayList<>();
    private static final RandomSource RANDOM = RandomSource.create();
    @Nullable private static Screen boundScreen;
    private static int soundCooldown;

    private static final class ScreenBug {
        final BugKind kind;
        final BugSettings cfg;
        final float sizeT, size;
        float x, y, prevX, prevY;
        float angle, prevAngle;      // 0 = up the screen, clockwise positive
        float phase, prevPhase;
        int delay, pause, hitsLeft;
        boolean entering = true;
        float targetX = Float.NaN, targetY = Float.NaN;

        ScreenBug(BugKind kind, float sizeT, float x, float y, float angle, int delay) {
            this.kind = kind;
            this.cfg = kind.cfg();
            this.sizeT = sizeT;
            this.size = cfg.screenSize(sizeT);
            this.x = prevX = x;
            this.y = prevY = y;
            this.angle = prevAngle = angle;
            this.delay = delay;
            this.hitsLeft = cfg.squishHits.get();
        }
    }

    private record Splat(float x, float y, float size, int rgb, float rot, int[] age) {}

    private ScreenBugs() {}

    static void clear() {
        BUGS.clear();
        SPLATS.clear();
        boundScreen = null;
    }

    private static boolean inScope(@Nullable Screen screen) {
        if (screen == null) return false;
        return switch (CrawlerConfig.SCREEN_SCOPE.get()) {
            case CONTAINERS -> screen instanceof AbstractContainerScreen<?>;
            case PLAYER_INVENTORY -> screen instanceof InventoryScreen;
            case ALL -> true;
        };
    }

    private static float volume(BugKind kind, float base) {
        return (float) (base * CrawlerConfig.SOUND_VOLUME.get() * kind.cfg().soundVolume.get());
    }

    // ------------------------------------------------------------------ tick

    static void tick(Minecraft mc) {
        Screen screen = mc.screen;
        if (!inScope(screen) || !Hallucination.allowed() || !CrawlerConfig.SCREEN_BUGS.get()) {
            if (!BUGS.isEmpty() && mc.player != null && Hallucination.allowed() && CrawlerConfig.DROP_ON_CLOSE.get()) {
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

        int splatTicks = CrawlerConfig.SPLAT_SECONDS.get() * 20;
        for (Iterator<Splat> it = SPLATS.iterator(); it.hasNext(); ) {
            if (++it.next().age()[0] > splatTicks) it.remove();
        }

        double mx = mc.mouseHandler.xpos() * screen.width / mc.getWindow().getScreenWidth();
        double my = mc.mouseHandler.ypos() * screen.height / mc.getWindow().getScreenHeight();
        BugKind movingKind = null;
        for (ScreenBug b : BUGS) {
            b.prevX = b.x;
            b.prevY = b.y;
            b.prevAngle = b.angle;
            b.prevPhase = b.phase;
            if (b.delay > 0) {
                b.delay--;
                continue;
            }
            if (update(b, screen, (float) mx, (float) my)) movingKind = b.kind;
        }

        if (movingKind != null && CrawlerConfig.SOUNDS.get() && --soundCooldown <= 0) {
            soundCooldown = 8 + RANDOM.nextInt(20);
            float v = volume(movingKind, 0.12f);
            if (v > 0.001f) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.SPIDER_STEP, 1.8f + RANDOM.nextFloat() * 0.4f, v));
        }
    }

    private static int count(BugKind kind) {
        int n = 0;
        for (ScreenBug b : BUGS) if (b.kind == kind) n++;
        return n;
    }

    private static void pullIntoScreen(Minecraft mc, Screen screen) {
        if (mc.player == null) return;
        int max = Hallucination.scaled(CrawlerConfig.MAX_SCREEN_BUGS.get());
        List<WorldCrawler> near = WorldBugs.takeNear(mc.player.position(), 6.0, max, w -> w.kind.cfg().screenEnabled.get());
        int i = 0;
        for (WorldCrawler w : near) {
            float dist = (float) w.pos.distanceTo(mc.player.position());
            BUGS.add(enterFromBottom(screen, w.kind, w.sizeT, (int) (dist * 6) + i * 4 + RANDOM.nextInt(10)));
            i++;
        }
        // a couple were already on you
        if (Hallucination.active() && BUGS.size() < max && RANDOM.nextFloat() < 0.65f) {
            int extra = Math.min(max - BUGS.size(), 1 + RANDOM.nextInt(3));
            for (int e = 0; e < extra; e++) spawn(screen, null, 20 + RANDOM.nextInt(80));
        }
    }

    /** Adds one bug (a random enabled kind when {@code kind} is null). Used by the command too. */
    static boolean spawn(Screen screen, @Nullable BugKind kind, int delay) {
        BugKind k = kind != null ? kind
                : BugKind.pick(RANDOM, c -> c.cfg().screenEnabled.get() && count(c) < c.cfg().maxScreen.get());
        if (k == null) return false;
        BUGS.add(enterFromBottom(screen, k, RANDOM.nextFloat(), delay));
        return true;
    }

    static boolean spawnOnCurrent(Minecraft mc, BugKind kind) {
        if (boundScreen == null || mc.screen != boundScreen) return false;
        return spawn(boundScreen, kind, 0);
    }

    private static ScreenBug enterFromBottom(Screen screen, BugKind kind, float sizeT, int delay) {
        float x = screen.width * (0.15f + RANDOM.nextFloat() * 0.7f);
        float y = screen.height + 14f;
        return new ScreenBug(kind, sizeT, x, y, (RANDOM.nextFloat() - 0.5f) * 0.8f, delay);
    }

    /** @return true if the bug moved */
    private static boolean update(ScreenBug b, Screen screen, float mx, float my) {
        float w = screen.width, h = screen.height;
        float dx = b.x - mx, dy = b.y - my;
        float mouseDist = Mth.sqrt(dx * dx + dy * dy);
        boolean flee = b.cfg.fleesCursor.get() && mouseDist < b.cfg.fleeRadius.get() + b.size;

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

        Float desired = null;
        if (flee) {
            desired = headingTo(dx, dy);
            b.targetX = Float.NaN;
        } else if (b.entering) {
            if (b.y < h - 12f) b.entering = false;
            desired = 0f;
        } else {
            if (Float.isNaN(b.targetX) && b.cfg.visitsItems.get() && RANDOM.nextFloat() < 0.012f) pickSlotTarget(b, screen);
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

        float speed = (0.9f + b.size * 0.08f) * b.kind.screenPace * b.cfg.screenSpeed.get().floatValue() * (flee ? 3.2f : 1f);
        b.x += Mth.sin(b.angle) * speed;
        b.y -= Mth.cos(b.angle) * speed;
        b.phase += speed / b.size * b.kind.stride * 1.6f;
        return true;
    }

    private static void pickSlotTarget(ScreenBug b, Screen screen) {
        if (!(screen instanceof AbstractContainerScreen<?> cs)) return;
        List<Slot> slots = cs.getMenu().slots;
        if (slots.isEmpty()) return;
        for (int tries = 0; tries < 8; tries++) {
            Slot s = slots.get(RANDOM.nextInt(slots.size()));
            if (s.hasItem() || tries > 5) {
                b.targetX = cs.getLeftPos() + s.x + 8;
                b.targetY = cs.getTopPos() + s.y + 8;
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

    static int size() {
        return BUGS.size();
    }

    // ------------------------------------------------------------------ squishing

    static void onMouseClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getMouseButtonEvent().button() != 0 || !CrawlerConfig.SQUISHABLE.get() || BUGS.isEmpty()) return;
        if (event.getScreen() != boundScreen) return;
        float mx = (float) event.getMouseX(), my = (float) event.getMouseY();
        ScreenBug hit = null;
        float best = Float.MAX_VALUE;
        for (ScreenBug b : BUGS) {
            if (b.delay > 0 || !b.cfg.squishable.get()) continue;
            float dx = b.x - mx, dy = b.y - my, d = dx * dx + dy * dy;
            float r = b.size * 0.75f + 2f;
            if (d < r * r && d < best) {
                best = d;
                hit = b;
            }
        }
        if (hit == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (--hit.hitsLeft > 0) {
            // a tough one: it flinches and bolts
            hit.pause = 0;
            hit.angle += Mth.PI * (0.5f + RANDOM.nextFloat());
            playSquish(mc, hit.kind, SoundEvents.SPIDER_HURT, 1.6f, 0.2f);
            event.setCanceled(true);
            return;
        }
        BUGS.remove(hit);
        SPLATS.add(new Splat(hit.x, hit.y, hit.size, hit.cfg.splatRgb(), RANDOM.nextFloat() * Mth.TWO_PI, new int[1]));
        if (CrawlerConfig.SOUNDS.get()) {
            playSquish(mc, hit.kind, SoundEvents.SLIME_SQUISH_SMALL, 1.3f + RANDOM.nextFloat() * 0.3f, 0.6f);
            playSquish(mc, hit.kind, SoundEvents.SPIDER_HURT, 2.0f, 0.15f);
        }
        event.setCanceled(true);
    }

    private static void playSquish(Minecraft mc, BugKind kind, SoundEvent ev, float pitch, float vol) {
        float v = volume(kind, vol);
        if (CrawlerConfig.SOUNDS.get() && v > 0.001f) mc.getSoundManager().play(SimpleSoundInstance.forUI(ev, pitch, v));
    }

    // ------------------------------------------------------------------ rendering

    static void render(ScreenEvent.Render.Post event) {
        if (BUGS.isEmpty() && SPLATS.isEmpty()) return;
        if (event.getScreen() != boundScreen) return;
        GuiGraphicsExtractor g = event.getGuiGraphics();
        float pt = event.getPartialTick();
        Minecraft mc = Minecraft.getInstance();
        float time = (mc.level != null ? mc.level.getGameTime() : 0) + pt;
        float fade = CrawlerConfig.SPLAT_SECONDS.get() * 20f;

        for (Splat s : SPLATS) {
            float life = s.age()[0];
            float alpha = 0.85f * (1f - Math.max(0f, life - fade * 0.6f) / (fade * 0.4f));
            if (alpha <= 0f) continue;
            int argb = ((int) (alpha * 255f) << 24) | s.rgb();
            int soft = ((int) (alpha * 0.9f * 255f) << 24) | s.rgb();
            float r = s.size() * 0.55f;
            g.pose().pushMatrix();
            g.pose().translate(s.x(), s.y());
            g.pose().rotate(s.rot());
            g.fill(Math.round(-r), Math.round(-r * 0.7f), Math.round(r), Math.round(r * 0.7f), argb);
            g.fill(Math.round(-r * 0.6f), Math.round(-r * 1.1f), Math.round(r * 0.5f), Math.round(r), argb);
            g.fill(Math.round(r * 0.7f), Math.round(-r * 0.2f), Math.round(r * 1.3f), Math.round(r * 0.15f) + 1, soft);
            g.fill(Math.round(-r * 1.25f), Math.round(r * 0.3f), Math.round(-r * 0.8f), Math.round(r * 0.6f) + 1, soft);
            g.pose().popMatrix();
        }

        for (ScreenBug b : BUGS) {
            if (b.delay > 0) continue;
            float x = Mth.lerp(pt, b.prevX, b.x), y = Mth.lerp(pt, b.prevY, b.y);
            float angle = b.prevAngle + Mth.wrapDegrees((b.angle - b.prevAngle) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD * pt;
            // soft shadow, nudged down-right
            g.pose().pushMatrix();
            g.pose().translate(x + 1.5f, y + 1.5f);
            g.pose().rotate(angle);
            int hw = Math.max(1, Math.round(b.size * 0.45f)), hh = Math.max(1, Math.round(b.size * 0.7f));
            g.fill(-hw, -hh, hw, hh, 0x38000000);
            g.pose().popMatrix();

            float moving = Mth.clamp((b.phase - b.prevPhase) * 4f, 0f, 1f);
            g.submitPictureInPictureRenderState(BugPipState.of(b.kind, Mth.lerp(pt, b.prevPhase, b.phase), moving, time,
                    b.size, angle, x, y));
        }
    }
}
