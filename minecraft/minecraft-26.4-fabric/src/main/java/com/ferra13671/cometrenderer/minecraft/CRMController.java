package com.ferra13671.cometrenderer.minecraft;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import com.ferra13671.cometrenderer.glsl.GLSLLoader;
import com.ferra13671.cometrenderer.glsl.GLProgram;
import com.ferra13671.cometrenderer.glsl.GLProgramSnippet;
import com.ferra13671.cometrenderer.glsl.compiler.GLSLFileEntry;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.minecraft.mixins.IGpuDevice;
import com.ferra13671.cometrenderer.minecraft.mixins.IMouseHandler;
import com.ferra13671.cometrenderer.plugins.bettercompiler.GLShaderLibraryBuilder;
import com.ferra13671.cometrenderer.utils.*;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
import com.mojang.renderpearl.backend.opengl.FrameBufferCache;
import com.mojang.renderpearl.backend.opengl.GlDevice;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import lombok.Getter;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.network.chat.TextColor;
import org.joml.Vector2f;

import java.awt.*;

public class CRMController extends AbstractCRMController {
    @Getter
    private final VertexArrayCache vertexArrayCache;
    @Getter
    private final FrameBufferCache frameBufferCache;
    @Getter
    private final DirectStateAccess directStateAccess;
    private final ProjectionMatrixBuffer uiMatrix;
    private final Projection projection = new Projection();

    CRMController() {
        GlDevice device = (GlDevice) ((IGpuDevice) RenderSystem.getDevice()).crm$$$getBackend();

        this.vertexArrayCache = VertexArrayCache.create();
        this.frameBufferCache = device.frameBufferCache();
        this.directStateAccess = device.directStateAccess();

        CometRenderer.getDevice().setPipelineStateManager(new CRMPipelineStateManager(device.stateManager()));

        this.uiMatrix = new ProjectionMatrixBuffer("ui-matrix");
    }

    @Override
    protected GLProgramSnippet loadMatrixSnippet() {
        return GLProgram.builder()
                .uniform("Projection", UniformType.BUFFER)
                .uniform("modelViewMat", UniformType.MATRIX4)
                .buildSnippet();
    }

    @Override
    protected GLSLFileEntry getMatricesShaderLib() {
        return new GLShaderLibraryBuilder<>(GLSLLoader.STRING, getMatrixSnippet())
                .name("matrices")
                .library(
                        """
                        layout(std140) uniform Projection {
                            mat4 projMat;
                        };
                        uniform mat4 modelViewMat;
                        """
                )
                .build();
    }

    @Override
    protected void setupUIMatrix(int scale) {
        RenderSystem.backupProjectionMatrix();
        this.projection.setupOrtho(
                -1000,
                1000,
                Minecraft.getInstance().getWindow().getWidth() / (float) scale,
                Minecraft.getInstance().getWindow().getHeight() / (float) scale,
                true
        );
        RenderSystem.setProjectionMatrix(
                this.uiMatrix.getBuffer(this.projection),
                ProjectionType.ORTHOGRAPHIC
        );
    }

    @Override
    protected void restoreUIMatrix() {
        RenderSystem.restoreProjectionMatrix();
    }

    @Override
    protected Vector2f getScaledMousePos(int scale) {
        MouseHandler mouseHandler = Minecraft.getInstance().mouseHandler;

        return new Vector2f(
                (float) ((IMouseHandler) mouseHandler).crm$$$getXpos(),
                (float) ((IMouseHandler) mouseHandler).crm$$$getYpos()
        ).mul(1f / scale);
    }

    @Override
    protected void applyMatrixUniform() {
        CometRenderer.getCurrentProgram().consumeIfUniformPresent(
                "Projection",
                UniformType.BUFFER,
                projectionUniform -> projectionUniform.set(MinecraftEXT.getUBOBindable(RenderSystem.getProjectionMatrixBuffer()))
        );

        CometRenderer.getCurrentProgram().consumeIfUniformPresent(
                "modelViewMat",
                UniformType.MATRIX4,
                modelViewUniform ->
                        modelViewUniform.set(RenderSystem.getModelViewMatrixCopy())
        );
    }

    @Override
    protected Framebuffer createMainFramebuffer() {
        return new MinecraftFramebuffer(Minecraft.getInstance().gameRenderer.mainRenderTarget(), RenderColor.TRANSLUCENT, 1, 0);
    }

    @Override
    protected RenderColor getColorFromMinecraftCode(char code) {
        ChatFormatting formatting = ChatFormatting.getByCode(code);
        if (formatting == null)
            return null;

        TextColor textColor = TextColor.fromLegacyFormat(formatting);
        if (textColor != null)
            return RenderColor.ofRGB(textColor.getValue());

        return formatting == ChatFormatting.RESET ? RenderColor.WHITE : null;
    }
}
