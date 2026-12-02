package com.ferra13671.cometrenderer.minecraft.batch.impl;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.minecraft.CRM;
import com.ferra13671.cometrenderer.minecraft.CustomVertexAttributeTypes;
import com.ferra13671.cometrenderer.minecraft.CustomVertexFormats;
import com.ferra13671.cometrenderer.minecraft.RectColors;
import com.ferra13671.cometrenderer.minecraft.batch.AbstractPrimitiveBatch;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.mesh.Mesh;
import org.apiguardian.api.API;
import org.joml.Matrix4f;

@API(status = API.Status.MAINTAINED, since = "2.2")
public class ColoredRectBatch extends AbstractPrimitiveBatch {

    public ColoredRectBatch(Runnable preDrawRunnable) {
        this();
        this.preDrawRunnable = preDrawRunnable;
    }

    public ColoredRectBatch() {
        super(Mesh.builder(DrawMode.QUADS, CustomVertexFormats.POSITION_COLOR));
    }

    public ColoredRectBatch(int allocatorSize, Runnable preDrawRunnable) {
        this(allocatorSize);
        this.preDrawRunnable = preDrawRunnable;
    }

    public ColoredRectBatch(int allocatorSize) {
        super(Mesh.builder(allocatorSize, DrawMode.QUADS, CustomVertexFormats.POSITION_COLOR));
    }

    public ColoredRectBatch rectSized(float x, float y, float width, float height, RectColors rectColors) {
        return rectPositioned(x, y, x + width, y + height, rectColors);
    }

    public ColoredRectBatch rectSized(float x, float y, float width, float height, RectColors rectColors, Matrix4f matrix4f) {
        return rectPositioned(x, y, x + width, y + height, rectColors, matrix4f);
    }

    public ColoredRectBatch rectPositioned(float x1, float y1, float x2, float y2, RectColors rectColors) {
        this.meshBuilder.vertex(x1, y1, 0).attribute("Color", CustomVertexAttributeTypes.RENDER_COLOR, rectColors.x1y1Color());
        this.meshBuilder.vertex(x1, y2, 0).attribute("Color", CustomVertexAttributeTypes.RENDER_COLOR, rectColors.x1y2Color());
        this.meshBuilder.vertex(x2, y2, 0).attribute("Color", CustomVertexAttributeTypes.RENDER_COLOR, rectColors.x2y2Color());
        this.meshBuilder.vertex(x2, y1, 0).attribute("Color", CustomVertexAttributeTypes.RENDER_COLOR, rectColors.x2y1Color());

        return this;
    }

    public ColoredRectBatch rectPositioned(float x1, float y1, float x2, float y2, RectColors rectColors, Matrix4f matrix4f) {
        this.meshBuilder.vertex(matrix4f, x1, y1, 0).attribute("Color", CustomVertexAttributeTypes.RENDER_COLOR, rectColors.x1y1Color());
        this.meshBuilder.vertex(matrix4f, x1, y2, 0).attribute("Color", CustomVertexAttributeTypes.RENDER_COLOR, rectColors.x1y2Color());
        this.meshBuilder.vertex(matrix4f, x2, y2, 0).attribute("Color", CustomVertexAttributeTypes.RENDER_COLOR, rectColors.x2y2Color());
        this.meshBuilder.vertex(matrix4f, x2, y1, 0).attribute("Color", CustomVertexAttributeTypes.RENDER_COLOR, rectColors.x2y1Color());

        return this;
    }

    @Override
    protected void draw() {
        CometRenderer.setCurrentProgram(CRM.getPrograms().POSITION_COLOR);

        CometRenderer.applyShaderColorUniform();
        CRM.applyMatrixUniform();

        CometRenderer.draw(this.mesh, false);
    }
}
