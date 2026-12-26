package com.ferra13671.cometrenderer.minecraft;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.sampler.unit.SamplerUnitBindable;
import com.ferra13671.cometrenderer.sampler.unit.TextureUnitBindable;
import com.ferra13671.cometrenderer.sampler.unit.UnitBindable;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import lombok.experimental.UtilityClass;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.apiguardian.api.API;
import org.jetbrains.annotations.Nullable;

@API(status = API.Status.MAINTAINED, since = "3.0")
@UtilityClass
public class MinecraftEXT {

    public void draw(MeshData meshData, VertexFormat vertexFormat) {
        draw(meshData, vertexFormat, true);
    }

    public void draw(MeshData meshData, VertexFormat vertexFormat, boolean close) {
        CometRenderer.getCurrentProgram().bind();

        MeshData.DrawState drawState = meshData.drawState();
        if (drawState.vertexCount() > 0) {
            VertexBuffer vertexBuffer = vertexFormat.getImmediateDrawVertexBuffer();

            vertexBuffer.bind();
            vertexBuffer.upload(meshData);
            vertexBuffer.draw();
        }

        if (close)
            meshData.close();
    }

    public UnitBindable[] getTextureSampler(@Nullable AbstractTexture abstractTexture) {
        return new UnitBindable[]{
                abstractTexture == null ? TextureUnitBindable.EMPTY : new TextureUnitBindable(abstractTexture.getId()),
                SamplerUnitBindable.EMPTY
        };
    }
}
