package com.kragnoth.creepycrawlies;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Creepy Crawlies: spiders, silverfish and friends scuttle across inventory screens, fall off you
 * onto the ground when the screen closes, crawl over blocks, walls and ceilings, and flies buzz
 * around your head. Every creature is configurable. Nothing exists on the server; only you see them.
 */
@Mod(value = CreepyCrawlies.MODID, dist = Dist.CLIENT)
public final class CreepyCrawlies {
    public static final String MODID = "creepycrawlies";

    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MODID, "main"));
    public static final KeyMapping TOGGLE_KEY = new KeyMapping("key.creepycrawlies.toggle", InputConstants.UNKNOWN.getValue(), CATEGORY);

    public CreepyCrawlies(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, CrawlerConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);

        modBus.addListener(RegisterKeyMappingsEvent.class, e -> e.register(TOGGLE_KEY));
        modBus.addListener(RegisterPictureInPictureRenderersEvent.class, e -> e.register(BugPipState.class, BugPipRenderer::new));

        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, CreepyCrawlies::onClientTick);
        NeoForge.EVENT_BUS.addListener(SubmitCustomGeometryEvent.class, WorldBugs::render);
        NeoForge.EVENT_BUS.addListener(ScreenEvent.Render.Post.class, ScreenBugs::render);
        NeoForge.EVENT_BUS.addListener(ScreenEvent.MouseButtonPressed.Pre.class, ScreenBugs::onMouseClick);
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> clearAll());
        NeoForge.EVENT_BUS.addListener(RegisterClientCommandsEvent.class, e -> BugCommand.register(e.getDispatcher()));
    }

    static void toggle() {
        Minecraft mc = Minecraft.getInstance();
        Hallucination.userEnabled = !Hallucination.userEnabled;
        if (!Hallucination.userEnabled) clearAll();
        mc.gui.setOverlayMessage(Component.translatable(
                Hallucination.userEnabled ? "message.creepycrawlies.on" : "message.creepycrawlies.off"), false);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        while (TOGGLE_KEY.consumeClick()) toggle();
        if (mc.level == null || mc.player == null) {
            clearAll();
            return;
        }
        Hallucination.tick();
        ScreenBugs.tick(mc);
        if (!mc.isPaused()) {
            WorldBugs.tick(mc);
            HeadFlies.tick(mc);
        }
    }

    static void clearAll() {
        WorldBugs.clear();
        ScreenBugs.clear();
        HeadFlies.clear();
        Hallucination.reset();
    }
}
