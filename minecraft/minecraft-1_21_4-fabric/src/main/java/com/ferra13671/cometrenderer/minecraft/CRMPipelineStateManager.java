package com.ferra13671.cometrenderer.minecraft;

import com.ferra13671.cometrenderer.device.state.UncachedPipelineStateManager;
import com.ferra13671.cometrenderer.stencil.StencilOpAction;
import com.ferra13671.cometrenderer.utils.CompareFunction;
import com.ferra13671.cometrenderer.utils.blend.DstFactor;
import com.ferra13671.cometrenderer.utils.blend.SrcFactor;
import com.mojang.blaze3d.platform.GlStateManager;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;

public class CRMPipelineStateManager extends UncachedPipelineStateManager {

    @Override
    public void setCullFace(boolean cullFace) {
        if (cullFace)
            GlStateManager._enableCull();
        else
            GlStateManager._disableCull();
    }

    @Override
    public void setBlend(boolean blend) {
        if (blend)
            GlStateManager._enableBlend();
        else
            GlStateManager._disableBlend();
    }

    @Override
    public void setBlendFunc(SrcFactor srcColor, DstFactor dstColor, SrcFactor srcAlpha, DstFactor dstAlpha) {
        GlStateManager._blendFuncSeparate(srcColor.glId, dstColor.glId, srcAlpha.glId, dstAlpha.glId);
    }

    @Override
    public void setScissor(boolean scissor) {
        if (scissor)
            GlStateManager._enableScissorTest();
        else
            GlStateManager._disableScissorTest();
    }

    @Override
    public void scissorBox(int x, int y, int width, int height) {
        GlStateManager._scissorBox(x, y, width, height);
    }

    @Override
    public void setStencilMask(boolean stencilMask) {
        if (stencilMask)
            GlStateManager._stencilMask(0xFF);
        else
            GlStateManager._stencilMask(0x00);
    }

    @Override
    public void setStencilFunc(CompareFunction function, int ref, int mask) {
        GlStateManager._stencilFunc(function.glId, ref, mask);
    }

    @Override
    public void setStencilOp(StencilOpAction stencilFailed, StencilOpAction stencilPassedDepthFailed, StencilOpAction allPassed) {
        GlStateManager._stencilOp(
                stencilFailed.glId,
                stencilPassedDepthFailed.glId,
                allPassed.glId
        );
    }

    @Override
    public void setColorMask(boolean red, boolean green, boolean blue, boolean alpha) {
        GlStateManager._colorMask(red, green, blue, alpha);
    }

    @Override
    public void setDepthTest(boolean depthTest) {
        if (depthTest)
            GlStateManager._enableDepthTest();
        else
            GlStateManager._disableDepthTest();
    }

    @Override
    public void setDepthFunc(CompareFunction func) {
        GlStateManager._depthFunc(func.glId);
    }

    @Override
    public void setDepthMask(boolean depthMask) {
        GlStateManager._depthMask(depthMask);
    }

    @Override
    public void setFramebuffer(int framebufferId) {
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebufferId);
    }

    @Override
    public void setReadFramebuffer(int framebufferId) {
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, framebufferId);
    }

    @Override
    public void setDrawFramebuffer(int framebufferId) {
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, framebufferId);
    }

    @Override
    public void setViewport(int x, int y, int width, int height) {
        GlStateManager._viewport(x, y, width, height);
    }

    @Override
    public void ensureTextureUnit(int unit) {
        GlStateManager._activeTexture(GL13.GL_TEXTURE0 + unit);
    }

    @Override
    public void bindTexture(int textureId) {
        GlStateManager._bindTexture(textureId);
    }

    @Override
    public void bindSampler(int samplerId) {
        bindSampler(GlStateManager._getActiveTexture(), samplerId);
    }

    @Override
    public void bindTexture(int unit, int textureId) {
        ensureTextureUnit(unit);
        GlStateManager._bindTexture(textureId);
    }

    @Override
    public void bindSampler(int unit, int samplerId) {
        ensureTextureUnit(unit);
        GL33.glBindSampler(unit, samplerId);
    }
}
