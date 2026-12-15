package com.kragnoth.creepycrawlies;

import java.time.LocalDate;
import java.time.Month;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

/** Decides when the bugs are "out": always, in random episodes, or when a condition holds. */
public final class Hallucination {
    static boolean userEnabled = true;

    private static final RandomSource RANDOM = RandomSource.create();
    private static boolean episode;
    private static int timer = -1;
    private static int halloweenCheck;
    private static boolean halloween;
    private static int conditionCheck;
    private static boolean condition;

    static void tick() {
        if (--halloweenCheck <= 0) {
            LocalDate d = LocalDate.now();
            halloween = d.getMonth() == Month.OCTOBER && d.getDayOfMonth() == 31;
            halloweenCheck = 20 * 60;
        }
        if (timer < 0) {
            episode = false;
            timer = CrawlerConfig.FIRST_EPISODE_DELAY.get() * 20;
        }
        if (--timer <= 0) {
            episode = !episode;
            timer = episode
                    ? between(CrawlerConfig.EPISODE_LENGTH_MIN.get(), CrawlerConfig.EPISODE_LENGTH_MAX.get()) * 20
                    : between(CrawlerConfig.EPISODE_GAP_MIN.get(), CrawlerConfig.EPISODE_GAP_MAX.get()) * 20;
        }
        if (--conditionCheck <= 0) {
            conditionCheck = 10;
            condition = checkCondition();
        }
    }

    private static boolean checkCondition() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return false;
        BlockPos pos = player.blockPosition();
        return switch (CrawlerConfig.MODE.get()) {
            case DARKNESS -> player.level().getMaxLocalRawBrightness(pos) <= CrawlerConfig.DARKNESS_LIGHT.get();
            case UNDERGROUND -> !player.level().canSeeSky(pos) && pos.getY() <= CrawlerConfig.UNDERGROUND_MAX_Y.get();
            case LOW_HEALTH -> player.getHealth() / player.getMaxHealth() * 100f <= CrawlerConfig.LOW_HEALTH_PERCENT.get();
            default -> true;
        };
    }

    private static int between(int a, int b) {
        int lo = Math.min(a, b), hi = Math.max(a, b);
        return lo + RANDOM.nextInt(hi - lo + 1);
    }

    /** True while new bugs should be appearing. */
    public static boolean active() {
        if (!allowed()) return false;
        if (halloween && CrawlerConfig.HALLOWEEN_BOOST.get()) return true;
        return switch (CrawlerConfig.MODE.get()) {
            case ALWAYS -> true;
            case EPISODES -> episode;
            default -> condition;
        };
    }

    /** True when the mod should render/simulate anything at all. */
    public static boolean allowed() {
        return userEnabled && CrawlerConfig.ENABLED.get();
    }

    /** A configured count after the intensity and Halloween multipliers. */
    public static int scaled(int count) {
        double f = CrawlerConfig.INTENSITY.get();
        if (halloween && CrawlerConfig.HALLOWEEN_BOOST.get()) f *= CrawlerConfig.HALLOWEEN_MULTIPLIER.get();
        return (int) Math.round(count * f);
    }

    /** Resets episode timing (on world leave). */
    static void reset() {
        timer = -1;
        episode = false;
        conditionCheck = 0;
    }

    private Hallucination() {}
}
