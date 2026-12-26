package com.ferra13671.cometrenderer.minecraft;

import com.ferra13671.cometrenderer.device.state.UncachedPipelineStateManager;
import com.ferra13671.cometrenderer.minecraft.mixins.IGlCommandEncoder;
import com.ferra13671.cometrenderer.minecraft.mixins.IGlStateManager;
import com.ferra13671.cometrenderer.utils.CompareFunction;
import com.ferra13671.cometrenderer.utils.blend.DstFactor;
import com.ferra13671.cometrenderer.utils.blend.SrcFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.backend.api.CommandEncoderBackend;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import com.mojang.renderpearl.frontend.FrontendCommandEncoder;
import org.lwjgl.opengl.*;

public class CRMPipelineStateManager extends UncachedPipelineStateManager {

    private final GlStateManager stateManager;

    public CRMPipelineStateManager(GlStateManager stateManager) {
        this.stateManager = stateManager;
    }

    @Override
    public void setCullFace(boolean cullFace) {
        if (cullFace)
            this.stateManager._enableCull();
        else
            this.stateManager._disableCull();
    }

    @Override
    public void setBlend(boolean blend) {
        if (blend)
            this.stateManager._enableBlend(0);
        else
            this.stateManager._disableBlend(0);
    }

    @Override
    public void setBlendFunc(SrcFactor srcColor, DstFactor dstColor, SrcFactor srcAlpha, DstFactor dstAlpha) {
        this.stateManager._blendFuncSeparate(srcColor.glId, dstColor.glId, srcAlpha.glId, dstAlpha.glId);
    }

    @Override
    public void setScissor(boolean scissor) {
        if (scissor)
            this.stateManager._enableScissorTest();
        else
            this.stateManager._disableScissorTest();
    }

    @Override
    public void scissorBox(int x, int y, int width, int height) {
        GL11.glScissor(x, y, width, height);
    }

    @Override
    public void setColorMask(boolean red, boolean green, boolean blue, boolean alpha) {
        int mask = 0;

        if (red)   mask |= 1;
        if (green) mask |= 2;
        if (blue)  mask |= 4;
        if (alpha) mask |= 8;

        this.stateManager._colorMask(mask);
    }

    @Override
    public void setDepthTest(boolean depthTest) {
        if (depthTest)
            this.stateManager._enableDepthTest();
        else
            this.stateManager._disableDepthTest();
    }

    @Override
    public void setDepthFunc(CompareFunction func) {
        this.stateManager._depthFunc(func.glId);
    }

    @Override
    public void setDepthMask(boolean depthMask) {
        this.stateManager._depthMask(depthMask);
    }

    @Override
    public void setProgram(int programId) {
        CommandEncoderBackend enc = ((FrontendCommandEncoder) RenderSystem.getDevice().createCommandEncoder()).backend();
        if (enc instanceof IGlCommandEncoder glEnc) {
            glEnc.crm$$$setLastPipeline(null);
        }
        GL20.glUseProgram(programId);
    }

    @Override
    public void setFramebuffer(int framebufferId) {
        this.stateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebufferId);
    }

    @Override
    public void setReadFramebuffer(int framebufferId) {
        this.stateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, framebufferId);
    }

    @Override
    public void setDrawFramebuffer(int framebufferId) {
        this.stateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, framebufferId);
    }

    @Override
    public void setViewport(int x, int y, int width, int height) {
        GL11.glViewport(x, y, width, height);
    }

    @Override
    public void ensureTextureUnit(int unit) {
        this.stateManager._activeTexture(GL13.GL_TEXTURE0 + unit);
    }

    @Override
    public void bindTexture(int textureId) {
        this.stateManager._bindTexture(textureId);
    }

    @Override
    public void bindSampler(int samplerId) {
        bindSampler(((IGlStateManager) this.stateManager).crm$$$getActiveTexture(), samplerId);
    }

    @Override
    public void bindTexture(int unit, int textureId) {
        ensureTextureUnit(unit);
        this.stateManager._bindTexture(textureId);
    }

    @Override
    public void bindSampler(int unit, int samplerId) {
        ensureTextureUnit(unit);
        GL33.glBindSampler(unit, samplerId);
    }
}
