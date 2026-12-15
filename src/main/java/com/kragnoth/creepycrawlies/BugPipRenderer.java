package com.kragnoth.creepycrawlies;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.LightCoordsUtil;

/** Renders a {@link BugPipState} into the GUI. Registered through NeoForge's RegisterPictureInPictureRenderersEvent. */
public final class BugPipRenderer extends PictureInPictureRenderer<BugPipState> {
    public BugPipRenderer(MultiBufferSource.BufferSource buffers) {
        super(buffers);
    }

    @Override
    protected void renderToTexture(BugPipState state, PoseStack ps) {
        Minecraft.getInstance().gameRenderer.getLighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
        // In this frame the viewer is on the -Z side and Y points down the screen. Bug space has +Y off
        // the surface and +Z forward, so: spin to the bug's heading, flip so forward points up the
        // screen, and tip the bug's back toward the viewer.
        ps.mulPose(Axis.ZP.rotation(state.angle()));
        ps.mulPose(Axis.ZP.rotationDegrees(180f));
        ps.mulPose(Axis.XP.rotationDegrees(-90f));
        ps.scale(state.size(), state.size(), state.size());
        BugRenderer.draw(ps, BugRenderer.immediate(bufferSource, ps), state.kind(), state.walkPhase(), state.moving(),
                state.time(), LightCoordsUtil.FULL_BRIGHT);
    }

    @Override
    public Class<BugPipState> getRenderStateClass() {
        return BugPipState.class;
    }

    @Override
    protected String getTextureLabel() {
        return "Creepy Crawly";
    }
}
