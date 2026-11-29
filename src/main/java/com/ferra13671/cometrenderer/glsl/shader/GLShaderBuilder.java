package com.ferra13671.cometrenderer.glsl.shader;

import com.ferra13671.cometrenderer.glsl.GLSLLoader;
import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.ErrorHandlers;
import com.ferra13671.cometrenderer.glsl.compiler.CometCompiler;
import com.ferra13671.cometrenderer.glsl.compiler.CompilerExtension;
import com.ferra13671.cometrenderer.glsl.compiler.GLSLFileEntry;
import com.ferra13671.cometrenderer.glsl.uniform.GLUniform;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.utils.Builder;
import com.ferra13671.cometrenderer.utils.GLCapabilities;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import com.ferra13671.cometrenderer.utils.tag.Tag;
import lombok.NonNull;
import org.apiguardian.api.API;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

@API(status = API.Status.MAINTAINED, since = "3.0")
public class GLShaderBuilder<T> extends Builder<GLShader> {
    private final Registry registry = new Registry();
    private final GLSLLoader<T> loader;
    private GLSLFileEntry entry;
    private ShaderType type;
    private Consumer<GLShaderBuilder<T>> beforeBuildConsumer;

    GLShaderBuilder(GLSLLoader<T> loader) {
        super("shader");

        this.loader = loader;
        this.registry.setImmutable(CometTags.UNIFORMS, new HashMap<>());
        this.registry.setImmutable(CometTags.TAGS_TO_COPY, new ArrayList<>() {{
            add(CometTags.UNIFORMS);
        }});

        for (CompilerExtension extension : CometCompiler.getExtensions())
            extension.onCreateGLSLBuilder(this.registry);
    }

    @NonNull
    public GLShaderBuilder<T> info(String name, T shaderPath, ShaderType type) {
        return info(GLSLFileEntry.load(name, this.loader, shaderPath), type);
    }

    @NonNull
    public GLShaderBuilder<T> info(GLSLFileEntry entry, ShaderType type) {
        if (!GLCapabilities.supportsShader(type))
            ErrorHandlers.onUnsupportedShader(type);

        this.entry = entry;
        this.type = type;

        return this;
    }

    public <S> GLShaderBuilder<T> tag(@NonNull Tag<S> tag, S value) {
        return tag(tag, value, false);
    }

    @API(status = API.Status.MAINTAINED, since = "3.1")
    public <S> GLShaderBuilder<T> tag(@NonNull Tag<S> tag, S value, boolean saveAfterBuild) {
        this.registry.set(tag, value);

        if (saveAfterBuild)
            this.registry.get(CometTags.TAGS_TO_COPY).ifPresent(l -> {
                if (!l.contains(tag))
                    l.add(tag);
            });

        return this;
    }

    @API(status = API.Status.MAINTAINED, since = "2.5")
    public <S> S getFromTag(Tag<S> tag) {
        return this.registry.get(tag).orElseThrow();
    }

    @API(status = API.Status.MAINTAINED, since = "3.1")
    public <S> Optional<S> getFromTagOptional(Tag<S> tag) {
        return this.registry.get(tag);
    }

    @API(status = API.Status.MAINTAINED, since = "3.1")
    public GLShaderBuilder<T> beforeBuildConsumer(Consumer<GLShaderBuilder<T>> consumer) {
        this.beforeBuildConsumer = consumer;

        return this;
    }

    @NonNull
    public <S extends GLUniform> GLShaderBuilder<T> uniform(String name, UniformType<S> uniformType) {
        Map<String, UniformType<?>> uniforms = this.registry.get(CometTags.UNIFORMS).orElseThrow();

        if (uniforms.containsKey(name))
            ErrorHandlers.onDoubleUniformAddition(name);

        uniforms.put(name, uniformType);
        return this;
    }

    @NonNull
    public GLShaderBuilder<T> sampler(String name) {
        uniform(name, UniformType.SAMPLER);
        return this;
    }

    @Override
    public GLShader build() {
        if (this.beforeBuildConsumer != null)
            this.beforeBuildConsumer.accept(this);

        assertNotNull(this.entry, "info");
        assertNotNull(this.type, "info");

        return CometCompiler.compileShader(this.entry, this.type, this.registry);
    }
}
