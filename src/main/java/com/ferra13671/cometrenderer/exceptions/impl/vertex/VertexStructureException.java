package com.ferra13671.cometrenderer.exceptions.impl.vertex;

import com.ferra13671.cometrenderer.exceptions.CometException;

public class VertexStructureException extends CometException {

    public VertexStructureException(String missingElements) {
        super("Missing elements in vertex: " + missingElements);
    }
}
