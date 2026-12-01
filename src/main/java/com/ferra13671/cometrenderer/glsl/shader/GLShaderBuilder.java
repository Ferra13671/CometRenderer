package com.ferra13671.cometrenderer.glsl.shader;

import com.ferra13671.cometrenderer.Warnings;
import com.ferra13671.cometrenderer.glsl.GLSLLoader;
import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.Exceptions;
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
public class GLShaderBuilder extends Builder<GLShader> {
    private static final Tag<GLSLLoader<?>> GLSL_LOADER = new Tag<>("glsl-loader");

    private final Registry registry = new Registry();
    private GLSLFileEntry entry;
    private ShaderType type;
    private Consumer<GLShaderBuilder> beforeBuildConsumer;

    GLShaderBuilder(GLSLLoader<?> loader) {
        super("shader");

        if (loader != null)
            this.registry.setImmutable(GLSL_LOADER, loader);

        this.registry.setImmutable(CometTags.UNIFORMS, new HashMap<>());
        this.registry.setImmutable(CometTags.TAGS_TO_COPY, new ArrayList<>() {{
            add(CometTags.UNIFORMS);
        }});

        for (CompilerExtension extension : CometCompiler.getExtensions())
            extension.onCreateGLSLBuilder(this.registry);
    }

    @API(status = API.Status.DEPRECATED, since = "3.1")
    @Deprecated(forRemoval = true)
    public <T> GLShaderBuilder info(@NonNull String name, @NonNull T shaderPath, @NonNull ShaderType type) {
        GLSLLoader<?> loader = this.registry.get(GLSL_LOADER).orElse(null);
        assertNotNull(loader, "glsl loader");

        return info(name, (GLSLLoader<T>) loader, shaderPath, type);
    }

    @API(status = API.Status.MAINTAINED)
    public <T> GLShaderBuilder info(@NonNull String name, @NonNull GLSLLoader<T> loader, @NonNull T shaderPath, @NonNull ShaderType type) {
        return info(GLSLFileEntry.load(name, loader, shaderPath), type);
    }

    public GLShaderBuilder info(@NonNull GLSLFileEntry entry, @NonNull ShaderType type) {
        if (!GLCapabilities.supportsShader(type))
            throw Exceptions.unsupportedShader(type);

        this.entry = entry;
        this.type = type;

        return this;
    }

    public <S> GLShaderBuilder tag(@NonNull Tag<S> tag, S value) {
        return tag(tag, value, false);
    }

    @API(status = API.Status.MAINTAINED, since = "3.1")
    public <S> GLShaderBuilder tag(@NonNull Tag<S> tag, S value, boolean saveAfterBuild) {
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
    public GLShaderBuilder beforeBuildConsumer(Consumer<GLShaderBuilder> consumer) {
        this.beforeBuildConsumer = consumer;

        return this;
    }

    @NonNull
    public <S extends GLUniform> GLShaderBuilder uniform(String name, UniformType<S> uniformType) {
        Map<String, UniformType<?>> uniforms = this.registry.get(CometTags.UNIFORMS).orElseThrow();

        if (uniforms.containsKey(name))
            Warnings.onDoubleUniformAddition(name);

        uniforms.put(name, uniformType);
        return this;
    }

    @NonNull
    public GLShaderBuilder sampler(String name) {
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
