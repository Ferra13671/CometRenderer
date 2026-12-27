package com.ferra13671.cometrenderer.device.state;

import com.ferra13671.cometrenderer.buffer.BufferTarget;
import com.ferra13671.cometrenderer.utils.*;
import com.ferra13671.cometrenderer.utils.blend.DstFactor;
import com.ferra13671.cometrenderer.utils.blend.SrcFactor;
import com.ferra13671.cometrenderer.stencil.StencilOpAction;
import org.apiguardian.api.API;

@API(status = API.Status.INTERNAL, since = "3.0")
public interface PipelineStateManager {

    @API(status = API.Status.INTERNAL, since = "3.1")
    void bindBuffer(BufferTarget target, int bufferId);

    @API(status = API.Status.INTERNAL, since = "3.1")
    void bindVAO(int vaoId);

    @API(status = API.Status.INTERNAL, since = "3.1")
    void setCullFace(boolean cullFace);

    @API(status = API.Status.INTERNAL, since = "3.1")
    void setCullFaceMode(Face face);

    @API(status = API.Status.INTERNAL, since = "3.1")
    void setFrontFace(FrontFace frontFace);

    @API(status = API.Status.INTERNAL, since = "3.1")
    void setPolygonMode(PolygonMode polygonMode);

    void setBlend(boolean blend);

    void setBlendFunc(SrcFactor srcColor, DstFactor dstColor, SrcFactor srcAlpha, DstFactor dstAlpha);

    @API(status = API.Status.INTERNAL, since = "3.1")
    void setBlendEquation(BlendEquation color, BlendEquation alpha);

    @API(status = API.Status.INTERNAL, since = "3.1")
    void setBlendConstants(float red, float green, float blue, float alpha);

    @API(status = API.Status.INTERNAL, since = "3.1")
    void setClearColor(float red, float green, float blue, float alpha);

    @API(status = API.Status.INTERNAL, since = "3.1")
    void setClearDepth(double depth);

    @API(status = API.Status.INTERNAL, since = "3.1")
    void setClearStencil(int stencil);

    void setScissor(boolean scissor);

    void scissorBox(int x, int y, int width, int height);

    void setStencil(boolean stencil);

    void setStencilMask(boolean stencilMask);

    void setStencilFunc(CompareFunction function, int ref, int mask);

    void setStencilOp(StencilOpAction stencilFailed, StencilOpAction stencilPassedDepthFailed, StencilOpAction allPassed);

    void setColorMask(boolean red, boolean green, boolean blue, boolean alpha);

    void setDepthTest(boolean depthTest);

    @API(status = API.Status.INTERNAL, since = "3.1")
    void setDepthFunc(CompareFunction func);

    void setDepthMask(boolean depthMask);

    void setProgram(int programId);

    void setFramebuffer(int framebufferId);

    void setReadFramebuffer(int framebufferId);

    void setDrawFramebuffer(int framebufferId);

    void setViewport(int x, int y, int width, int height);

    void ensureTextureUnit(int unit);

    void bindTexture(int textureId);

    void bindSampler(int samplerId);

    void bindTexture(int unit, int textureId);

    void bindSampler(int unit, int samplerId);

    @API(status = API.Status.INTERNAL, since = "3.1")
    int getReadFramebuffer();

    @API(status = API.Status.INTERNAL, since = "3.1")
    int getDrawFramebuffer();

    @API(status = API.Status.INTERNAL, since = "3.1")
    int getSampler(int index);

    @API(status = API.Status.INTERNAL, since = "3.1")
    void getColorMask(boolean[] dst);

    @API(status = API.Status.INTERNAL, since = "3.1")
    boolean getDepthMask();

    @API(status = API.Status.INTERNAL, since = "3.1")
    boolean getStencilMask();

    @API(status = API.Status.INTERNAL, since = "3.1")
    void onProgramDeleted(int programId);

    @API(status = API.Status.INTERNAL, since = "3.1")
    void onBufferDeleted(int bufferId);

    @API(status = API.Status.INTERNAL, since = "3.1")
    void onTextureDeleted(int textureId);

    @API(status = API.Status.INTERNAL, since = "3.1")
    void onSamplerDeleted(int samplerId);

    @API(status = API.Status.INTERNAL, since = "3.1")
    void onVertexArrayDeleted(int vaoId);

    @API(status = API.Status.INTERNAL, since = "3.1")
    void onFramebufferDeleted(int framebufferId);
}
