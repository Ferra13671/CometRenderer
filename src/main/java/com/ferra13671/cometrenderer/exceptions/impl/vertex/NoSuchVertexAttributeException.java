package com.ferra13671.cometrenderer.exceptions.impl.vertex;

import com.ferra13671.cometrenderer.exceptions.CometException;

public class NoSuchVertexAttributeException extends CometException {

    public NoSuchVertexAttributeException(String attributeName) {
        super(String.format("Cannot find vertex attribute '%s'.", attributeName));
    }
}
