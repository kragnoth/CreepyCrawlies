package com.kragnoth.creepycrawlies;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.jspecify.annotations.Nullable;

/** One bug on a screen, drawn as a small 3D picture-in-picture. Equal states may reuse a renderer. */
public record BugPipState(BugKind kind, float walkPhase, float moving, float time, float size, float angle,
                          int x0, int y0, int x1, int y1, ScreenRectangle bounds) implements PictureInPictureRenderState {

    public static BugPipState of(BugKind kind, float walkPhase, float moving, float time, float size, float angle,
                                 float cx, float cy) {
        int half = (int) Math.ceil(size * 1.7f) + 2;
        int x = Math.round(cx), y = Math.round(cy);
        int ax = x - half, ay = y - half, bx = x + half, by = y + half;
        return new BugPipState(kind, walkPhase, moving, time, size, angle, ax, ay, bx, by,
                PictureInPictureRenderState.getBounds(ax, ay, bx, by, null));
    }

    @Override
    public float scale() {
        return 1.0f;
    }

    @Override
    public @Nullable ScreenRectangle scissorArea() {
        return null;
    }
}
