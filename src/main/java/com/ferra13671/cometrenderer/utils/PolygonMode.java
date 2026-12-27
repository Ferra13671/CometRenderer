package com.ferra13671.cometrenderer.utils;

import lombok.AllArgsConstructor;
import org.apiguardian.api.API;
import org.lwjgl.opengl.GL11;

@AllArgsConstructor
@API(status = API.Status.MAINTAINED, since = "3.1")
public enum PolygonMode {
    Point(GL11.GL_POINT),
    Line(GL11.GL_LINE),
    Fill(GL11.GL_FILL);

    public final int glId;
}
