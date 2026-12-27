package com.ferra13671.cometrenderer.device.directstate;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import com.ferra13671.cometrenderer.device.state.PipelineStateManager;
import com.ferra13671.cometrenderer.texture.ColorMode;
import com.ferra13671.cometrenderer.texture.GLTex;
import org.lwjgl.opengl.ARBDirectStateAccess;
import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;

/**
 * Реализация {@link DirectStateManager} поверх {@code GL_ARB_direct_state_access}.
 * <p>
 * Использует {@code glCreate*}/{@code glNamed*}/{@code glTexture*}/
 * {@code glClearNamedFramebuffer*} и не изменяет глобальное состояние
 * графического API (за исключением {@link #blitFramebuffer} — для
 * единообразия с default-путём выставляет dst как текущий draw
 * framebuffer после копирования).
 * <p>
 * Очистка framebuffer'ов ({@link #clearFramebufferColor}/
 * {@code Depth}/{@code Stencil}/{@code All}) выполняется через
 * {@code glClearNamedFramebufferfv/iv}, которые игнорируют write-маски
 * и scissor-тест. Методы не привязывают framebuffer — ни до, ни после
 * очистки bound framebuffer'ы не затрагиваются.
 * <p>
 * Доступность реализации определяется
 * {@code GLCapabilities.supportsDirectStateAccess()}.
 *
 * @see DirectStateManager
 * @see DefaultDirectStateManager
 */
public class ARBDirectStateManager implements DirectStateManager {

    @Override
    public int createTexture() {
        return ARBDirectStateAccess.glCreateTextures(GL11.GL_TEXTURE_2D);
    }

    @Override
    public int createFramebuffer() {
        return ARBDirectStateAccess.glCreateFramebuffers();
    }

    @Override
    public int createBuffer() {
        return ARBDirectStateAccess.glCreateBuffers();
    }

    @Override
    public int createVertexArray() {
        return ARBDirectStateAccess.glCreateVertexArrays();
    }

    @Override
    public int createSampler() {
        return ARBDirectStateAccess.glCreateSamplers();
    }

    @Override
    public void attachFramebufferTexture(Framebuffer framebuffer, int attachment, GLTex texture) {
        ARBDirectStateAccess.glNamedFramebufferTexture(framebuffer.getId(), attachment, texture == null ? 0 : texture.getId(), 0);
    }

    @Override
    public void blitFramebuffer(Framebuffer srcFramebuffer, Framebuffer dstFramebuffer, int srcX, int srcY, int srcWidth, int srcHeight, int dstX, int dstY, int dstWidth, int dstHeight, int mask, int filter) {
        blitFramebuffer(
                srcFramebuffer == null ? 0 : srcFramebuffer.getId(),
                dstFramebuffer == null ? 0 : dstFramebuffer.getId(),
                srcX, srcY, srcWidth, srcHeight,
                dstX, dstY, dstWidth, dstHeight,
                mask, filter
        );
    }

    @Override
    public void blitFramebuffer(int srcFramebufferId, int dstFramebufferId, int srcX, int srcY, int srcWidth, int srcHeight, int dstX, int dstY, int dstWidth, int dstHeight, int mask, int filter) {
        ARBDirectStateAccess.glBlitNamedFramebuffer(
                srcFramebufferId, dstFramebufferId,
                srcX, srcY, srcWidth, srcHeight,
                dstX, dstY, dstWidth, dstHeight,
                mask, filter
        );

        CometRenderer.getDevice().getPipelineStateManager().setFramebuffer(dstFramebufferId);
    }

    final float[] clearColorCache = new float[4];
    final boolean[] colorMaskCache = new boolean[4];
    @Override
    public void clearFramebufferColor(int framebufferId, float red, float green, float blue, float alpha) {
        PipelineStateManager psm = CometRenderer.getDevice().getPipelineStateManager();

        psm.getColorMask(this.colorMaskCache);

        psm.setColorMask(true, true, true, true);

        this.clearColorCache[0] = red;
        this.clearColorCache[1] = green;
        this.clearColorCache[2] = blue;
        this.clearColorCache[3] = alpha;
        ARBDirectStateAccess.glClearNamedFramebufferfv(framebufferId, GL11.GL_COLOR, 0, this.clearColorCache);

        psm.setColorMask(
                this.colorMaskCache[0],
                this.colorMaskCache[1],
                this.colorMaskCache[2],
                this.colorMaskCache[3]
        );
    }

    final float[] clearDepthCache = new float[1];
    @Override
    public void clearFramebufferDepth(int framebufferId, double depth) {
        PipelineStateManager psm = CometRenderer.getDevice().getPipelineStateManager();

        boolean depthMask = psm.getDepthMask();

        psm.setDepthMask(true);

        this.clearDepthCache[0] = (float) depth;
        ARBDirectStateAccess.glClearNamedFramebufferfv(framebufferId, GL11.GL_DEPTH, 0, this.clearDepthCache);

        psm.setDepthMask(depthMask);
    }

    final int[] clearStencilCache = new int[1];
    @Override
    public void clearFramebufferStencil(int framebufferId, int stencil) {
        PipelineStateManager psm = CometRenderer.getDevice().getPipelineStateManager();

        boolean stencilMask = psm.getStencilMask();

        psm.setStencilMask(true);

        this.clearStencilCache[0] = stencil;
        ARBDirectStateAccess.glClearNamedFramebufferiv(framebufferId, GL11.GL_STENCIL, 0, this.clearStencilCache);

        psm.setStencilMask(stencilMask);
    }

    @Override
    public void clearFramebufferAll(int framebufferId, float red, float green, float blue, float alpha, double depth, int stencil) {
        PipelineStateManager psm = CometRenderer.getDevice().getPipelineStateManager();

        psm.getColorMask(this.colorMaskCache);
        boolean depthMask = psm.getDepthMask();
        boolean stencilMask = psm.getStencilMask();

        psm.setColorMask(true, true, true, true);
        psm.setDepthMask(true);
        psm.setStencilMask(true);

        this.clearColorCache[0] = red;
        this.clearColorCache[1] = green;
        this.clearColorCache[2] = blue;
        this.clearColorCache[3] = alpha;
        this.clearDepthCache[0] = (float) depth;
        this.clearStencilCache[0] = stencil;

        ARBDirectStateAccess.glClearNamedFramebufferfv(framebufferId, GL11.GL_COLOR, 0, this.clearColorCache);
        ARBDirectStateAccess.glClearNamedFramebufferfv(framebufferId, GL11.GL_DEPTH, 0, this.clearDepthCache);
        ARBDirectStateAccess.glClearNamedFramebufferiv(framebufferId, GL11.GL_STENCIL, 0, this.clearStencilCache);

        psm.setColorMask(
                this.colorMaskCache[0],
                this.colorMaskCache[1],
                this.colorMaskCache[2],
                this.colorMaskCache[3]
        );
        psm.setDepthMask(depthMask);
        psm.setStencilMask(stencilMask);
    }

    @Override
    public void bufferData(GpuBuffer buffer, long size) {
        ARBDirectStateAccess.glNamedBufferData(buffer.getId(), size, buffer.getUsage().glId);
    }

    @Override
    public void bufferData(GpuBuffer buffer, ByteBuffer data) {
        ARBDirectStateAccess.glNamedBufferData(buffer.getId(), data, buffer.getUsage().glId);
    }

    @Override
    public void bufferStorage(GpuBuffer buffer, ByteBuffer data, int flags) {
        ARBDirectStateAccess.glNamedBufferStorage(buffer.getId(), data, flags);
    }

    @Override
    public void enableVertexAttributeArray(int vertBufId, int index) {
        ARBDirectStateAccess.glEnableVertexArrayAttrib(vertBufId, index);
    }

    @Override
    public void vertexAttributeFormat(int vertBufId, int attribIndex, int size, int type, boolean normalized, int relativeOffset) {
        ARBDirectStateAccess.glVertexArrayAttribFormat(vertBufId, attribIndex, size, type, normalized, relativeOffset);
    }

    @Override
    public void vertexAttributeIntFormat(int vertBufId, int attribIndex, int size, int type, int relativeOffset) {
        ARBDirectStateAccess.glVertexArrayAttribIFormat(vertBufId, attribIndex, size, type, relativeOffset);
    }

    @Override
    public void vertexAttributeBinding(int vertBufId, int attribIndex, int bindingIndex) {
        ARBDirectStateAccess.glVertexArrayAttribBinding(vertBufId, attribIndex, bindingIndex);
    }

    @Override
    public void vertexBindingDivisor(int vaoId, int bindingIndex, int divisor) {
        ARBDirectStateAccess.glVertexArrayBindingDivisor(vaoId, bindingIndex, divisor);
    }

    @Override
    public void textureStorage(GLTex texture) {
        ColorMode colorMode = texture.getColorMode();
        ARBDirectStateAccess.glTextureStorage2D(texture.getId(), 1, colorMode.internalFormatId(), texture.getWidth(), texture.getHeight());
    }

    @Override
    public void textureImage(GLTex texture, ByteBuffer pixels) {
        textureImage(texture, 0, 0, texture.getWidth(), texture.getHeight(), pixels);
    }

    @Override
    public void textureImage(GLTex texture, int x, int y, int width, int height, ByteBuffer pixels) {
        ColorMode colorMode = texture.getColorMode();
        ARBDirectStateAccess.glTextureSubImage2D(texture.getId(), 0, x, y, width, height, colorMode.externalFormatId(), colorMode.dataType(), pixels);
    }

    @Override
    public void copyTexture(GLTex texture, int x, int y, int width, int height) {
        ARBDirectStateAccess.glCopyTextureSubImage2D(texture.getId(), 0, 0, 0, x, y, width, height);
    }

    @Override
    public void copyTextureToBuffer(GLTex texture, ByteBuffer targetBuffer) {
        ARBDirectStateAccess.glGetTextureImage(texture.getId(), 0, texture.getColorMode().externalFormatId(), texture.getColorMode().dataType(), targetBuffer);
    }

    @Override
    public void textureParameterInt(GLTex texture, int paramId, int value) {
        ARBDirectStateAccess.glTextureParameteri(texture.getId(), paramId, value);
    }

    @Override
    public void textureParameterFloat(GLTex texture, int paramId, float value) {
        ARBDirectStateAccess.glTextureParameterf(texture.getId(), paramId, value);
    }

    @Override
    public boolean isDirectStateAccess() {
        return true;
    }
}
