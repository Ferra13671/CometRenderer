package com.ferra13671.cometrenderer.device.directstate;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import com.ferra13671.cometrenderer.device.state.PipelineStateManager;
import com.ferra13671.cometrenderer.texture.ColorMode;
import com.ferra13671.cometrenderer.texture.GLTex;
import org.lwjgl.opengl.*;

import java.nio.ByteBuffer;

/**
 * Реализация {@link DirectStateManager} без {@code GL_ARB_direct_state_access}.
 * <p>
 * Использует классические {@code glGen*}/{@code glBind*} и сохраняет /
 * восстанавливает глобальное состояние там, где оно затрагивается:
 * <ul>
 *     <li>{@link #attachFramebufferTexture} — save/restore read и draw
 *         framebuffer bindings;</li>
 *     <li>{@link #createSampler} — save/restore sampler binding на unit 0;</li>
 *     <li>{@link #clearFramebufferColor}/{@code Depth}/{@code Stencil}/
 *         {@code All} — save/restore draw framebuffer binding (для
 *         привязки целевого FBO, т.к. {@code glClearBuffer*} работает
 *         на bound draw FBO).</li>
 * </ul>
 * <p>
 * Очистка выполняется через {@code glClearBufferfv}/{@code glClearBufferiv},
 * которые по спецификации GL игнорируют write-маски и scissor-тест
 * (аналогично DSA-пути).
 * <p>
 * Все остальные операции работают через bind-модель (mutable-хранилища,
 * {@code glBufferData}, {@code glTexImage2D} и т.д.).
 * <p>
 * Доступность реализации определяется отсутствием
 * {@code GL_ARB_direct_state_access}.
 *
 * @see DirectStateManager
 * @see ARBDirectStateManager
 */
public class DefaultDirectStateManager implements DirectStateManager {

    @Override
    public int createTexture() {
        return GL11.glGenTextures();
    }

    @Override
    public int createFramebuffer() {
        return GL30.glGenFramebuffers();
    }

    @Override
    public int createBuffer() {
        return GL15.glGenBuffers();
    }

    @Override
    public int createVertexArray() {
        return GL30.glGenVertexArrays();
    }

    @Override
    public int createSampler() {
        PipelineStateManager psm = CometRenderer.getDevice().getPipelineStateManager();

        int sampler = GL33.glGenSamplers();
        int prevSampler = psm.getSampler(0);

        psm.bindSampler(0, sampler);
        psm.bindSampler(0, prevSampler);

        return sampler;
    }

    @Override
    public void attachFramebufferTexture(Framebuffer framebuffer, int attachment, GLTex texture) {
        PipelineStateManager psm = CometRenderer.getDevice().getPipelineStateManager();

        int prevRead = psm.getReadFramebuffer();
        int prevDraw = psm.getDrawFramebuffer();

        framebuffer.bind(false);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, attachment, GL11.GL_TEXTURE_2D, texture == null ? 0 : texture.getId(), 0);

        psm.setReadFramebuffer(prevRead);
        psm.setDrawFramebuffer(prevDraw);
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
        PipelineStateManager psm = CometRenderer.getDevice().getPipelineStateManager();

        psm.setReadFramebuffer(srcFramebufferId);
        psm.setDrawFramebuffer(dstFramebufferId);

        GL30.glBlitFramebuffer(
                srcX, srcY, srcWidth, srcHeight,
                dstX, dstY, dstWidth, dstHeight,
                mask, filter
        );

        psm.setFramebuffer(dstFramebufferId);
    }

    final float[] clearColorCache = new float[4];
    final boolean[] colorMaskCache = new boolean[4];
    @Override
    public void clearFramebufferColor(int framebufferId, float red, float green, float blue, float alpha) {
        PipelineStateManager psm = CometRenderer.getDevice().getPipelineStateManager();

        psm.getColorMask(this.colorMaskCache);
        int prevDraw = psm.getDrawFramebuffer();

        psm.setDrawFramebuffer(framebufferId);
        psm.setColorMask(true, true, true, true);

        this.clearColorCache[0] = red;
        this.clearColorCache[1] = green;
        this.clearColorCache[2] = blue;
        this.clearColorCache[3] = alpha;
        GL30.glClearBufferfv(GL11.GL_COLOR, 0, clearColorCache);

        psm.setDrawFramebuffer(prevDraw);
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
        int prevDraw = psm.getDrawFramebuffer();

        psm.setDrawFramebuffer(framebufferId);
        psm.setDepthMask(true);

        this.clearDepthCache[0] = (float) depth;
        GL30.glClearBufferfv(GL11.GL_DEPTH, 0, this.clearDepthCache);

        psm.setDrawFramebuffer(prevDraw);
        psm.setDepthMask(depthMask);
    }

    final int[] clearStencilCache = new int[1];
    @Override
    public void clearFramebufferStencil(int framebufferId, int stencil) {
        PipelineStateManager psm = CometRenderer.getDevice().getPipelineStateManager();

        boolean stencilMask = psm.getStencilMask();
        int prevDraw = psm.getDrawFramebuffer();

        psm.setDrawFramebuffer(framebufferId);
        psm.setStencilMask(true);

        this.clearStencilCache[0] = stencil;
        GL30.glClearBufferiv(GL11.GL_STENCIL, 0, this.clearStencilCache);

        psm.setDrawFramebuffer(prevDraw);
        psm.setStencilMask(stencilMask);
    }

    @Override
    public void clearFramebufferAll(int framebufferId, float red, float green, float blue, float alpha, double depth, int stencil) {
        PipelineStateManager psm = CometRenderer.getDevice().getPipelineStateManager();

        psm.getColorMask(this.colorMaskCache);
        boolean depthMask = psm.getDepthMask();
        boolean stencilMask = psm.getStencilMask();
        int prevDraw = psm.getDrawFramebuffer();

        psm.setDrawFramebuffer(framebufferId);
        psm.setColorMask(true, true, true, true);
        psm.setDepthMask(true);
        psm.setStencilMask(true);

        this.clearColorCache[0] = red;
        this.clearColorCache[1] = green;
        this.clearColorCache[2] = blue;
        this.clearColorCache[3] = alpha;
        this.clearDepthCache[0] = (float) depth;
        this.clearStencilCache[0] = stencil;

        GL30.glClearBufferfv(GL11.GL_COLOR, 0, this.clearColorCache);
        GL30.glClearBufferfv(GL11.GL_DEPTH, 0, this.clearDepthCache);
        GL30.glClearBufferiv(GL11.GL_STENCIL, 0, this.clearStencilCache);

        psm.setDrawFramebuffer(prevDraw);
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
        buffer.bind();
        GL15.glBufferData(buffer.getTarget().glId, size, buffer.getUsage().glId);
    }

    @Override
    public void bufferData(GpuBuffer buffer, ByteBuffer data) {
        buffer.bind();
        GL15.glBufferData(buffer.getTarget().glId, data, buffer.getUsage().glId);
    }

    @Override
    public void bufferStorage(GpuBuffer buffer, ByteBuffer data, int flags) {
        buffer.bind();
        ARBBufferStorage.glBufferStorage(buffer.getTarget().glId, data, flags);
    }

    @Override
    public void enableVertexAttributeArray(int vertBufId, int index) {
        GL30.glEnableVertexAttribArray(index);
    }

    @Override
    public void vertexAttributeFormat(int vertBufId, int attribIndex, int size, int type, boolean normalized, int relativeOffset) {
        ARBVertexAttribBinding.glVertexAttribFormat(attribIndex, size, type, normalized, relativeOffset);
    }

    @Override
    public void vertexAttributeIntFormat(int vertBufId, int attribIndex, int size, int type, int relativeOffset) {
        ARBVertexAttribBinding.glVertexAttribIFormat(attribIndex, size, type, relativeOffset);
    }

    @Override
    public void vertexAttributeBinding(int vertBufId, int attribIndex, int bindingIndex) {
        ARBVertexAttribBinding.glVertexAttribBinding(attribIndex, bindingIndex);
    }

    @Override
    public void vertexBindingDivisor(int vaoId, int bindingIndex, int divisor) {
        ARBVertexAttribBinding.glVertexBindingDivisor(bindingIndex, divisor);
    }

    @Override
    public void textureStorage(GLTex texture) {
        texture.bind();
        ColorMode colorMode = texture.getColorMode();
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, colorMode.internalFormatId(), texture.getWidth(), texture.getHeight(), 0, colorMode.externalFormatId(), colorMode.dataType(), (ByteBuffer) null);
    }

    @Override
    public void textureImage(GLTex texture, ByteBuffer pixels) {
        textureImage(texture, 0, 0, texture.getWidth(), texture.getHeight(), pixels);
    }

    @Override
    public void textureImage(GLTex texture, int x, int y, int width, int height, ByteBuffer pixels) {
        texture.bind();
        ColorMode colorMode = texture.getColorMode();
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, x, y, width, height, colorMode.externalFormatId(), colorMode.dataType(), pixels);
    }

    @Override
    public void copyTexture(GLTex texture, int x, int y, int width, int height) {
        texture.bind();
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, x, y, width, height);
    }

    @Override
    public void copyTextureToBuffer(GLTex texture, ByteBuffer targetBuffer) {
        texture.bind();
        GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, texture.getColorMode().externalFormatId(), texture.getColorMode().dataType(), targetBuffer);
    }

    @Override
    public void textureParameterInt(GLTex texture, int paramId, int value) {
        texture.bind();
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, paramId, value);
    }

    @Override
    public void textureParameterFloat(GLTex texture, int paramId, float value) {
        texture.bind();
        GL11.glTexParameterf(GL11.GL_TEXTURE_2D, paramId, value);
    }

    @Override
    public boolean isDirectStateAccess() {
        return false;
    }
}
