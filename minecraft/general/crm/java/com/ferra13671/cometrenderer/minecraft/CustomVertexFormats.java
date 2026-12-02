package com.ferra13671.cometrenderer.minecraft;

import com.ferra13671.cometrenderer.vertex.attribute.VertexAttributeType;
import com.ferra13671.cometrenderer.vertex.format.VertexFormat;
import com.ferra13671.cometrenderer.vertex.format.VertexFormatType;import lombok.experimental.UtilityClass;
import org.apiguardian.api.API;

@API(status = API.Status.MAINTAINED, since = "2.2")
@UtilityClass
public class CustomVertexFormats {

    public VertexFormat POSITION_COLOR = VertexFormat.builder(VertexFormatType.PerVertex)
            .attribute("Color", CustomVertexAttributeTypes.RENDER_COLOR, 1)
            .build();

    public VertexFormat POSITION_TEXTURE_COLOR = CustomVertexFormats.POSITION_COLOR.toBuilder()
            .attribute(1, "Texture", VertexAttributeType.FLOAT, 2)
            .build();

    public VertexFormat ROUNDED_RECT = CustomVertexFormats.POSITION_COLOR.toBuilder()
            .attribute("Rect Position", VertexAttributeType.FLOAT, 2)
            .attribute("Half Size", VertexAttributeType.FLOAT, 2)
            .attribute("Radius", VertexAttributeType.FLOAT, 1)
            .build();

    public VertexFormat ROUNDED_BLUR = VertexFormat.builder(VertexFormatType.PerVertex)
            .attribute("Rect Position", VertexAttributeType.FLOAT, 2)
            .attribute("Half Size", VertexAttributeType.FLOAT, 2)
            .attribute("Radius", VertexAttributeType.FLOAT, 1)
            .build();

    public VertexFormat ROUNDED_TEXTURE = CustomVertexFormats.ROUNDED_RECT.toBuilder()
            .attribute(1, "Texture", VertexAttributeType.FLOAT, 2)
            .build();
}
