package com.kragnoth.creepycrawlies;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/** Client command /crawlies for trying out your config: spawn a type, clear everything, toggle. */
public final class BugCommand {
    private BugCommand() {}

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("crawlies")
                .then(Commands.literal("spawn")
                        .then(Commands.argument("type", StringArgumentType.word())
                                .suggests((c, b) -> {
                                    for (BugKind k : BugKind.values()) if (k.isInstalled()) b.suggest(k.id);
                                    return b.buildFuture();
                                })
                                .executes(c -> spawn(c.getSource(), StringArgumentType.getString(c, "type"), 1))
                                .then(Commands.argument("count", IntegerArgumentType.integer(1, 50))
                                        .executes(c -> spawn(c.getSource(), StringArgumentType.getString(c, "type"),
                                                IntegerArgumentType.getInteger(c, "count"))))))
                .then(Commands.literal("clear").executes(c -> {
                    CreepyCrawlies.clearAll();
                    c.getSource().sendSuccess(() -> Component.translatable("message.creepycrawlies.cleared"), false);
                    return 1;
                }))
                .then(Commands.literal("toggle").executes(c -> {
                    CreepyCrawlies.toggle();
                    return 1;
                })));
    }

    private static int spawn(CommandSourceStack src, String id, int count) {
        BugKind kind = BugKind.byId(id);
        Minecraft mc = Minecraft.getInstance();
        if (kind == null || !kind.isInstalled() || mc.level == null || mc.player == null) {
            src.sendFailure(Component.translatable("message.creepycrawlies.unknown", id));
            return 0;
        }
        int made = 0;
        for (int i = 0; i < count; i++) {
            boolean ok = mc.screen != null ? ScreenBugs.spawnOnCurrent(mc, kind) : WorldBugs.spawnNear(mc.level, mc.player, kind);
            if (ok) made++;
        }
        int n = made;
        src.sendSuccess(() -> Component.translatable("message.creepycrawlies.spawned", n), false);
        return made;
    }
}
