package com.ferra13671.cometrenderer.minecraft;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.jspecify.annotations.Nullable;

public class CRMMarkRenderState implements GuiElementRenderState {
    private static final ScreenRectangle DUMMY_BOUNDS = new ScreenRectangle(0, 0, 1, 1);

    @Override
    public void buildVertices(VertexConsumer vertexConsumer) {}

    @Override
    public RenderPipeline pipeline() {
        return RenderPipelines.GUI;
    }

    @Override
    public TextureSetup textureSetup() {
        return TextureSetup.noTexture();
    }

    @Override
    public @Nullable ScreenRectangle scissorArea() {
        return null;
    }

    @Override
    public @Nullable ScreenRectangle bounds() {
        return DUMMY_BOUNDS;
    }
}
