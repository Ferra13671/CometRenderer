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
 * Сборщик программы ({@link GLProgram}).
 * <p>
 * <b>Назначение.</b> Собирает шейдеры, объявляет униформы/семплеры,
 * применяет {@link GLProgramSnippet сниппеты}, и через
 * {@link CometCompiler#compileProgram} создаёт слинкованную программу.
 * <p>
 * <b>Типичное использование.</b>
 * <pre>{@code
 * GLProgram program = GLProgram.builder()
 *         .name("my_program")
 *         .shader(vertexShader)
 *         .shader(fragmentShader)
 *         .uniform("proj", UniformType.MATRIX4)
 *         .sampler("tex")
 *         .build();
 * }</pre>
 * <p>
 * <b>Сниппеты.</b> В конструктор передаются {@link GLProgramSnippet} —
 * заранее собранные «фрагменты программы» (наборы шейдеров, униформ, тегов),
 * которые применяются к билдеру до того, как пользователь начал что-либо
 * добавлять. Часто используются для общих вещей вроде глобального
 * {@link com.ferra13671.cometrenderer.CometRenderer#getColorSnippet()
 * color-сниппета}. Сниппеты могут быть вложенными (сниппет внутри сниппета).
 * <p>
 * <b>Шейдеры.</b> {@link #shader(GLShader)} добавляет шейдер в программу.
 * Для одного {@link ShaderType} допускается один шейдер — при повторной
 * попытке добавления пишется предупреждение и шейдер перезаписывается.
 * <p>
 * <b>Требования при сборке.</b> {@link #build()} требует:
 * <ul>
 *     <li>заданное имя программы ({@link #name(String)});</li>
 *     <li>либо {@link ShaderType#Compute} шейдер (для compute-программ),
 *         либо оба — {@link ShaderType#Vertex} и {@link ShaderType#Fragment}.</li>
 * </ul>
 * Если требования не выполнены — бросается
 * {@link com.ferra13671.cometrenderer.exceptions.impl.IllegalBuilderArgumentException}.
 * <p>
 * <b>Сниппет из текущего состояния.</b> {@link #buildSnippet()} создаёт
 * {@link GLProgramSnippet}, захватывающий текущее содержимое реестра билдера
 * (копия — дальнейшие изменения билдера на сниппет не влияют). Удобно для
 * повторного использования конфигурации в нескольких программах.
 * <p>
 * <b>Потокобезопасность.</b> Не потокобезопасен.
 *
 * @see GLProgram
 * @see GLProgramSnippet
 * @see GLShader
 * @see CometCompiler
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
     * Устанавливает имя программы.
     * <p>
     * Имя обязательно должно быть задано до {@link #build()} (используется
     * в сообщениях об ошибках компиляции/линковки и для отладки). Если
     * передать {@code null} — вызов игнорируется (имя не меняется).
     *
     * @param name имя программы.
     * @return этот builder.
     */
    public GLProgramBuilder name(String name) {
        if (name != null)
            this.registry.set(CometTags.NAME, name);

        return this;
    }

    /**
     * Добавляет шейдер в программу.
     * <p>
     * Для одного {@link ShaderType} допускается один шейдер — при повторной
     * попытке добавления шейдера того же типа пишется предупреждение
     * ({@link Warnings#onDoubleShaderAddition}); новый шейдер перезаписывает
     * старый.
     * <p>
     * Шейдеры, добавленные сюда, аттачатся к программе при сборке
     * ({@link CometCompiler#compileProgram}) и участвуют в линковке.
     *
     * @param shader шейдер.
     * @return этот builder.
     *
     * @throws NullPointerException если {@code shader == null}.
     */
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

    /**
     * Прикрепляет тег к билдеру.
     *
     * @param tag тег.
     * @param value значение.
     * @return этот builder.
     * @param <S> тип значения.
     *
     * @throws NullPointerException если {@code tag == null}.
     */
    public @NotNull <S> GLProgramBuilder tag(@NotNull Tag<S> tag, S value) {
        Objects.requireNonNull(tag, "tag");

        this.registry.set(tag, value);

        return this;
    }

    /**
     * Возвращает значение тега из билдера.
     *
     * @param tag тег.
     * @return значение.
     * @param <S> тип значения.
     *
     * @throws java.util.NoSuchElementException если тег отсутствует.
     */
    @API(status = API.Status.MAINTAINED, since = "2.5")
    public @NotNull <S> S getFromTag(Tag<S> tag) {
        return this.registry.get(tag).orElseThrow();
    }

    /**
     * Возвращает значение тега из билдера, если оно присутствует.
     *
     * @param tag тег.
     * @return значение, либо {@link Optional#empty()}.
     * @param <S> тип значения.
     */
    @API(status = API.Status.MAINTAINED, since = "3.1")
    public @NotNull <S> Optional<S> getFromTagOptional(Tag<S> tag) {
        return this.registry.get(tag);
    }

    /**
     * Устанавливает callback, выполняемый непосредственно перед сборкой
     * ({@link #build()}).
     * <p>
     * Полезно для добавления тегов/униформ/шейдеров в зависимости от
     * состояния других полей билдера или внешних условий.
     *
     * @param consumer callback.
     * @return этот builder.
     */
    @API(status = API.Status.MAINTAINED, since = "3.1")
    public @NotNull GLProgramBuilder beforeBuildConsumer(Consumer<GLProgramBuilder> consumer) {
        this.beforeBuildConsumer = consumer;

        return this;
    }

    /**
     * Объявляет униформу программы.
     * <p>
     * Не создаёт униформу немедленно — регистрирует её имя и тип в реестре
     * программы. При линковке ({@link CometCompiler#compileProgram})
     * объединяется список: сначала униформы шейдеров (в порядке добавления
     * шейдеров), затем униформы программы.
     * <p>
     * Повторное добавление с тем же именем — предупреждение через
     * {@link Warnings#onDoubleUniformAddition(String)}; новое значение
     * перезаписывает старое.
     * <p>
     * <b>Порядок семплеров.</b> Для семплеров (см. {@link #sampler(String)})
     * порядок объявления определяет unit при линковке: семплеры шейдеров
     * получают unit'ы первыми (в порядке шейдеров), затем — семплеры
     * программы.
     *
     * @param name имя униформы.
     * @param uniformType тип униформы.
     * @return этот builder.
     * @param <S> тип униформы.
     *
     * @throws NullPointerException если {@code name == null} или
     *         {@code uniformType == null}.
     *
     * @see GLUniform
     * @see UniformType
     * @see #sampler(String)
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
     * Объявляет семплер программы.
     * <p>
     * Эквивалентно {@code uniform(name, UniformType.SAMPLER)}.
     *
     * @param name имя семплера.
     * @return этот builder.
     *
     * @throws NullPointerException если {@code name == null}.
     *
     * @see #uniform(String, UniformType)
     */
    @NonNull
    public @NotNull GLProgramBuilder sampler(@NotNull String name) {
        Objects.requireNonNull(name, "name");

        uniform(name, UniformType.SAMPLER);
        return this;
    }

    /**
     * Собирает программу.
     * <p>
     * Перед сборкой вызывает {@link #beforeBuildConsumer} (если задан).
     * Проверяет требования:
     * <ul>
     *     <li>имя программы ({@code NAME}) задано;</li>
     *     <li>есть либо {@link ShaderType#Compute} шейдер, либо оба —
     *         {@link ShaderType#Vertex} и {@link ShaderType#Fragment}.</li>
     * </ul>
     * Если требования не выполнены — бросается
     * {@link com.ferra13671.cometrenderer.exceptions.impl.IllegalBuilderArgumentException}.
     * <p>
     * Сборка делегируется в {@link CometCompiler#compileProgram}; при ошибке
     * компиляции/линковки программа удаляется из графического API (не течёт)
     * и бросается
     * {@link com.ferra13671.cometrenderer.exceptions.impl.compile.CompileProgramException}.
     *
     * @return скомпилированная программа.
     *
     * @throws RuntimeException если требования не выполнены или компиляция
     *         не удалась.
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
     * Создаёт {@link GLProgramSnippet} из текущего состояния билдера.
     * <p>
     * Сниппет получает <b>копию</b> реестра (новый {@link Registry}) —
     * дальнейшие изменения этого билдера (добавление шейдеров, униформ,
     * тегов) не влияют на созданный сниппет. Это позволяет безопасно
     * переиспользовать сниппет в нескольких программах.
     * <p>
     * <b>Внимание:</b> имя программы, шейдеры, униформы и теги, попавшие в
     * сниппет, будут применены к любой программе, к которой подключён этот
     * сниппет (см. {@link GLProgram#builder(GLProgramSnippet...)}). Если
     * сниппет должен добавлять только униформы/теги (без шейдеров и имени) —
     * не задавайте их в билдере до вызова {@code buildSnippet()}, либо
     * создайте отдельный «чистый» билдер для сниппета.
     *
     * @return новый сниппет.
     *
     * @see GLProgramSnippet
     * @see GLProgram#builder(GLProgramSnippet...)
     */
    public GLProgramSnippet buildSnippet() {
        return new GLProgramSnippet(new Registry(this.registry));
    }
}