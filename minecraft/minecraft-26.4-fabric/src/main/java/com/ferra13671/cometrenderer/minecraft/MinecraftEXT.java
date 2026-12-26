package com.ferra13671.cometrenderer.minecraft;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.buffer.bindable.UBOBindable;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.buffer.bindable.UBOBindableBase;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.buffer.bindable.UBOBindableRange;
import com.ferra13671.cometrenderer.sampler.unit.SamplerUnitBindable;
import com.ferra13671.cometrenderer.sampler.unit.TextureUnitBindable;
import com.ferra13671.cometrenderer.sampler.unit.UnitBindable;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.MeshData;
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
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

@API(status = API.Status.MAINTAINED, since = "3.0")
@UtilityClass
public class MinecraftEXT {

    public void draw(MeshData meshData) {
        draw(meshData, true);
    }

    public void draw(MeshData meshData, boolean close) {
        CometRenderer.getCurrentProgram().bind();

        MeshData.DrawState drawState = meshData.drawState();
        if (drawState.indexCount() > 0) {
            RenderSystem.AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(drawState.primitiveTopology());
            GpuBuffer indexBuffer = shapeIndexBuffer.getBuffer(drawState.indexCount());
            IndexType indexType = shapeIndexBuffer.type();

            GpuBuffer vertexBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "CometRenderer vertex mesh",
                    GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST,
                    meshData.vertexBuffer()
            );

            int previousVao = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
            int vao = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(vao);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, ((GlBuffer) vertexBuffer).handle());
            GL20.glEnableVertexAttribArray(0);
            GL30.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, 12, 0L);
            GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, ((GlBuffer) indexBuffer).handle());
            GL11.glDrawElements(
                    GlConst.toGl(drawState.primitiveTopology()),
                    drawState.indexCount(),
                    GlConst.toGl(indexType),
                    0L
            );
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
            GL30.glBindVertexArray(previousVao);
            GL30.glDeleteVertexArrays(vao);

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
