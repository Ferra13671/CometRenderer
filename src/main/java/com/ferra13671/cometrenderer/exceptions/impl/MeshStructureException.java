package com.ferra13671.cometrenderer.exceptions.impl;

import com.ferra13671.cometrenderer.exceptions.CometException;
import org.apiguardian.api.API;

@API(status = API.Status.MAINTAINED, since = "3.1")
public class MeshStructureException extends CometException {

    public MeshStructureException(String message) {
        super(message);
    }
}
