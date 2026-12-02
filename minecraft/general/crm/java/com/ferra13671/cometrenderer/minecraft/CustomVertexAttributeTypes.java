package com.ferra13671.cometrenderer.minecraft;

import com.ferra13671.cometrenderer.vertex.attribute.VertexAttributeType;
import lombok.experimental.UtilityClass;
import org.apiguardian.api.API;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;

@API(status = API.Status.MAINTAINED, since = "2.2")
@UtilityClass
public class CustomVertexAttributeTypes {

    public VertexAttributeType<RenderColor> RENDER_COLOR = VertexAttributeType.builder(RenderColor.class)
            .name("RenderColor")
            .offset(4)
            .primitivesCount(4)
            .primitivesPerAttribute(4)
            .glId(GL11.GL_FLOAT)
            .uploadConsumer(
                    (pointer, data) -> {
                        for (int i = 0; i < data.length; i++) {
                            float[] color = data[i].getColor();
                            long ptr = pointer + (16L * i);

                            MemoryUtil.memPutFloat(ptr, color[0]);
                            MemoryUtil.memPutFloat(ptr + 4L, color[1]);
                            MemoryUtil.memPutFloat(ptr + 8L, color[2]);
                            MemoryUtil.memPutFloat(ptr + 12L, color[3]);
                        }
                    }
            )
            .build();
}
