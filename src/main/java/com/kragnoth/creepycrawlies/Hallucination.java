package com.kragnoth.creepycrawlies;

import java.time.LocalDate;
import java.time.Month;
import net.minecraft.util.RandomSource;

/** Decides when the bugs are "out": always, or in random episodes. */
public final class Hallucination {
    static boolean userEnabled = true;

    private static final RandomSource RANDOM = RandomSource.create();
    private static boolean episode;
    private static int timer = -1;
    private static int halloweenCheck;
    private static boolean halloween;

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
    }

    private static int between(int a, int b) {
        int lo = Math.min(a, b), hi = Math.max(a, b);
        return lo + RANDOM.nextInt(hi - lo + 1);
    }

    /** True while new bugs should be appearing. */
    public static boolean active() {
        if (!userEnabled || !CrawlerConfig.ENABLED.get()) return false;
        if (halloween && CrawlerConfig.HALLOWEEN_BOOST.get()) return true;
        return CrawlerConfig.MODE.get() == CrawlerConfig.Mode.ALWAYS || episode;
    }

    /** True when the mod should render/simulate anything at all. */
    public static boolean allowed() {
        return userEnabled && CrawlerConfig.ENABLED.get();
    }

    public static int scaled(int count) {
        return halloween && CrawlerConfig.HALLOWEEN_BOOST.get() ? count * 2 : count;
    }

    /** Resets episode timing (on world leave). */
    static void reset() {
        timer = -1;
        episode = false;
    }

    private Hallucination() {}
}
