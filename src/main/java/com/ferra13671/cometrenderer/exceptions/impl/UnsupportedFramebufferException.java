package com.ferra13671.cometrenderer.exceptions.impl;

import com.ferra13671.cometrenderer.exceptions.CometException;

public class UnsupportedFramebufferException extends CometException {

    public UnsupportedFramebufferException(String framebufferName, String description) {
        super(String.format("Unsupported configuration in framebuffer '%s': %s.", framebufferName, description));
    }
}
