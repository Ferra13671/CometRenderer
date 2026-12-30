package com.ferra13671.cometrenderer.glsl.shader;

import com.ferra13671.cometrenderer.glsl.GLSLLoader;
import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.glsl.compiler.CometCompiler;
import com.ferra13671.cometrenderer.glsl.GLProgram;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import lombok.Getter;
import org.apiguardian.api.API;

import java.io.Closeable;

/**
 * Скомпилированный шейдер — часть программы, исполняемая на GPU.
 * <p>
 * <b>Назначение.</b> Шейдер отвечает за один этап графической обработки:
 * вершинный шейдер обрабатывает вершины, фрагментный вычисляет цвет пикселя,
 * геометрический — генерирует/модифицирует примитивы, тесселяционные —
 * разбивают геометрию, compute — общие вычисления. Один шейдер сам по себе
 * не используется: он прикрепляется к программе ({@link GLProgram}) через
 * {@code GLProgramBuilder.shader(...)} и линкуется в неё.
 * <p>
 * <b>Создание.</b> Через {@link GLShaderBuilder} (см. {@link #builder()}):
 * <pre>{@code
 * GLShader shader = GLShader.builder()
 *         .info("my_vs", GLSLLoader.STRING, source, ShaderType.Vertex)
 *         .build();
 * }</pre>
 * Исходник проходит предобработку ({@link CometCompiler}) — удаление
 * комментариев, применение расширений — перед компиляцией.
 * <p>
 * <b>Жизненный цикл.</b> После {@link #close()} шейдер считается закрытым:
 * {@link #getId()} бросает {@link IllegalStateException}. {@code close()}
 * идемпотентен. После того как шейдер слинкован в программу, его можно
 * закрыть — программа продолжает работать (шейдер остаётся приаттаченным
 * до удаления программы; при закрытии программы он будет освобождён
 * графическим API).
 * <p>
 * <b>Реестр.</b> Внутри хранится {@link Registry} с тегами (имя, тип,
 * объявленные униформы и т.п.), который используется компилятором при
 * линковке программы и сохраняется в шейдере после сборки.
 * <p>
 * <b>Потокобезопасность.</b> Не потокобезопасен. Все операции — из потока
 * графического API.
 *
 * @see GLShaderBuilder
 * @see ShaderType
 * @see GLProgram
 * @see CometCompiler
 */
@API(status = API.Status.MAINTAINED, since = "2.7")
@Getter
public final class GLShader implements Closeable {
    private final String name;
    private final int id;
    private final ShaderType shaderType;
    private final Registry registry;

    private boolean closed = false;

    public GLShader(String name, int id, ShaderType shaderType, Registry registry) {
        this.name = name;
        this.id = id;
        this.shaderType = shaderType;
        this.registry = registry;
    }

    /**
     * Возвращает идентификатор шейдера в графическом API.
     *
     * @return идентификатор шейдера.
     *
     * @throws IllegalStateException если шейдер закрыт.
     */
    public int getId() {
        if (this.closed)
            throw new IllegalStateException(String.format("Shader[%s] is closed.", this.name));

        return id;
    }

    /**
     * Освобождает ресурсы шейдера.
     * <p>
     * Идемпотентен: повторные вызовы не дают эффекта. После закрытия
     * {@link #getId()} бросает {@link IllegalStateException}.
     * <p>
     * Безопасно закрывать шейдер после того, как он слинкован в программу:
     * программа продолжит работать (при удалении программы шейдер будет
     * освобождён графическим API).
     */
    @API(status = API.Status.MAINTAINED, since = "3.0")
    @Override
    public void close() {
        if (!this.closed) {
            this.closed = true;

            CometRenderer.getDevice().deleteShader(this.id);
        }
    }

    /**
     * Создаёт builder шейдера с предустановленным загрузчиком.
     * <p>
     * Эквивалентно {@code builder()} с последующим использованием
     * deprecated-перегрузки {@code info(name, path, type)} — загрузчик
     * сохраняется в реестре билдера и применяется при указании источника.
     *
     * @param loader загрузчик исходника шейдера.
     * @return builder шейдера.
     * @param <T> тип пути/источника загрузчика.
     *
     * @deprecated используйте {@link #builder()} и перегрузку
     *             {@code GLShaderBuilder.info(name, loader, path, type)} —
     *             она не требует хранить загрузчик в состоянии билдера.
     */
    @API(status = API.Status.DEPRECATED, since = "3.1")
    @Deprecated(forRemoval = true)
    public static <T> GLShaderBuilder builder(GLSLLoader<T> loader) {
        return new GLShaderBuilder(loader);
    }

    /**
     * Создаёт новый builder шейдера.
     *
     * @return builder шейдера.
     *
     * @see GLShaderBuilder
     */
    @API(status = API.Status.MAINTAINED, since = "3.1")
    public static GLShaderBuilder builder() {
        return new GLShaderBuilder(null);
    }
}