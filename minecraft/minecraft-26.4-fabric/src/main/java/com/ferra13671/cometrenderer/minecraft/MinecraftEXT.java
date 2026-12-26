package com.ferra13671.cometrenderer.minecraft;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.BufferTarget;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.buffer.bindable.UBOBindable;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.buffer.bindable.UBOBindableBase;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.buffer.bindable.UBOBindableRange;
import com.ferra13671.cometrenderer.sampler.unit.SamplerUnitBindable;
import com.ferra13671.cometrenderer.sampler.unit.TextureUnitBindable;
import com.ferra13671.cometrenderer.sampler.unit.UnitBindable;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.IndexType;
import com.mojang.renderpearl.backend.opengl.GlBuffer;
import com.mojang.renderpearl.backend.opengl.GlConst;
import com.mojang.renderpearl.backend.opengl.GlSampler;
import com.mojang.renderpearl.backend.opengl.GlTextureView;
import lombok.experimental.UtilityClass;
import net.minecraft.client.renderer.texture.TextureHandle;
import org.apiguardian.api.API;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;

@API(status = API.Status.MAINTAINED, since = "3.0")
@UtilityClass
public class MinecraftEXT {

    public void draw(MeshData meshData, VertexFormat vertexFormat) {
        draw(meshData, vertexFormat, true);
    }

    public void draw(MeshData meshData, VertexFormat vertexFormat, boolean close) {
        CometRenderer.getCurrentProgram().bind();

        MeshData.DrawState drawState = meshData.drawState();
        if (drawState.indexCount() > 0) {
            RenderSystem.AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(drawState.primitiveTopology());

            GpuBuffer vertexBuffer = RenderSystem.getDevice().createBuffer(() -> "CometRenderer vertex mesh", 40, meshData.vertexBuffer());
            GpuBuffer indexBuffer = shapeIndexBuffer.getBuffer(drawState.indexCount());
            IndexType indexType = shapeIndexBuffer.type();

            ((CRMController) CRM.controller).getVertexArrayCache().bindVertexArray(
                    vertexFormat,
                    (GlBuffer) vertexBuffer
            );
            CometRenderer.getDevice().getPipelineStateManager().bindBuffer(
                    BufferTarget.ELEMENT_ARRAY_BUFFER,
                    ((GlBuffer) indexBuffer).handle()
            );

            GL11.glDrawElements(
                    GlConst.toGl(drawState.primitiveTopology()),
                    drawState.indexCount(),
                    GlConst.toGl(indexType),
                    0
            );

            vertexBuffer.close();
        }

        if (close)
            meshData.close();
    }

    public UnitBindable[] getTextureSampler(@Nullable TextureHandle textureHandle) {
        return textureHandle == null ?
                new UnitBindable[]{
                        TextureUnitBindable.EMPTY,
                        SamplerUnitBindable.EMPTY
                }
                :
                getTextureSampler((GlTextureView) textureHandle.textureView(), (GlSampler) textureHandle.sampler());
    }

    public UnitBindable[] getTextureSampler(@Nullable GlTextureView texture, @Nullable GlSampler sampler) {
        return new UnitBindable[]{
                texture == null ?
                        TextureUnitBindable.EMPTY
                        :
                        new TextureUnitBindable(texture.glId())
                ,
                sampler == null ?
                        SamplerUnitBindable.EMPTY
                        :
                        new SamplerUnitBindable(sampler.getId())
        };
    }

    public @Nullable UBOBindable getUBOBindable(@Nullable GpuBufferSlice slice) {
        return slice == null ? null : getUBOBindable((GlBuffer) slice.buffer(), slice.offset(), slice.length());
    }

    public @Nullable UBOBindable getUBOBindable(@Nullable GlBuffer buffer) {
        return buffer == null ? null : new UBOBindableBase(buffer.handle());
    }

    public @Nullable UBOBindable getUBOBindable(@Nullable GlBuffer buffer, long offset, long size) {
        return buffer == null ? null : new UBOBindableRange(buffer.handle(), offset, size);
    }
}
