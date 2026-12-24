package com.ferra13671.cometrenderer.exceptions.impl;

import com.ferra13671.cometrenderer.exceptions.CometException;

public class LoadGLSLContentException extends CometException {

    public LoadGLSLContentException(Exception e) {
        super("Cannot load GLSL content. Reason: ".concat(e.getMessage()));
    }
}
