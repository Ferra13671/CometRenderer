package com.ferra13671.cometrenderer.glsl.compiler;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.Exceptions;
import com.ferra13671.cometrenderer.Warnings;
import com.ferra13671.cometrenderer.glsl.uniform.GLUniform;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.buffer.BufferUniform;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.SamplerUniform;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import com.ferra13671.cometrenderer.glsl.GLProgram;
import com.ferra13671.cometrenderer.glsl.shader.GLShader;
import com.ferra13671.cometrenderer.glsl.shader.ShaderType;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.utils.tag.Tag;
import lombok.NonNull;
import lombok.experimental.UtilityClass;
import org.apiguardian.api.API;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL31;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Компилятор шейдеров и программ, а также менеджер расширений компилятора.
 * <p>
 * <b>Назначение.</b> Точка входа для двух операций:
 * <ul>
 *     <li>{@link #compileShader} — компилирует один шейдер (вершинный,
 *         фрагментный и т.д.) в {@link GLShader}. Исходник проходит
 *         предобработку: удаление комментариев, применение
 *         зарегистрированных {@link CompilerExtension};</li>
 *     <li>{@link #compileProgram} — линкует набор шейдеров в
 *         {@link GLProgram}, разрешает униформы (включая семплеры и
 *         uniform-буферы) и назначает им unit'ы/биндинги.</li>
 * </ul>
 * Пользователь обычно не вызывает эти методы напрямую — за него это делают
 * {@link com.ferra13671.cometrenderer.glsl.shader.GLShaderBuilder} и
 * {@link com.ferra13671.cometrenderer.glsl.GLProgramBuilder}.
 * <p>
 * <b>Расширения.</b> Через {@link #addExtensions} можно зарегистрировать
 * {@link CompilerExtension} — хуки, вмешивающиеся в предобработку исходника
 * (например, для добавления кода, макросов, инъекции униформ). Применяются
 * в порядке регистрации; при добавлении расширения с уже существующим
 * именем — предупреждение и перезапись.
 * <p>
 * <b>EXPERIMENTAL.</b> API расширений и предобработки может меняться без
 * предупреждения. Обычная компиляция ({@code compileShader} / {@code compileProgram})
 * — стабильная часть.
 * <p>
 * <b>Потокобезопасность.</b> {@code compile*} — не потокобезопасны (используют
 * общее состояние графического API). Регистрация/чтение расширений —
 * глобальное состояние, тоже не потокобезопасно.
 *
 * @see GLSLFileEntry
 * @see CompilerExtension
 * @see GLShader
 * @see GLProgram
 */
@API(status = API.Status.EXPERIMENTAL, since = "1.3")
@UtilityClass
public class CometCompiler {
    private final Map<String, CompilerExtension> extensions = new LinkedHashMap<>();
    /** Имя типа файла по умолчанию для {@link GLSLFileEntry#load} (записывается в {@code TYPE}-тег реестра). */
    public final String DEFAULT_GLSL_FILE_ENTRY = "DEFAULT";

    /**
     * Регистрирует расширения компилятора.
     * <p>
     * Расширения применяются к шейдерам и программам в порядке регистрации.
     * При попытке добавить расширение с уже существующим именем — пишется
     * предупреждение через {@link com.ferra13671.cometrenderer.utils.Logger} (см.
     * {@link Warnings#onDoubleCompilerExtensionAddition(String)}), новое
     * значение перезаписывает старое.
     *
     * @param extensions расширения для регистрации.
     */
    public void addExtensions(@NonNull CompilerExtension... extensions) {
        for (CompilerExtension extension : extensions) {
            if (CometCompiler.extensions.containsKey(extension.getName()))
                Warnings.onDoubleCompilerExtensionAddition(extension.getName());

            CometCompiler.extensions.put(extension.getName(), extension);
        }
    }

    /**
     * Возвращает зарегистрированное расширение по имени.
     *
     * @param name имя расширения.
     * @return расширение, либо {@link Optional#empty()}, если не найдено.
     */
    public Optional<CompilerExtension> getExtension(@NonNull String name) {
        return Optional.ofNullable(extensions.get(name));
    }

    /**
     * Возвращает все зарегистрированные расширения в порядке регистрации.
     *
     * @return неизменяемая коллекция расширений.
     */
    public Collection<CompilerExtension> getExtensions() {
        return extensions.values();
    }

    /**
     * Компилирует программу из реестра, собранного билдером программы.
     * <p>
     * Шаги:
     * <ol>
     *     <li>Создаёт программу в графическом API;</li>
     *     <li>Аттачит все шейдеры из реестра ({@code COMPILED_SHADERS}) и
     *         собирает объявления униформ: сначала униформы шейдеров в
     *         порядке добавления шейдеров, затем униформы самой программы;</li>
     *     <li>Линкует программу; при ошибке — бросает
     *         {@link com.ferra13671.cometrenderer.exceptions.impl.compile.CompileProgramException}
     *         с info-log'ом;</li>
     *     <li>Разрешает каждую униформу через {@code glGetUniformLocation}
     *         (отсутствующая униформа — ошибка
     *         {@link com.ferra13671.cometrenderer.exceptions.impl.NoSuchUniformException},
     *         кроме {@link BufferUniform});</li>
     *     <li>Назначает семплерам unit'ы (последовательно с 0), а
     *         uniform-буферам — индексы биндинга (последовательно с 0) и
     *         вызывает {@code glUniformBlockBinding}.</li>
     * </ol>
     * <b>Уборка при ошибках.</b> При любом исключении в процессе компиляции
     * программа удаляется из графического API.
     * <p>
     * Обычно вызывается из {@link com.ferra13671.cometrenderer.glsl.GLProgramBuilder#build()}.
     *
     * @param registry реестр, собранный билдером программы (содержит
     *                {@code NAME}, {@code COMPILED_SHADERS}, {@code UNIFORMS}).
     * @return скомпилированная программа.
     *
     * @throws RuntimeException если компиляция/линковка не удалась или
     *         униформа не найдена.
     */
    @API(status = API.Status.INTERNAL)
    public GLProgram compileProgram(@NonNull Registry registry) {
        String name = registry.get(CometTags.NAME).orElseThrow();

        int programId = CometRenderer.getDevice().createProgram();

        try {
            Map<ShaderType, GLShader> compiledShaders = registry.get(CometTags.COMPILED_SHADERS).orElseThrow();
            Map<String, UniformType<?>> uniforms = new LinkedHashMap<>();

            compiledShaders.forEach((type, shader) -> {
                if (shader.getRegistry().contains(CometTags.UNIFORMS))
                    uniforms.putAll(shader.getRegistry().get(CometTags.UNIFORMS).orElseThrow());

                GL20.glAttachShader(programId, shader.getId());
            });

            uniforms.putAll(registry.get(CometTags.UNIFORMS).orElseThrow());

            Map<String, GLUniform> uniformsByName = new HashMap<>();
            List<SamplerUniform> samplers = new ArrayList<>();
            List<BufferUniform> bufferUniforms = new ArrayList<>();

            GL20.glLinkProgram(programId);
            CompileStatus status = CompileStatus.fromStatusId(GL20.glGetProgrami(programId, GL20.GL_LINK_STATUS));

            if (status != CompileStatus.FAILURE) {
                CometRenderer.getDevice().getPipelineStateManager().setProgram(programId);

                int samplersCount = 0;
                int bufferUniformsCount = 0;

                for (Map.Entry<String, UniformType<?>> uniformEntry : uniforms.entrySet()) {
                    GLUniform uniform = uniformEntry.getValue().uniformCreator().apply(
                            uniformEntry.getKey(),
                            GL20.glGetUniformLocation(programId, uniformEntry.getKey())
                    );

                    if (uniform.getLocation() == -1 && !(uniform instanceof BufferUniform))
                        throw Exceptions.noSuchUniform(uniform.getName(), name);

                    uniformsByName.put(uniformEntry.getKey(), uniform);

                    if (uniform instanceof SamplerUniform sampler) {
                        samplers.add(sampler);
                        sampler.setUnit(samplersCount);
                        samplersCount++;
                    }

                    if (uniform instanceof BufferUniform bufferUniform) {
                        bufferUniforms.add(bufferUniform);
                        bufferUniform.setBufferBinding(bufferUniformsCount);
                        GL31.glUniformBlockBinding(programId, bufferUniform.getBufferIndex(), bufferUniformsCount);
                        bufferUniformsCount++;
                    }
                }
            } else {
                throw Exceptions.compileProgramFailed(name, GL20.glGetProgramInfoLog(programId).trim());
            }

            GLProgram program = new GLProgram(
                    name,
                    programId,
                    new HashSet<>(Arrays.asList(registry.get(CometTags.SNIPPETS).orElseThrow())),
                    uniformsByName,
                    samplers,
                    bufferUniforms
            );
            uniformsByName.forEach((s, uniform) -> uniform.setProgram(program));

            return program;
        } catch (Exception e) { //TODO maybe Throwable?
            CometRenderer.getDevice().deleteProgram(programId);

            throw e;
        }
    }

    /**
     * Компилирует один шейдер.
     * <p>
     * Шаги:
     * <ol>
     *     <li>Копирует теги, перечисленные в {@code TAGS_TO_COPY} из
     *         {@code builderRegistry} в новый реестр шейдера ({@code shaderRegistry});</li>
     *     <li>Копирует исходник ({@link GLSLFileEntry}), применяет
     *         предобработку ({@link #processContent}): удаление комментариев,
     *         regex-расширения, {@link CompilerExtension#processCompile};</li>
     *     <li>Создаёт шейдер, загружает исходник, компилирует;</li>
     *     <li>При ошибке — бросает
     *         {@link com.ferra13671.cometrenderer.exceptions.impl.compile.CompileShaderException}
     *         с info-log'ом и исходником;</li>
     *     <li>Если в конфиге включён {@code logShaderSources} — логирует
     *         исходник через {@link com.ferra13671.cometrenderer.utils.Logger}.</li>
     * </ol>
     * <b>Уборка при ошибках.</b> При любом исключении шейдер удаляется из
     * графического API.
     * <p>
     * Обычно вызывается из
     * {@link com.ferra13671.cometrenderer.glsl.shader.GLShaderBuilder#build()}.
     *
     * @param shaderEntry исходный файл шейдера (имя, контент, теги).
     * @param shaderType тип шейдера.
     * @param builderRegistry реестр билдера шейдера (содержит {@code TAGS_TO_COPY}).
     * @return скомпилированный шейдер.
     *
     * @throws RuntimeException если компиляция не удалась.
     */
    @NonNull
    @API(status = API.Status.INTERNAL)
    public GLShader compileShader(GLSLFileEntry shaderEntry, ShaderType shaderType, Registry builderRegistry) {
        //Experimental
        Registry shaderRegistry = new Registry();
        if (builderRegistry.contains(CometTags.TAGS_TO_COPY)) {
            for (Tag<?> tag : builderRegistry.get(CometTags.TAGS_TO_COPY).orElseThrow())
                if (builderRegistry.contains(tag))
                    shaderRegistry.copyValue(builderRegistry, tag);
        }

        GLSLFileEntry processedShader = new GLSLFileEntry(shaderEntry);
        processContent(processedShader.getRegistry(), builderRegistry);
        GLSLContent content = processedShader.getRegistry().get(CometTags.CONTENT).orElseThrow();
        String source = content.concatLines();

        int shaderId = CometRenderer.getDevice().createShader(shaderType);

        try {
            GL20.glShaderSource(shaderId, source);
            GL20.glCompileShader(shaderId);

            CompileStatus status = CompileStatus.fromStatusId(GL20.glGetShaderi(shaderId, GL20.GL_COMPILE_STATUS));
            if (status == CompileStatus.FAILURE)
                throw Exceptions.compileShaderFailed(processedShader.getName(), GL20.glGetShaderInfoLog(shaderId).trim(), source);
            else if (CometRenderer.getConfig().isLogShaderSources())
                CometRenderer.getLogger().log(String.format(
                        """
                        Shader with name '%s' compiled successfully.
                        --- Source ---
                        %s
                        --------------""",
                        processedShader.getName(),
                        source
                ));

            return new GLShader(
                    processedShader.getName(),
                    shaderId,
                    shaderType,
                    shaderRegistry
            );
        } catch (Exception e) { //TODO maybe Throwable?
            CometRenderer.getDevice().deleteShader(shaderId);

            throw e;
        }
    }

    /**
     * Применяет предобработку к содержимому шейдера.
     * <p>
     * Порядок:
     * <ol>
     *     <li>Удаление комментариев ({@link #removeComments});</li>
     *     <li>Применение всех regex-расширений
     *         ({@link RegexCompilerProcessor#processContent});</li>
     *     <li>Вызов {@link CompilerExtension#processCompile} для каждого
     *         зарегистрированного расширения в порядке регистрации.</li>
     * </ol>
     * <b>Внимание:</b> удаление комментариев вызывается ещё раз внутри
     * {@code RegexCompilerProcessor} (после regex-обработки) — так гарантируется,
     * что комментарии, добавленные расширениями или оставшиеся от них, тоже
     * будут удалены до передачи исходника в компилятор.
     *
     * @param shaderRegistry реестр шейдера (содержит {@code CONTENT}).
     * @param builderRegistry реестр билдера шейдера.
     */
    @API(status = API.Status.INTERNAL)
    public void processContent(@NonNull Registry shaderRegistry, @NonNull Registry builderRegistry) {
        removeComments(shaderRegistry);

        RegexCompilerProcessor.processContent(shaderRegistry, builderRegistry);
        for (CompilerExtension extension : getExtensions())
            extension.processCompile(shaderRegistry, builderRegistry);
    }

    /**
     * Удаляет комментарии из содержимого шейдера ({@code CONTENT}).
     * <p>
     * Порядок важен: сначала удаляются блочные комментарии
     * ({@code /* ... * /}, non-greedy), затем строчные ({@code // ...}).
     * Обратный порядок дал бы баг на конструкциях вида
     * {@code /* // foo * /} — строчный комментарий съел бы остаток строки
     * внутри блочного.
     *
     * @param glslFileRegistry реестр с {@code CONTENT}-тегом.
     */
    @API(status = API.Status.INTERNAL)
    void removeComments(@NonNull Registry glslFileRegistry) {
        GLSLContent content = glslFileRegistry.get(CometTags.CONTENT).orElseThrow();

        content.set(Pattern.compile("/\\*[\\s\\S]*?\\*/", Pattern.MULTILINE).matcher(content.concatLines()).replaceAll(""));
        content.set(Pattern.compile("//.*", Pattern.MULTILINE).matcher(content.concatLines()).replaceAll(""));
    }
}