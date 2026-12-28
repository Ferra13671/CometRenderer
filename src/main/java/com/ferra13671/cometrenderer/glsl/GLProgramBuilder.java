package com.ferra13671.cometrenderer.glsl;

import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.Exceptions;
import com.ferra13671.cometrenderer.Warnings;
import com.ferra13671.cometrenderer.glsl.compiler.CometCompiler;
import com.ferra13671.cometrenderer.glsl.compiler.CompilerExtension;
import com.ferra13671.cometrenderer.glsl.shader.GLShader;
import com.ferra13671.cometrenderer.utils.Builder;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import com.ferra13671.cometrenderer.utils.tag.Tag;
import com.ferra13671.cometrenderer.glsl.shader.ShaderType;
import com.ferra13671.cometrenderer.glsl.uniform.GLUniform;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import lombok.NonNull;
import org.apiguardian.api.API;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Сборщик программы.
 *
 * @see GLProgram
 */
@API(status = API.Status.MAINTAINED, since = "1.1")
public class GLProgramBuilder extends Builder<GLProgram> {
    private final Registry registry = new Registry();
    private Consumer<GLProgramBuilder> beforeBuildConsumer;

    @API(status = API.Status.INTERNAL)
    GLProgramBuilder(GLProgramSnippet... snippets) {
        super("program");

        this.registry.setImmutable(CometTags.COMPILED_SHADERS, new LinkedHashMap<>());
        this.registry.setImmutable(CometTags.UNIFORMS, new LinkedHashMap<>());
        this.registry.setImmutable(CometTags.SNIPPETS, snippets);

        for (GLProgramSnippet snippet : snippets)
            snippet.applyTo(this);

        for (CompilerExtension extension : CometCompiler.getExtensions())
            extension.onCreateGLSLBuilder(this.registry);
    }

    /**
     * Устанавливает имя программе.
     *
     * @param name имя программы.
     * @return сборщик программы.
     */
    public GLProgramBuilder name(String name) {
        if (name != null)
            this.registry.set(CometTags.NAME, name);

        return this;
    }

    @API(status = API.Status.MAINTAINED, since = "3.0")
    public @NotNull GLProgramBuilder shader(@NotNull GLShader shader) {
        Objects.requireNonNull(shader, "shader");

        Map<ShaderType, GLShader> compiledShaders = this.registry.get(CometTags.COMPILED_SHADERS).orElseThrow();
        ShaderType shaderType = shader.getShaderType();

        String containsShaderName = compiledShaders.containsKey(shaderType) ? compiledShaders.get(shaderType).getName() : null;
        if (containsShaderName != null)
            Warnings.onDoubleShaderAddition(shader.getName(), shaderType, containsShaderName);

        compiledShaders.put(shader.getShaderType(), shader);
        return this;
    }

    public @NotNull <S> GLProgramBuilder tag(@NotNull Tag<S> tag, S value) {
        Objects.requireNonNull(tag, "tag");

        this.registry.set(tag, value);

        return this;
    }

    @API(status = API.Status.MAINTAINED, since = "2.5")
    public @NotNull <S> S getFromTag(Tag<S> tag) {
        return this.registry.get(tag).orElseThrow();
    }

    @API(status = API.Status.MAINTAINED, since = "3.1")
    public @NotNull <S> Optional<S> getFromTagOptional(Tag<S> tag) {
        return this.registry.get(tag);
    }

    @API(status = API.Status.MAINTAINED, since = "3.1")
    public @NotNull GLProgramBuilder beforeBuildConsumer(Consumer<GLProgramBuilder> consumer) {
        this.beforeBuildConsumer = consumer;

        return this;
    }

    /**
     * Добавляет униформу программе.
     *
     * @param name имя униформы.
     * @param uniformType тип униформы
     * @return сборщик программы.
     * @param <S> униформа.
     *
     * @see GLUniform
     */
    @NonNull
    public @NotNull <S extends GLUniform> GLProgramBuilder uniform(@NotNull String name, @NotNull UniformType<S> uniformType) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(uniformType, "uniform type");

        Map<String, UniformType<?>> uniforms = this.registry.get(CometTags.UNIFORMS).orElseThrow();

        if (uniforms.containsKey(name))
            Warnings.onDoubleUniformAddition(name);

        uniforms.put(name, uniformType);
        return this;
    }

    /**
     * Добавляет семплер программе.
     *
     * @param name имя семплера.
     * @return сборщик программы.
     */
    @NonNull
    public @NotNull GLProgramBuilder sampler(@NotNull String name) {
        Objects.requireNonNull(name, "name");

        uniform(name, UniformType.SAMPLER);
        return this;
    }

    /**
     * Собирает все данные в сборщике в целостную программу.
     *
     * @return программа, скомпилированная сборщиком.
     */
    @Override
    public GLProgram build() {
        if (this.beforeBuildConsumer != null)
            this.beforeBuildConsumer.accept(this);

        assertNotNull(this.registry, CometTags.NAME);

        Map<ShaderType, GLShader> compiledShaders = this.registry.get(CometTags.COMPILED_SHADERS).orElseThrow();

        if (!compiledShaders.containsKey(ShaderType.Compute)) {
            if (!compiledShaders.containsKey(ShaderType.Vertex))
                throw Exceptions.illegalBuilderArgument(String.format("Missing vertex shader in program '%s'.", this.registry.get(CometTags.NAME).orElseThrow()));
            if (!compiledShaders.containsKey(ShaderType.Fragment))
                throw Exceptions.illegalBuilderArgument(String.format("Missing fragment shader in program '%s'.", this.registry.get(CometTags.NAME).orElseThrow()));
        }
        return CometCompiler.compileProgram(this.registry);
    }

    /**
     * Собирает все данные в сборщике в новый фрагмент программы.
     * После создания фрагмента сборщик можно продолжить использовать.
     *
     * @return новый фрагмент программы.
     */
    public GLProgramSnippet buildSnippet() {
        return new GLProgramSnippet(new Registry(this.registry));
    }
}
