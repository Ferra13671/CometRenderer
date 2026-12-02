package com.ferra13671.cometrenderer.exceptions.impl.vertex;

import com.ferra13671.cometrenderer.exceptions.CometException;
import com.ferra13671.cometrenderer.vertex.attribute.VertexAttributeType;

public class IllegalVertexAttributeStructureException extends CometException {

    public IllegalVertexAttributeStructureException(VertexAttributeType<?> type, String reason) {
        super(String.format("Vertex attribute type '%s' do not match the condition:\n  %s.", type.name(), reason));
    }
}
