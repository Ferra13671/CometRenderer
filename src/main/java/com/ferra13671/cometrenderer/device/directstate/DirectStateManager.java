package com.ferra13671.cometrenderer.device.directstate;

import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import com.ferra13671.cometrenderer.texture.GLTex;

import java.nio.ByteBuffer;

/**
 * Менеджер операций прямого доступа к ресурсам графического API.
 * <p>
 * <b>Назначение.</b> Абстракция над операциями создания, изменения и
 * чтения ресурсов (текстуры, буферы, framebuffer'ы, VAO, sampler'ы),
 * которые в OpenGL существуют в двух вариантах: с DSA-расширением
 * ({@code GL_ARB_direct_state_access}) — immutable-хранилища,
 * {@code glNamed*}-операции, не трогающие глобальный state — и без
 * него (mutable-хранилища, операции через bound target).
 * <p>
 * <b>Реализации.</b>
 * <ul>
 *     <li>{@link ARBDirectStateManager} — при наличии
 *         {@code GL_ARB_direct_state_access}. Не трогает глобальный
 *         state (за исключением {@link #blitFramebuffer} — там dst
 *         становится bound draw framebuffer для единообразия с
 *         default-путём).</li>
 *     <li>{@link DefaultDirectStateManager} — fallback без DSA. Использует
 *         классические {@code glGen*}/{@code glBind*} и сохраняет /
 *         восстанавливает глобальный state там, где он затрагивается
 *         (framebuffer binding, sampler binding).</li>
 * </ul>
 * <p>
 * <b>Выбор реализации.</b> Выполняется в
 * {@link com.ferra13671.cometrenderer.device.GLDevice} по результату
 * {@code GLCapabilities.supportsDirectStateAccess()}.
 * <p>
 * <b>Очистка framebuffer'ов.</b> Все четыре {@code clearFramebuffer*}
 * метода используют {@code glClearBuffer*}/{@code glClearNamedFramebuffer*},
 * которые по спецификации GL игнорируют write-маски и scissor-тест.
 * <p>
 * <b>Потокобезопасность.</b> Не потокобезопасен. Все вызовы должны
 * происходить из потока, владеющего контекстом графического API.
 *
 * @see ARBDirectStateManager
 * @see DefaultDirectStateManager
 * @see com.ferra13671.cometrenderer.device.GLDevice
 */
public interface DirectStateManager {

    int createTexture();

    int createFramebuffer();

    int createBuffer();

    int createVertexArray();

    int createSampler();

    void attachFramebufferTexture(Framebuffer framebuffer, int attachment, GLTex texture);

    void blitFramebuffer(
            Framebuffer srcFramebuffer, Framebuffer dstFramebuffer,
            int srcX, int srcY, int srcWidth, int srcHeight,
            int dstX, int dstY, int dstWidth, int dstHeight,
            int mask, int filter
    );

    void blitFramebuffer(
            int srcFramebufferId, int dstFramebufferId,
            int srcX, int srcY, int srcWidth, int srcHeight,
            int dstX, int dstY, int dstWidth, int dstHeight,
            int mask, int filter
    );

    void clearFramebufferColor(int framebufferId, float red, float green, float blue, float alpha);

    void clearFramebufferDepth(int framebufferId, double depth);

    void clearFramebufferStencil(int framebufferId, int stencil);

    void clearFramebufferAll(int framebufferId, float red, float green, float blue, float alpha, double depth, int stencil);

    void bufferData(GpuBuffer buffer, long size);

    void bufferData(GpuBuffer buffer, ByteBuffer data);

    void bufferStorage(GpuBuffer buffer, ByteBuffer data, int flags);

    void enableVertexAttributeArray(int vertBufId, int index);

    void vertexAttributeFormat(int vertBufId, int attribIndex, int size, int type, boolean normalized, int relativeOffset);

    void vertexAttributeIntFormat(int vertBufId, int attribIndex, int size, int type, int relativeOffset);

    void vertexAttributeBinding(int vertBufId, int attribIndex, int bindingIndex);

    void vertexBindingDivisor(int vaoId, int bindingIndex, int divisor);

    void textureStorage(GLTex texture);

    void textureImage(GLTex texture, ByteBuffer pixels);

    void textureImage(GLTex texture, int x, int y, int width, int height, ByteBuffer pixels);

    void copyTexture(GLTex texture, int x, int y, int width, int height);

    void copyTextureToBuffer(GLTex texture, ByteBuffer targetBuffer);

    void textureParameterInt(GLTex texture, int paramId, int value);

    void textureParameterFloat(GLTex texture, int paramId, float value);

    boolean isDirectStateAccess();
}
