package com.ferra13671.cometrenderer.vertex.format;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.Exceptions;
import com.ferra13671.cometrenderer.utils.Builder;
import com.ferra13671.cometrenderer.vertex.attribute.VertexAttributeType;
import com.ferra13671.cometrenderer.utils.Pair;
import org.apiguardian.api.API;

import java.util.ArrayList;
import java.util.List;

/**
 * Сборщик вершинного формата.
 *
 * @see VertexFormat
 */
@API(status = API.Status.MAINTAINED, since = "1.4")
public final class VertexFormatBuilder extends Builder<VertexFormat> {
    private final VertexFormatType type;
    /** Список атрибутов вершин. **/
    private final List<Pair<VertexAttributeType<?>, Integer>> attributesInfo = new ArrayList<>();
    /** Список имен атрибутов вершин. **/
    private final List<String> attributeNames = new ArrayList<>();

    @API(status = API.Status.INTERNAL)
    VertexFormatBuilder(VertexFormatType type) {
        super("vertex format");

        this.type = type;
    }

    public VertexFormatBuilder attribute(String name, VertexAttributeType<?> type, int count) {
        return attribute(this.attributesInfo.size(), name, type, count);
    }

    public VertexFormatBuilder attribute(int position, String name, VertexAttributeType<?> type, int count) {
        this.attributeNames.add(position, name);
        this.attributesInfo.add(position, new Pair<>(type, count));

        int maxAttributes = CometRenderer.getRegistry().get(CometTags.MAX_VERTEX_ATTRIBUTES).orElseThrow();
        if (this.attributesInfo.size() > maxAttributes)
            throw Exceptions.vertexFormatOverflow(maxAttributes);

        return this;
    }

    public VertexFormatBuilder removeAttribute(String name) {
        for (int i = 0; i < this.attributeNames.size(); i++) {
            if (this.attributeNames.get(i).equals(name)) {
                this.attributeNames.remove(i);
                this.attributesInfo.remove(i);

                i--;
            }
        }

        return this;
    }

    @Override
    public VertexFormat build() {
        return new VertexFormat(this.type, this.attributesInfo, this.attributeNames);
    }
}
