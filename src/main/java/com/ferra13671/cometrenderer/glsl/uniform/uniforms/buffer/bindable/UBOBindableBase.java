package com.ferra13671.cometrenderer.glsl.uniform.uniforms.buffer.bindable;

import com.ferra13671.cometrenderer.buffer.BufferTarget;
import org.apiguardian.api.API;
import org.lwjgl.opengl.GL31;

@API(status = API.Status.INTERNAL, since = "3.0")
public record UBOBindableBase(int bufferId) implements UBOBindable {

    @Override
    public void bind(int index) {
        GL31.glBindBufferBase(BufferTarget.UNIFORM_BUFFER.glId, index, bufferId());
    }
}
