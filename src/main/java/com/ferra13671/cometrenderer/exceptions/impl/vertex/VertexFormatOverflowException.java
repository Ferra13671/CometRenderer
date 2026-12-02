package com.ferra13671.cometrenderer.exceptions.impl.vertex;

import com.ferra13671.cometrenderer.exceptions.CometException;

public class VertexFormatOverflowException extends CometException {

    public VertexFormatOverflowException(int maxAttributes) {
        super(String.format("Amount of attributes in VertexFormat cannot be greater than the maximum allowed amount ('%s').", maxAttributes));
    }
}
