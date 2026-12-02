package com.ferra13671.cometrenderer.exceptions.impl.vertex;

import com.ferra13671.cometrenderer.exceptions.CometException;

public class VertexStructureException extends CometException {

    public VertexStructureException(String missingAttributes) {
        super("Missing attributes in vertex: " + missingAttributes);
    }
}
