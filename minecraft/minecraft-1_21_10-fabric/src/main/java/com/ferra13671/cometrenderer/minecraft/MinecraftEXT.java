package com.ferra13671.cometrenderer.minecraft;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.BufferTarget;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.buffer.bindable.UBOBindable;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.buffer.bindable.UBOBindableBase;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.buffer.bindable.UBOBindableRange;
import com.ferra13671.cometrenderer.minecraft.mixins.IGlBuffer;
import com.ferra13671.cometrenderer.sampler.unit.SamplerUnitBindable;
import com.ferra13671.cometrenderer.sampler.unit.TextureUnitBindable;
import com.ferra13671.cometrenderer.sampler.unit.UnitBindable;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.opengl.GlBuffer;
import com.mojang.blaze3d.opengl.GlConst;
import com.mojang.blaze3d.opengl.GlDevice;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import lombok.experimental.UtilityClass;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.apiguardian.api.API;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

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
            RenderSystem.AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(drawState.mode());

            GpuBuffer vertexBuffer = RenderSystem.getDevice().createBuffer(() -> "CometRenderer vertex mesh", 40, meshData.vertexBuffer());
            GpuBuffer indexBuffer = shapeIndexBuffer.getBuffer(drawState.indexCount());
            VertexFormat.IndexType indexType = shapeIndexBuffer.type();

            ((GlDevice) RenderSystem.getDevice()).vertexArrayCache().bindVertexArray(
                    vertexFormat,
                    (GlBuffer) vertexBuffer
            );
            CometRenderer.getDevice().getPipelineStateManager().bindBuffer(
                    BufferTarget.ELEMENT_ARRAY_BUFFER,
                    ((IGlBuffer) indexBuffer)._getHandle()
            );

            GL11.glDrawElements(
                    GlConst.toGl(drawState.mode()),
                    drawState.indexCount(),
                    GlConst.toGl(indexType),
                    0
            );

            vertexBuffer.close();
        }

        if (close)
            meshData.close();
    }

    public UnitBindable[] getTextureSampler(@Nullable AbstractTexture abstractTexture) {
        return abstractTexture == null ?
                new UnitBindable[]{
                        TextureUnitBindable.EMPTY,
                        SamplerUnitBindable.EMPTY
                }
                :
                getTextureSampler((GlTexture) abstractTexture.getTexture());
    }

    public UnitBindable[] getTextureSampler(@Nullable GlTexture texture) {
        return new UnitBindable[]{
                texture == null ?
                        TextureUnitBindable.EMPTY
                        :
                        new MinecraftTextureUnitBindable(texture)
                ,
                SamplerUnitBindable.EMPTY
        };
    }

    public @Nullable UBOBindable getUBOBindable(@Nullable GpuBufferSlice slice) {
        return slice == null ? null : getUBOBindable((GlBuffer) slice.buffer(), slice.offset(), slice.length());
    }

    public @Nullable UBOBindable getUBOBindable(@Nullable GlBuffer buffer) {
        return buffer == null ? null : new UBOBindableBase(((IGlBuffer) buffer)._getHandle());
    }

    public @Nullable UBOBindable getUBOBindable(@Nullable GlBuffer buffer, long offset, long size) {
        return buffer == null ? null : new UBOBindableRange(((IGlBuffer) buffer)._getHandle(), offset, size);
    }

    private record MinecraftTextureUnitBindable(GlTexture texture) implements UnitBindable {

        @Override
        public void bind(int unit) {
            CometRenderer.getDevice().getPipelineStateManager().bindTexture(unit, texture().glId());
            texture().flushModeChanges((texture().usage() & 16) != 0 ? GL13.GL_TEXTURE_CUBE_MAP : GL11.GL_TEXTURE_2D);
        }
    }
}
