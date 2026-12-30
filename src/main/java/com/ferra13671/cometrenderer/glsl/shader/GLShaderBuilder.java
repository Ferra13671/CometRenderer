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

import java.util.*;
import java.util.function.Consumer;

/**
 * Сборщик шейдера ({@link GLShader}).
 * <p>
 * <b>Назначение.</b> Задаёт источник и тип шейдера, объявляет униформы и
 * семплеры (метаданные для компилятора), позволяет прикрепить теги и
 * выполнить подготовительную логику через {@link #beforeBuildConsumer}.
 * После этого {@link #build()} компилирует шейдер через
 * {@link CometCompiler#compileShader}.
 * <p>
 * <b>Типичное использование.</b>
 * <pre>{@code
 * GLShader shader = GLShader.builder()
 *         .info("my_vs", GLSLLoader.STRING, source, ShaderType.Vertex)
 *         .uniform("proj", UniformType.MATRIX4)
 *         .build();
 * }</pre>
 * <p>
 * <b>Источник.</b> Указывается через один из методов {@code info(...)}:
 * <ul>
 *     <li>{@code info(name, loader, path, type)} — основной путь (загрузчик
 *         передаётся явно, не хранится в состоянии билдера);</li>
 *     <li>{@code info(GLSLFileEntry, type)} — для заранее загруженного
 *         {@link GLSLFileEntry} (полезно при переиспользовании исходника);</li>
 *     <li>{@code info(name, path, type)} — deprecated; использует загрузчик,
 *         переданный в {@code GLShader.builder(loader)}.</li>
 * </ul>
 * При вызове {@code info} с {@code ShaderType}, не поддерживаемым
 * графическим API, бросается
 * {@link com.ferra13671.cometrenderer.exceptions.impl.UnsupportedShaderException}.
 * <p>
 * <b>Униформы и семплеры.</b> Методы {@link #uniform} и {@link #sampler} не
 * создают униформы немедленно — они только регистрируют объявление типа в
 * реестре шейдера. При линковке программы ({@link CometCompiler#compileProgram})
 * объединённый список (униформы шейдеров в порядке их добавления, затем
 * униформы программы) используется для создания {@code GLUniform}-объектов
 * и назначения семплерам unit'ов. Поэтому порядок объявления семплеров в
 * шейдере важен.
 * <p>
 * <b>Теги.</b> {@link #tag(Tag, Object, boolean)}: при {@code saveAfterBuild = true}
 * тег копируется в итоговый реестр шейдера (полезно, например, для передачи
 * метаданных в {@link CompilerExtension#processCompile}). Обычный тег живёт
 * только в билдере.
 * <p>
 * <b>Потокобезопасность.</b> Не потокобезопасен.
 *
 * @see GLShader
 * @see CometCompiler
 * @see ShaderType
 */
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

        this.registry.setImmutable(CometTags.UNIFORMS, new LinkedHashMap<>());
        this.registry.setImmutable(CometTags.TAGS_TO_COPY, new ArrayList<>() {{
            add(CometTags.UNIFORMS);
        }});

        for (CompilerExtension extension : CometCompiler.getExtensions())
            extension.onCreateGLSLBuilder(this.registry);
    }

    /**
     * Устанавливает источник шейдера, используя загрузчик из
     * {@code GLShader.builder(loader)}.
     *
     * @param name имя шейдера.
     * @param shaderPath путь/источник в терминах загрузчика.
     * @param type тип шейдера.
     * @return этот builder.
     * @param <T> тип пути/источника.
     *
     * @throws IllegalStateException если builder был создан без загрузчика
     *         (через {@code GLShader.builder()}).
     *
     * @deprecated используйте
     *             {@link #info(String, GLSLLoader, Object, ShaderType)} —
     *             загрузчик передаётся явно.
     */
    @API(status = API.Status.DEPRECATED, since = "3.1")
    @Deprecated(forRemoval = true)
    public <T> GLShaderBuilder info(@NonNull String name, @NonNull T shaderPath, @NonNull ShaderType type) {
        GLSLLoader<?> loader = this.registry.get(GLSL_LOADER).orElse(null);
        assertNotNull(loader, "glsl loader");

        return info(name, (GLSLLoader<T>) loader, shaderPath, type);
    }

    /**
     * Устанавливает источник шейдера, загружая его через указанный загрузчик.
     * <p>
     * Эквивалентно {@code info(GLSLFileEntry.load(name, loader, shaderPath), type)}.
     *
     * @param name имя шейдера.
     * @param loader загрузчик исходника.
     * @param shaderPath путь/источник в терминах загрузчика.
     * @param type тип шейдера.
     * @return этот builder.
     * @param <T> тип пути/источника.
     *
     * @throws com.ferra13671.cometrenderer.exceptions.CometException если
     *         загрузка не удалась (оборачивается в
     *         {@link com.ferra13671.cometrenderer.exceptions.impl.LoadGLSLContentException}).
     * @throws com.ferra13671.cometrenderer.exceptions.CometException если тип
     *         шейдера не поддерживается графическим API.
     */
    @API(status = API.Status.MAINTAINED)
    public <T> GLShaderBuilder info(@NonNull String name, @NonNull GLSLLoader<T> loader, @NonNull T shaderPath, @NonNull ShaderType type) {
        return info(GLSLFileEntry.load(name, loader, shaderPath), type);
    }

    /**
     * Устанавливает источник шейдера из заранее загруженного
     * {@link GLSLFileEntry}.
     * <p>
     * Проверяет, поддерживается ли {@code type} графическим API; если нет —
     * бросает
     * {@link com.ferra13671.cometrenderer.exceptions.impl.UnsupportedShaderException}
     * немедленно (не на этапе {@link #build()}).
     *
     * @param entry запись с исходником.
     * @param type тип шейдера.
     * @return этот builder.
     *
     * @throws com.ferra13671.cometrenderer.exceptions.CometException если тип
     *         шейдера не поддерживается графическим API.
     */
    public GLShaderBuilder info(@NonNull GLSLFileEntry entry, @NonNull ShaderType type) {
        if (!GLCapabilities.supportsShader(type))
            throw Exceptions.unsupportedShader(type);

        this.entry = entry;
        this.type = type;

        return this;
    }

    /**
     * Прикрепляет тег к билдеру (не сохраняется в итоговый шейдер).
     * <p>
     * Эквивалентно {@code tag(tag, value, false)}.
     *
     * @param tag тег.
     * @param value значение.
     * @return этот builder.
     * @param <S> тип значения.
     */
    public <S> GLShaderBuilder tag(@NonNull Tag<S> tag, S value) {
        return tag(tag, value, false);
    }

    /**
     * Прикрепляет тег к билдеру.
     * <p>
     * Если {@code saveAfterBuild == true}, тег добавляется в
     * {@code TAGS_TO_COPY} — при компиляции его значение будет скопировано
     * в реестр итогового {@link GLShader} (см.
     * {@link CometCompiler#compileShader}). Это полезно для передачи
     * метаданных в расширения компилятора или для доступа к ним после
     * сборки.
     * <p>
     * Помимо собственного значения, {@code TAGS_TO_COPY} изначально содержит
     * {@code UNIFORMS} — чтобы униформы шейдера переехали в реестр шейдера.
     *
     * @param tag тег.
     * @param value значение.
     * @param saveAfterBuild сохранить ли тег в итоговом шейдере.
     * @return этот builder.
     * @param <S> тип значения.
     *
     * @see #getFromTag(Tag)
     */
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
    public <S> S getFromTag(Tag<S> tag) {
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
    public <S> Optional<S> getFromTagOptional(Tag<S> tag) {
        return this.registry.get(tag);
    }

    /**
     * Устанавливает callback, выполняемый непосредственно перед сборкой
     * ({@link #build()}).
     * <p>
     * Полезно для добавления тегов/униформ в зависимости от состояния
     * других полей билдера или внешних условий.
     *
     * @param consumer callback.
     * @return этот builder.
     */
    @API(status = API.Status.MAINTAINED, since = "3.1")
    public GLShaderBuilder beforeBuildConsumer(Consumer<GLShaderBuilder> consumer) {
        this.beforeBuildConsumer = consumer;

        return this;
    }

    /**
     * Объявляет униформу шейдера.
     * <p>
     * Не создаёт униформу немедленно — регистрирует её имя и тип в реестре
     * шейдера. При линковке программы ({@link CometCompiler#compileProgram})
     * объединённый список униформ (шейдеров в порядке добавления, затем
     * программы) используется для создания {@code GLUniform}-объектов.
     * <p>
     * Повторное добавление с тем же именем — предупреждение через
     * {@link Warnings#onDoubleUniformAddition(String)}; новое значение
     * перезаписывает старое.
     * <p>
     * <b>Порядок семплеров.</b> Для семплеров (см. {@link #sampler(String)})
     * порядок объявления важен: он определяет назначенный unit при линковке.
     *
     * @param name имя униформы.
     * @param uniformType тип униформы.
     * @return этот builder.
     * @param <S> тип униформы.
     *
     * @see GLUniform
     * @see UniformType
     * @see #sampler(String)
     */
    @NonNull
    public <S extends GLUniform> GLShaderBuilder uniform(String name, UniformType<S> uniformType) {
        Map<String, UniformType<?>> uniforms = this.registry.get(CometTags.UNIFORMS).orElseThrow();

        if (uniforms.containsKey(name))
            Warnings.onDoubleUniformAddition(name);

        uniforms.put(name, uniformType);
        return this;
    }

    /**
     * Объявляет семплер шейдера.
     * <p>
     * Эквивалентно {@code uniform(name, UniformType.SAMPLER)}.
     *
     * @param name имя семплера (переменной {@code sampler2D} в шейдере).
     * @return этот builder.
     *
     * @see #uniform(String, UniformType)
     */
    @NonNull
    public GLShaderBuilder sampler(String name) {
        uniform(name, UniformType.SAMPLER);
        return this;
    }

    /**
     * Компилирует шейдер.
     * <p>
     * Перед компиляцией вызывает {@link #beforeBuildConsumer} (если задан).
     * Требует, чтобы был указан источник ({@code info(...)}), иначе
     * бросается
     * {@link com.ferra13671.cometrenderer.exceptions.impl.IllegalBuilderArgumentException}.
     * <p>
     * Компиляция делегируется в
     * {@link CometCompiler#compileShader} — там применяются предобработка,
     * удаление комментариев, расширения; при ошибке компиляции шейдер
     * удаляется из графического API (не течёт) и бросается
     * {@link com.ferra13671.cometrenderer.exceptions.impl.compile.CompileShaderException}.
     *
     * @return скомпилированный шейдер.
     *
     * @throws RuntimeException если источник не задан или компиляция не удалась.
     */
    @Override
    public GLShader build() {
        if (this.beforeBuildConsumer != null)
            this.beforeBuildConsumer.accept(this);

        assertNotNull(this.entry, "info");
        assertNotNull(this.type, "info");

        return CometCompiler.compileShader(this.entry, this.type, this.registry);
    }
}