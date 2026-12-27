package com.ferra13671.cometrenderer.buffer.framebuffer;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.Exceptions;
import com.ferra13671.cometrenderer.texture.ColorMode;
import com.ferra13671.cometrenderer.texture.GLTexture;
import com.ferra13671.cometrenderer.texture.TextureFiltering;
import com.ferra13671.cometrenderer.texture.TextureWrapping;
import lombok.Getter;
import org.apiguardian.api.API;
import org.lwjgl.opengl.GL30;

import java.awt.*;

public class FramebufferImpl implements Framebuffer {
    @Getter
    private final String name;

    @Getter
    private final boolean useColor;
    @Getter
    private final boolean useDepth;
    @Getter
    private final boolean useStencil;
    private final Color clearColor;
    private final double clearDepth;
    private final int clearStencil;
    @Getter
    private final int id;
    private GLTexture colorTexture;
    private GLTexture depthAndStencilTexture;

    private GLTexture mainTexture;

    private boolean closed = false;

    public FramebufferImpl(FramebufferInfo framebufferInfo) {
        this.name = framebufferInfo.getName();
        this.useColor = framebufferInfo.isUseColor();
        this.useDepth = framebufferInfo.isUseDepth();
        this.useStencil = framebufferInfo.isUseStencil();
        this.clearColor = framebufferInfo.getClearColor();
        this.clearDepth = framebufferInfo.getClearDepth();
        this.clearStencil = framebufferInfo.getClearStencil();

        if (framebufferInfo.getWidth() <= 0 || framebufferInfo.getHeight() <= 0)
            throw Exceptions.unsupportedFramebufferConfiguration(this.name, "framebuffer must have a width and height > 0");
        if (!isUseColor() && !isUseDepth())
            throw Exceptions.unsupportedFramebufferConfiguration(this.name, "framebuffer must have at least a color or depth texture");
        if (isUseStencil() && !isUseDepth())
            throw Exceptions.unsupportedFramebufferConfiguration(this.name, "framebuffer must use a depth buffer when a stencil buffer is used");

        this.id = CometRenderer.getDevice().createFramebuffer();

        resize(framebufferInfo.getWidth(), framebufferInfo.getHeight());
    }

    @Override
    public void resize(int width, int height) {
        assertClosed();

        if (width <= 0 || height <= 0)
            return;

        deleteTextures();

        if (isUseColor())
            setColorTexture(
                    GLTexture.builder()
                            .name(this.name + "[Color]")
                            .info(width, height)
                            .filtering(TextureFiltering.DEFAULT)
                            .wrapping(TextureWrapping.DEFAULT)
                            .build()
            );

        if (isUseDepth())
            setDepthAndStencilTexture(
                    GLTexture.builder()
                            .name(this.name + "[Depth/Stencil]")
                            .info(width, height)
                            .colorMode(isUseStencil() ? ColorMode.DEPTH_AND_STENCIL : ColorMode.DEPTH)
                            .filtering(TextureFiltering.DEFAULT)
                            .wrapping(TextureWrapping.DEFAULT)
                            .build()
            );
    }

    @API(status = API.Status.INTERNAL, since = "3.0")
    public void setColorTexture(GLTexture colorTexture) {
        assertClosed();

        if (isUseColor()) {
            this.colorTexture = colorTexture;
            this.mainTexture = isUseColor() ? this.colorTexture : this.depthAndStencilTexture;

            CometRenderer.getDevice().getDirectStateManager().attachFramebufferTexture(this, GL30.GL_COLOR_ATTACHMENT0, colorTexture);
        }
    }

    @API(status = API.Status.INTERNAL, since = "3.0")
    public void setDepthAndStencilTexture(GLTexture depthAndStencilTexture) {
        assertClosed();

        if (isUseDepth()) {
            this.depthAndStencilTexture = depthAndStencilTexture;
            this.mainTexture = isUseColor() ? this.colorTexture : this.depthAndStencilTexture;

            CometRenderer.getDevice().getDirectStateManager().attachFramebufferTexture(this, isUseStencil() ? GL30.GL_DEPTH_STENCIL_ATTACHMENT : GL30.GL_DEPTH_ATTACHMENT, depthAndStencilTexture);
        }
    }

    @Override
    public int getColorTextureId() {
        assertClosed();

        return this.colorTexture != null ? this.colorTexture.getId() : -1;
    }

    @Override
    public int getDepthAndStencilTextureId() {
        assertClosed();

        return this.depthAndStencilTexture != null ? this.depthAndStencilTexture.getId() : -1;
    }

    @API(status = API.Status.INTERNAL)
    public GLTexture getColorTexture() {
        return this.colorTexture;
    }

    @API(status = API.Status.INTERNAL)
    public GLTexture getDepthAndStencilTexture() {
        return this.depthAndStencilTexture;
    }

    @Override
    public int getWidth() {
        assertClosed();

        return this.mainTexture.getWidth();
    }

    @Override
    public int getHeight() {
        assertClosed();

        return this.mainTexture.getHeight();
    }

    @Override
    public void bind(boolean setViewport) {
        assertClosed();

        CometRenderer.getDevice().getPipelineStateManager().setFramebuffer(getId());

        setViewport(setViewport);
    }

    @Override
    public void bindRead() {
        assertClosed();

        CometRenderer.getDevice().getPipelineStateManager().setReadFramebuffer(getId());
    }

    @Override
    public void bindDraw(boolean setViewport) {
        assertClosed();

        CometRenderer.getDevice().getPipelineStateManager().setDrawFramebuffer(getId());

        setViewport(setViewport);
    }

    void setViewport(boolean viewport) {
        if (viewport)
            CometRenderer.getDevice().getPipelineStateManager().setViewport(0, 0, getWidth(), getHeight());
    }

    @Override
    public void blit(Framebuffer target, boolean copyDepth, boolean copyStencil) {
        assertClosed();

        CometRenderer.getDevice().blitFramebuffer(
                getId(), getWidth(), getHeight(),
                target.getId(), target.getWidth(), target.getHeight(),
                copyDepth, copyStencil
        );
    }

    @Override
    public void blit(int targetFramebufferId, int width, int height, boolean copyDepth, boolean copyStencil) {
        assertClosed();

        CometRenderer.getDevice().blitFramebuffer(
                getId(), getWidth(), getHeight(),
                targetFramebufferId, width, height,
                copyDepth, copyStencil
        );
    }

    @Override
    public void clearColor() {
        assertClosed();

        if (isUseColor())
            CometRenderer.getDevice().getDirectStateManager().clearFramebufferColor(
                    getId(),
                    this.clearColor.getRed() / 255f,
                    this.clearColor.getGreen() / 255f,
                    this.clearColor.getBlue() / 255f,
                    this.clearColor.getAlpha() / 255f
            );
    }

    @Override
    public void clearDepth() {
        assertClosed();

        if (isUseDepth())
            CometRenderer.getDevice().getDirectStateManager().clearFramebufferDepth(
                    getId(),
                    this.clearDepth
            );
    }

    @Override
    public void clearStencil() {
        assertClosed();

        if (isUseStencil())
            CometRenderer.getDevice().getDirectStateManager().clearFramebufferStencil(
                    getId(),
                    this.clearStencil
            );
    }

    @Override
    public void clearAll() {
        assertClosed();

        CometRenderer.getDevice().getDirectStateManager().clearFramebufferAll(
                getId(),
                this.clearColor.getRed() / 255f,
                this.clearColor.getGreen() / 255f,
                this.clearColor.getBlue() / 255f,
                this.clearColor.getAlpha() / 255f,
                this.clearDepth,
                this.clearStencil
        );
    }

    private void deleteTextures() {
        deleteColor();
        deleteDepthAndStencil();
    }

    private void deleteColor() {
        if (this.colorTexture != null) {
            this.colorTexture.close();
            this.colorTexture = null;
        }
    }

    private void deleteDepthAndStencil() {
        if (this.depthAndStencilTexture != null) {
            this.depthAndStencilTexture.close();
            this.depthAndStencilTexture = null;
        }
    }

    private void assertClosed() {
        if (this.closed)
            throw new IllegalStateException(String.format("Framebuffer[%s] is closed.", getName()));
    }

    @Override
    public void close() {
        if (this.closed)
            return;

        this.closed = true;
        deleteTextures();
        CometRenderer.getDevice().deleteFramebuffer(getId());
    }
}
