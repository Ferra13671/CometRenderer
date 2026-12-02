package com.ferra13671.cometrenderer.minecraft.batch.impl;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.minecraft.CRM;
import com.ferra13671.cometrenderer.minecraft.CustomVertexAttributeTypes;
import com.ferra13671.cometrenderer.minecraft.CustomVertexFormats;
import com.ferra13671.cometrenderer.minecraft.RectColors;
import com.ferra13671.cometrenderer.minecraft.batch.AbstractPrimitiveBatch;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.attribute.VertexAttributeType;
import com.ferra13671.cometrenderer.vertex.mesh.Mesh;
import com.ferra13671.cometrenderer.vertex.mesh.MeshBuilder;
import org.apiguardian.api.API;
import org.joml.Matrix4f;

@API(status = API.Status.MAINTAINED, since = "2.2")
public class RoundedRectBatch extends AbstractPrimitiveBatch {

    public RoundedRectBatch(Runnable preDrawRunnable) {
        this();
        this.preDrawRunnable = preDrawRunnable;
    }

    public RoundedRectBatch() {
        super(Mesh.builder(DrawMode.QUADS, CustomVertexFormats.ROUNDED_RECT));
    }

    public RoundedRectBatch(int allocatorSize, Runnable preDrawRunnable) {
        this(allocatorSize);
        this.preDrawRunnable = preDrawRunnable;
    }

    public RoundedRectBatch(int allocatorSize) {
        super(Mesh.builder(allocatorSize, DrawMode.QUADS, CustomVertexFormats.ROUNDED_RECT));
    }

    protected RoundedRectBatch(MeshBuilder meshBuilder) {
        super(meshBuilder);
    }

    public RoundedRectBatch rectSized(float x, float y, float width, float height, float radius, RectColors rectColors) {
        return rectPositioned(x, y, x + width, y + height, radius, rectColors, null);
    }

    public RoundedRectBatch rectSized(float x, float y, float width, float height, float radius, RectColors rectColors, Matrix4f matrix4f) {
        return rectPositioned(x, y, x + width, y + height, radius, rectColors, matrix4f);
    }

    public RoundedRectBatch rectPositioned(float x1, float y1, float x2, float y2, float radius, RectColors rectColors) {
        return rectPositioned(x1, y1, x2, y2, radius, rectColors, null);
    }

    public RoundedRectBatch rectPositioned(float x1, float y1, float x2, float y2, float radius, RectColors rectColors, Matrix4f matrix4f) {
        float[] halfSize = {(x2 - x1) / 2, (y2 - y1) / 2};
        float[] pos = {x1 + halfSize[0], y1 + halfSize[1]};

        x1 -= 2;
        x2 += 2;
        y1 -= 2;
        y2 += 2;

        vertex(x1, y1, matrix4f)
                .attribute("Color", CustomVertexAttributeTypes.RENDER_COLOR, rectColors.x1y1Color())
                .attribute("Rect Position", VertexAttributeType.FLOAT, pos[0], pos[1])
                .attribute("Half Size", VertexAttributeType.FLOAT, halfSize[0], halfSize[1])
                .attribute("Radius", VertexAttributeType.FLOAT, radius);
        vertex(x1, y2, matrix4f)
                .attribute("Color", CustomVertexAttributeTypes.RENDER_COLOR, rectColors.x1y2Color())
                .attribute("Rect Position", VertexAttributeType.FLOAT, pos[0], pos[1])
                .attribute("Half Size", VertexAttributeType.FLOAT, halfSize[0], halfSize[1])
                .attribute("Radius", VertexAttributeType.FLOAT, radius);
        vertex(x2, y2, matrix4f)
                .attribute("Color", CustomVertexAttributeTypes.RENDER_COLOR, rectColors.x2y2Color())
                .attribute("Rect Position", VertexAttributeType.FLOAT, pos[0], pos[1])
                .attribute("Half Size", VertexAttributeType.FLOAT, halfSize[0], halfSize[1])
                .attribute("Radius", VertexAttributeType.FLOAT, radius);
        vertex(x2, y1, matrix4f)
                .attribute("Color", CustomVertexAttributeTypes.RENDER_COLOR, rectColors.x2y1Color())
                .attribute("Rect Position", VertexAttributeType.FLOAT, pos[0], pos[1])
                .attribute("Half Size", VertexAttributeType.FLOAT, halfSize[0], halfSize[1])
                .attribute("Radius", VertexAttributeType.FLOAT, radius);

        return this;
    }

    private MeshBuilder vertex(float x, float y, Matrix4f matrix4f) {
        if (matrix4f != null)
            return this.meshBuilder.vertex(matrix4f, x, y, 0);
        else return this.meshBuilder.vertex(x, y, 0);
    }

    @Override
    protected void draw() {
        CometRenderer.setCurrentProgram(CRM.getPrograms().ROUNDED_RECT);

        CometRenderer.applyShaderColorUniform();
        CRM.applyMatrixUniform();

        CometRenderer.draw(this.mesh, false);
    }
}
