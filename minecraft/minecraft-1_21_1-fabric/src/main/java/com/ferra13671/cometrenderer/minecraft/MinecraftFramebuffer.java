package com.ferra13671.cometrenderer.minecraft;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import com.mojang.blaze3d.pipeline.RenderTarget;

public class MinecraftFramebuffer implements Framebuffer {
    private final RenderTarget framebuffer;
    private final RenderColor clearColor;
    private final double clearDepth;
    private final int clearStencil;

    public MinecraftFramebuffer(RenderTarget framebuffer, RenderColor clearColor, double clearDepth, int clearStencil) {
        this.framebuffer = framebuffer;
        this.clearColor = clearColor;
        this.clearDepth = clearDepth;
        this.clearStencil = clearStencil;
    }

    @Override
    public String getName() {
        return "<minecraft framebuffer>";
    }

    @Override
    public boolean isUseColor() {
        return true;
    }

    @Override
    public boolean isUseDepth() {
        return this.framebuffer.useDepth;
    }

    @Override
    public boolean isUseStencil() {
        return isUseDepth();
    }


    @Override
    public void resize(int width, int height) {
        this.framebuffer.resize(width, height, false);
    }

    @Override
    public int getWidth() {
        return this.framebuffer.width;
    }

    @Override
    public int getHeight() {
        return this.framebuffer.height;
    }

    @Override
    public int getId() {
        return this.framebuffer.frameBufferId;
    }

    @Override
    public void bind(boolean setViewport) {
        CometRenderer.getDevice().getPipelineStateManager().setFramebuffer(getId());
        setViewport(setViewport);
    }

    @Override
    public void bindRead() {
        CometRenderer.getDevice().getPipelineStateManager().setReadFramebuffer(getId());
    }

    @Override
    public void bindDraw(boolean setViewport) {
        CometRenderer.getDevice().getPipelineStateManager().setDrawFramebuffer(getId());
        setViewport(setViewport);
    }

    void setViewport(boolean viewport) {
        if (viewport)
            CometRenderer.getDevice().getPipelineStateManager().setViewport(0, 0, getWidth(), getHeight());
    }

    @Override
    public int getColorTextureId() {
        return this.framebuffer.getColorTextureId();
    }

    @Override
    public int getDepthAndStencilTextureId() {
        return this.framebuffer.useDepth ? this.framebuffer.getDepthTextureId() : -1;
    }

    @Override
    public void blit(Framebuffer target, boolean copyDepth, boolean copyStencil) {
        CometRenderer.getDevice().blitFramebuffer(
                getId(), getWidth(), getHeight(),
                target.getId(), target.getWidth(), target.getHeight(),
                copyDepth, copyStencil
        );
    }

    @Override
    public void blit(int targetFramebufferId, int width, int height, boolean copyDepth, boolean copyStencil) {
        CometRenderer.getDevice().blitFramebuffer(
                getId(), getWidth(), getHeight(),
                targetFramebufferId, width, height,
                copyDepth, copyStencil
        );
    }

    @Override
    public void clearColor() {
        CometRenderer.getDevice().getDirectStateManager().clearFramebufferColor(
                getId(),
                this.clearColor.getColor()[0],
                this.clearColor.getColor()[1],
                this.clearColor.getColor()[2],
                this.clearColor.getColor()[3]
        );
    }

    @Override
    public void clearDepth() {
        if (this.framebuffer.useDepth) {
            CometRenderer.getDevice().getDirectStateManager().clearFramebufferDepth(
                    getId(),
                    this.clearDepth
            );
        }
    }

    @Override
    public void clearStencil() {
        if (this.framebuffer.useDepth) {
            CometRenderer.getDevice().getDirectStateManager().clearFramebufferStencil(
                    getId(),
                    this.clearStencil
            );
        }
    }

    @Override
    public void clearAll() {
        CometRenderer.getDevice().getDirectStateManager().clearFramebufferAll(
                getId(),
                this.clearColor.getColor()[0],
                this.clearColor.getColor()[1],
                this.clearColor.getColor()[2],
                this.clearColor.getColor()[3],
                this.clearDepth,
                this.clearStencil
        );
    }

    @Override
    public void close() {
        this.framebuffer.destroyBuffers();
    }
}
