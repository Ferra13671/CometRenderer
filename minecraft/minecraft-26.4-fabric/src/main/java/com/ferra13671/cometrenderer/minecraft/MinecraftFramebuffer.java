package com.ferra13671.cometrenderer.minecraft;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import com.ferra13671.cometrenderer.minecraft.mixins.IRenderTarget;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.backend.opengl.FrameBufferAttachment;

import java.awt.*;
import java.util.Collections;
import java.util.List;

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
        return ((IRenderTarget) this.framebuffer).crm$$$getLabel();
    }

    @Override
    public boolean isUseColor() {
        return true;
    }

    @Override
    public boolean isUseDepth() {
        return this.framebuffer.hasDepth();
    }

    @Override
    public boolean isUseStencil() {
        GpuTexture depthTexture = this.framebuffer.getDepthTexture();

        return depthTexture != null && depthTexture.getFormat().hasStencilAspect();
    }

    @Override
    public void resize(int width, int height) {
        this.framebuffer.resize(width, height);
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
        List<FrameBufferAttachment> colorAttachments = this.framebuffer.getColorTexture() != null
                ? Collections.singletonList((FrameBufferAttachment) this.framebuffer.getColorTexture())
                : Collections.emptyList();
        FrameBufferAttachment depthAttachment = this.framebuffer.hasDepth() && this.framebuffer.getDepthTexture() != null
                ? (FrameBufferAttachment) this.framebuffer.getDepthTexture()
                : null;

        CRMController controller = (CRMController) CRM.controller;

        return controller.getFrameBufferCache().getFbo(controller.getDirectStateAccess(), colorAttachments, depthAttachment);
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
        GpuTexture colorTexture = this.framebuffer.getColorTexture();

        return colorTexture != null ? ((FrameBufferAttachment) colorTexture).glId() : -1;
    }

    @Override
    public int getDepthAndStencilTextureId() {
        GpuTexture depthTexture = this.framebuffer.getDepthTexture();

        return this.framebuffer.hasDepth() && depthTexture != null ? ((FrameBufferAttachment) depthTexture).glId() : -1;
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
        if (this.framebuffer.hasDepth()) {
            CometRenderer.getDevice().getDirectStateManager().clearFramebufferDepth(
                    getId(),
                    this.clearDepth
            );
        }
    }

    @Override
    public void clearStencil() {
        if (isUseStencil()) {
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
