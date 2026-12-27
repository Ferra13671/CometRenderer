package com.ferra13671.cometrenderer.utils;

import lombok.AllArgsConstructor;
import org.apiguardian.api.API;
import org.lwjgl.opengl.GL11;

@AllArgsConstructor
@API(status = API.Status.MAINTAINED, since = "3.1")
public enum FrontFace {
    Clockwise(GL11.GL_CW),
    CounterClockwise(GL11.GL_CCW);

    public final int glId;
}
