package com.ferra13671.cometrenderer.device.state;

import com.ferra13671.cometrenderer.buffer.BufferTarget;
import com.ferra13671.cometrenderer.utils.*;
import com.ferra13671.cometrenderer.utils.blend.DstFactor;
import com.ferra13671.cometrenderer.utils.blend.SrcFactor;
import com.ferra13671.cometrenderer.stencil.StencilOpAction;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import org.apiguardian.api.API;
import org.lwjgl.opengl.*;

import java.util.stream.IntStream;

@API(status = API.Status.INTERNAL, since = "3.0")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PipelineStateManagerImpl implements PipelineStateManager {
    public static final int STENCIL_MASK_ENABLED = 0xFF;
    public static final int STENCIL_MASK_DISABLED = 0x00;
    public static final int NULL = 0;

    boolean blend = false;
    boolean scissor = false;
    boolean depthTest = false;
    boolean stencil = false;

    boolean cullFace = false;
    Face cullingFace = Face.Back;

    FrontFace frontFace = FrontFace.CounterClockwise;

    PolygonMode polygonMode;

    final boolean[] colorMask = {true, true, true, true};
    boolean depthMask = true;
    boolean stencilMask = true;

    SrcFactor srcColor = SrcFactor.ONE;
    DstFactor dstColor = DstFactor.ZERO;
    SrcFactor srcAlpha = SrcFactor.ONE;
    DstFactor dstAlpha = DstFactor.ZERO;
    BlendEquation colorEquation = BlendEquation.ADD;
    BlendEquation alphaEquation = BlendEquation.ADD;
    final float[] blendConstantColor = {0f, 0f, 0f, 0f};

    final float[] clearColor = {0f, 0f, 0f, 0f};
    double clearDepth = 1d;
    int clearStencil = 0;

    final int[] scissorBox = {-1, -1, -1, -1};
    final int[] viewport = {-1, -1, -1, -1};

    CompareFunction depthFunc = CompareFunction.LESS;

    CompareFunction stencilFunc = CompareFunction.ALWAYS;
    int stencilRef = 0;
    int stencilFuncMask = 0xFFFFFFFF;
    StencilOpAction stencilFailed = StencilOpAction.KEEP;
    StencilOpAction stencilPassedDepthFailed = StencilOpAction.KEEP;
    StencilOpAction allPassed = StencilOpAction.KEEP;

    int vaoId = NULL;
    final int[] boundBuffers = IntStream.generate(() -> NULL).limit(BufferTarget.values().length).toArray();

    int programId = NULL;
    int readFramebufferId = NULL;
    int drawFramebufferId = NULL;

    int activeTextureUnit = 0;
    final int[] boundTextures = IntStream.generate(() -> NULL).limit(32).toArray();
    final int[] boundSamplers = IntStream.generate(() -> NULL).limit(32).toArray();

    @Override
    public void bindBuffer(BufferTarget target, int bufferId) {
        int index = target.ordinal();
        if (this.boundBuffers[index] != bufferId || target == BufferTarget.ELEMENT_ARRAY_BUFFER) {
            GL15.glBindBuffer(target.glId, bufferId);

            this.boundBuffers[index] = bufferId;
        }
    }

    @Override
    public void bindVAO(int vaoId) {
        if (this.vaoId != vaoId) {
            GL30.glBindVertexArray(vaoId);
            this.vaoId = vaoId;

            this.boundBuffers[BufferTarget.ELEMENT_ARRAY_BUFFER.ordinal()] = NULL;
        }
    }

    @Override
    public void setCullFace(boolean cullFace) {
        if (this.cullFace != cullFace) {
            if (cullFace)
                GL11.glEnable(GL11.GL_CULL_FACE);
            else
                GL11.glDisable(GL11.GL_CULL_FACE);

            this.cullFace = cullFace;
        }
    }

    @Override
    public void setCullFaceMode(Face face) {
        if (this.cullingFace != face) {
            GL11.glCullFace(face.glId);

            this.cullingFace = face;
        }
    }

    @Override
    public void setFrontFace(FrontFace frontFace) {
        if (this.frontFace != frontFace) {
            GL11.glFrontFace(frontFace.glId);
            this.frontFace = frontFace;
        }
    }

    @Override
    public void setPolygonMode(PolygonMode polygonMode) {
        if (this.polygonMode != polygonMode) {
            GL11.glPolygonMode(Face.FrontAndBack.glId, polygonMode.glId);
            this.polygonMode = polygonMode;
        }
    }

    @Override
    public void setBlend(boolean blend) {
        if (this.blend != blend) {
            if (blend)
                GL11.glEnable(GL11.GL_BLEND);
            else
                GL11.glDisable(GL11.GL_BLEND);

            this.blend = blend;
        }
    }

    @Override
    public void setBlendFunc(SrcFactor srcColor, DstFactor dstColor, SrcFactor srcAlpha, DstFactor dstAlpha) {
        if (
                this.srcColor != srcColor ||
                this.dstColor != dstColor ||
                this.srcAlpha != srcAlpha ||
                this.dstAlpha != dstAlpha
        ) {
            GL14.glBlendFuncSeparate(srcColor.glId, dstColor.glId, srcAlpha.glId, dstAlpha.glId);

            this.srcColor = srcColor;
            this.dstColor = dstColor;
            this.srcAlpha = srcAlpha;
            this.dstAlpha = dstAlpha;
        }
    }

    @Override
    public void setBlendEquation(BlendEquation color, BlendEquation alpha) {
        if (this.colorEquation != color || this.alphaEquation != alpha) {
            GL20.glBlendEquationSeparate(color.glId, alpha.glId);

            this.colorEquation = color;
            this.alphaEquation = alpha;
        }
    }

    @Override
    public void setBlendConstants(float red, float green, float blue, float alpha) {
        if (
                this.blendConstantColor[0] != red ||
                this.blendConstantColor[1] != green ||
                this.blendConstantColor[2] != blue ||
                this.blendConstantColor[3] != alpha
        ) {
            GL14.glBlendColor(red, green, blue, alpha);

            this.blendConstantColor[0] = red;
            this.blendConstantColor[1] = green;
            this.blendConstantColor[2] = blue;
            this.blendConstantColor[3] = alpha;
        }
    }

    @Override
    public void setClearColor(float red, float green, float blue, float alpha) {
        if (
                this.clearColor[0] != red ||
                this.clearColor[1] != green ||
                this.clearColor[2] != blue ||
                this.clearColor[3] != alpha
        ) {
            GL11.glClearColor(red, green, blue, alpha);

            this.clearColor[0] = red;
            this.clearColor[1] = green;
            this.clearColor[2] = blue;
            this.clearColor[3] = alpha;
        }
    }

    @Override
    public void setClearDepth(double depth) {
        if (this.clearDepth != depth) {
            GL11.glClearDepth(depth);

            this.clearDepth = depth;
        }
    }

    @Override
    public void setClearStencil(int stencil) {
        if (this.clearStencil != stencil) {
            GL11.glClearStencil(stencil);

            this.clearStencil = stencil;
        }
    }

    @Override
    public void setScissor(boolean scissor) {
        if (this.scissor != scissor) {
            if (scissor)
                GL11.glEnable(GL11.GL_SCISSOR_TEST);
            else
                GL11.glDisable(GL11.GL_SCISSOR_TEST);

            this.scissor = scissor;
        }
    }

    @Override
    public void scissorBox(int x, int y, int width, int height) {
        if (
                this.scissorBox[0] != x ||
                this.scissorBox[1] != y ||
                this.scissorBox[2] != width ||
                this.scissorBox[3] != height
        ) {
            GL11.glScissor(x, y, width, height);

            this.scissorBox[0] = x;
            this.scissorBox[1] = y;
            this.scissorBox[2] = width;
            this.scissorBox[3] = height;
        }
    }

    @Override
    public void setStencil(boolean stencil) {
        if (this.stencil != stencil) {
            if (stencil)
                GL11.glEnable(GL11.GL_STENCIL_TEST);
            else
                GL11.glDisable(GL11.GL_STENCIL_TEST);

            this.stencil = stencil;
        }
    }

    @Override
    public void setStencilMask(boolean stencilMask) {
        if (this.stencilMask != stencilMask) {
            if (stencilMask)
                GL11.glStencilMask(STENCIL_MASK_ENABLED);
            else
                GL11.glStencilMask(STENCIL_MASK_DISABLED);

            this.stencilMask = stencilMask;
        }
    }

    @Override
    public void setStencilFunc(CompareFunction function, int ref, int mask) {
        if (
                this.stencilFunc != function ||
                this.stencilRef != ref ||
                this.stencilFuncMask != mask
        ) {
            GL11.glStencilFunc(function.glId, ref, mask);

            this.stencilFunc = function;
            this.stencilRef = ref;
            this.stencilFuncMask = mask;
        }
    }

    @Override
    public void setStencilOp(StencilOpAction stencilFailed, StencilOpAction stencilPassedDepthFailed, StencilOpAction allPassed) {
        if (
                this.stencilFailed != stencilFailed
                        || this.stencilPassedDepthFailed != stencilPassedDepthFailed
                        || this.allPassed != allPassed
        ) {
            GL11.glStencilOp(stencilFailed.glId, stencilPassedDepthFailed.glId, allPassed.glId);

            this.stencilFailed = stencilFailed;
            this.stencilPassedDepthFailed = stencilPassedDepthFailed;
            this.allPassed = allPassed;
        }
    }

    @Override
    public void setColorMask(boolean red, boolean green, boolean blue, boolean alpha) {
        if (
                this.colorMask[0] != red ||
                this.colorMask[1] != green ||
                this.colorMask[2] != blue ||
                this.colorMask[3] != alpha
        ) {
            GL11.glColorMask(red, green, blue, alpha);

            this.colorMask[0] = red;
            this.colorMask[1] = green;
            this.colorMask[2] = blue;
            this.colorMask[3] = alpha;
        }
    }

    @Override
    public void setDepthTest(boolean depthTest) {
        if (this.depthTest != depthTest) {
            if (depthTest)
                GL11.glEnable(GL11.GL_DEPTH_TEST);
            else
                GL11.glDisable(GL11.GL_DEPTH_TEST);

            this.depthTest = depthTest;
        }
    }

    @Override
    public void setDepthFunc(CompareFunction depthFunc) {
        if (this.depthFunc != depthFunc) {
            GL11.glDepthFunc(depthFunc.glId);

            this.depthFunc = depthFunc;
        }
    }

    @Override
    public void setDepthMask(boolean depthMask) {
        if (this.depthMask != depthMask) {
            GL11.glDepthMask(depthMask);

            this.depthMask = depthMask;
        }
    }

    @Override
    public void setProgram(int programId) {
        if (this.programId != programId) {
            GL20.glUseProgram(programId);

            this.programId = programId;
        }
    }

    @Override
    public void setFramebuffer(int framebufferId) {
        if (this.readFramebufferId != framebufferId || this.drawFramebufferId != framebufferId) {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebufferId);

            this.readFramebufferId = framebufferId;
            this.drawFramebufferId = framebufferId;
        }
    }

    @Override
    public void setReadFramebuffer(int framebufferId) {
        if (this.readFramebufferId != framebufferId) {
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, framebufferId);

            this.readFramebufferId = framebufferId;
        }
    }

    @Override
    public void setDrawFramebuffer(int framebufferId) {
        if (this.drawFramebufferId != framebufferId) {
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, framebufferId);

            this.drawFramebufferId = framebufferId;
        }
    }

    @Override
    public void setViewport(int x, int y, int width, int height) {
        if (
                this.viewport[0] != x ||
                this.viewport[1] != y ||
                this.viewport[2] != width ||
                this.viewport[3] != height
        ) {
            GL11.glViewport(x, y, width, height);

            this.viewport[0] = x;
            this.viewport[1] = y;
            this.viewport[2] = width;
            this.viewport[3] = height;
        }
    }

    @Override
    public void ensureTextureUnit(int unit) {
        if (this.activeTextureUnit != unit) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);

            this.activeTextureUnit = unit;
        }
    }

    @Override
    public void bindTexture(int textureId) {
        bindTexture(this.activeTextureUnit, textureId);
    }

    @Override
    public void bindSampler(int samplerId) {
        bindSampler(this.activeTextureUnit, samplerId);
    }

    @Override
    public void bindTexture(int unit, int textureId) {
        if (this.boundTextures[unit] != textureId) {
            ensureTextureUnit(unit);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, textureId);

            this.boundTextures[unit] = textureId;
        }
    }

    @Override
    public void bindSampler(int unit, int samplerId) {
        if (this.boundSamplers[unit] != samplerId) {
            GL33.glBindSampler(unit, samplerId);

            this.boundSamplers[unit] = samplerId;
        }
    }

    @Override
    public int getReadFramebuffer() {
        return this.readFramebufferId;
    }

    @Override
    public int getDrawFramebuffer() {
        return this.drawFramebufferId;
    }

    @Override
    public int getSampler(int index) {
        return this.boundSamplers[index];
    }

    @Override
    public void getColorMask(boolean[] dst) {
        dst[0] = this.colorMask[0];
        dst[1] = this.colorMask[1];
        dst[2] = this.colorMask[2];
        dst[3] = this.colorMask[3];
    }

    @Override
    public boolean getDepthMask() {
        return this.depthMask;
    }

    @Override
    public boolean getStencilMask() {
        return this.stencilMask;
    }

    @Override
    public void onProgramDeleted(int programId) {
        if (this.programId == programId)
            this.programId = NULL;
    }

    @Override
    public void onBufferDeleted(int bufferId) {
        for (int i = 0; i < this.boundBuffers.length; i++)
            if (this.boundBuffers[i] == bufferId)
                this.boundBuffers[i] = NULL;
    }

    @Override
    public void onTextureDeleted(int textureId) {
        for (int i = 0; i < this.boundTextures.length; i++)
            if (this.boundTextures[i] == textureId)
                this.boundTextures[i] = NULL;
    }

    @Override
    public void onSamplerDeleted(int samplerId) {
        for (int i = 0; i < this.boundSamplers.length; i++)
            if (this.boundSamplers[i] == samplerId)
                this.boundSamplers[i] = NULL;
    }

    @Override
    public void onVertexArrayDeleted(int vaoId) {
        if (this.vaoId == vaoId) {
            this.vaoId = NULL;
            this.boundBuffers[BufferTarget.ELEMENT_ARRAY_BUFFER.ordinal()] = NULL;
        }
    }

    @Override
    public void onFramebufferDeleted(int framebufferId) {
        if (this.readFramebufferId == framebufferId)
            this.readFramebufferId = NULL;
        if (this.drawFramebufferId == framebufferId)
            this.drawFramebufferId = NULL;
    }
}
