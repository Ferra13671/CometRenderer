package com.ferra13671.cometrenderer.glsl;

import com.ferra13671.cometrenderer.glsl.uniform.GLUniform;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.SamplerUniform;
import com.ferra13671.cometrenderer.utils.Bindable;
import org.apiguardian.api.API;

import java.io.Closeable;
import java.util.function.Consumer;

@API(status = API.Status.MAINTAINED, since = "3.1")
public interface Program extends Bindable, Closeable {

    String getName();

    int getId();

    <T extends GLUniform> T getUniform(String name, UniformType<T> type);

    <T extends GLUniform> T getUniformNullable(String name, UniformType<T> type);

    <T extends GLUniform> void consumeIfUniformPresent(String name, UniformType<T> type, Consumer<T> consumer);

    SamplerUniform getSampler(int samplerId);

    SamplerUniform getSamplerNullable(int samplerId);

    void consumerIfSamplerPresent(int samplerId, Consumer<SamplerUniform> consumer);

    @API(status = API.Status.MAINTAINED, since = "3.1")
    boolean isClosed();
}
