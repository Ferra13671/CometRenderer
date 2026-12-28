package com.ferra13671.cometrenderer.glsl;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.Exceptions;
import com.ferra13671.cometrenderer.glsl.compiler.CometCompiler;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.buffer.BufferUniform;
import com.ferra13671.cometrenderer.glsl.uniform.GLUniform;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.OneTypeGLUniform;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.SamplerUniform;
import com.ferra13671.cometrenderer.glsl.shader.GLShader;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.apiguardian.api.API;

import java.util.*;
import java.util.function.Consumer;

/**
 * Скомпилированная программа: набор шейдеров ({@link GLShader}) и униформ,
 * готовая к отрисовке.
 * <p>
 * <b>Состав.</b> Обычно включает вершинный и фрагментный шейдеры; также
 * могут входить геометрический, тесселяционные ({@link com.ferra13671.cometrenderer.glsl.shader.ShaderType#TessellateControl}
 * / {@link com.ferra13671.cometrenderer.glsl.shader.ShaderType#TessellateEvaluation}) или compute. Все шейдеры
 * слинкованы в одну программу.
 * <p>
 * <b>Униформы.</b> Программа содержит униформы ({@link GLUniform}),
 * объявленные в шейдерах и/или добавленные в билдере программы. Доступ к
 * ним — через {@link #getUniform(String, UniformType)},
 * {@link #getUniformNullable(String, UniformType)},
 * {@link #consumeIfUniformPresent(String, UniformType, Consumer)} и
 * семплерную группу методов ({@link #getSampler(int)} и др.).
 * <p>
 * <b>Загрузка в программу.</b> Программа становится активной через
 * {@link #bind()}. При этом загружаются:
 * <ul>
 *     <li>униформы, изменённые через {@code set(...)} с прошлого {@code bind}
 *         (накоплены в {@code updatedUniforms});</li>
 *     <li>все семплеры (текстура/семплер для unit'ов);</li>
 *     <li>все uniform-буферы ({@link BufferUniform}).</li>
 * </ul>
 * Семплеры и buffer-униформы переустанавливаются на каждом {@code bind}
 * намеренно: без этого возможна рассинхронизация состояния между
 * программами (одна программа могла перехватить unit/биндинг, другая не
 * переустановит).
 * <p>
 * <b>Жизненный цикл.</b> Создаётся через {@link #builder(GLProgramSnippet...)}.
 * После {@link #close()} программа и все её униформы считаются закрытыми;
 * операции на программе ({@code getId}, {@code bind}, геттеры униформ)
 * бросают {@link IllegalStateException}. {@code close()} идемпотентен.
 * <p>
 * <b>Потокобезопасность.</b> Не потокобезопасен. Все вызовы — из потока
 * графического API.
 *
 * @see GLProgramBuilder
 * @see GLShader
 * @see GLUniform
 * @see CometCompiler
 */
@API(status = API.Status.MAINTAINED, since = "1.1")
@RequiredArgsConstructor
public final class GLProgram implements Program {
    /** Имя программы. **/
    @Getter
    private final String name;
    /** Айди программы в графическом API. **/
    private final int id;
    /** Фрагменты программы, добавленные в программу. **/
    @API(status = API.Status.DEPRECATED, since = "3.1")
    @Getter
    @Deprecated(forRemoval = true)
    private final Set<GLProgramSnippet> snippets;
    /** Карта всех униформ программы, расположенных по их именам. **/
    private final Map<String, GLUniform> uniformsByName;
    /** Список всех семплеров программы. **/
    private final List<SamplerUniform> samplers;
    private final List<BufferUniform> bufferUniforms;
    /** Список униформ, которые были обновлены. Данный список нужен для того, что бы повторно загружать в GPU только те униформы, которые были обновлены. **/
    //TODO remove the ability to add the same GLUniform twice
    private final List<GLUniform> updatedUniforms = new ArrayList<>();

    @Getter
    private boolean closed = false;

    /**
     * {@inheritDoc}
     *
     * @throws IllegalStateException если программа закрыта.
     */
    @Override
    public int getId() {
        assertClosed();

        return this.id;
    }

    /**
     * Делает программу активной в графическом API.
     * <p>
     * Загружает накопленные изменения униформ ({@code updatedUniforms}),
     * переустанавливает все семплеры и uniform-буферы. Бинд программы
     * кэшируется в {@code PipelineStateManager} — повторный вызов без
     * изменения state не приводит к лишнему вызову API.
     *
     * @throws IllegalStateException если программа закрыта.
     */
    @Override
    public void bind() {
        assertClosed();

        CometRenderer.getDevice().getPipelineStateManager().setProgram(getId());

        if (!this.updatedUniforms.isEmpty()) {
            for (GLUniform uniform : this.updatedUniforms)
                uniform.upload();

            this.updatedUniforms.clear();
        }

        if (!this.samplers.isEmpty())
            for (GLUniform sampler : this.samplers)
                sampler.upload();
        if (!this.bufferUniforms.isEmpty())
            for (GLUniform bufferUniform : this.bufferUniforms)
                bufferUniform.upload();
    }

    /**
     * Добавляет униформу в список обновлённых.
     * <p>
     * Должен вызываться в реализациях {@code GLUniform.set*(...)} для того,
     * чтобы изменения были загружены в GPU при следующем {@link #bind()}.
     * Дубли не дедуплицируются (одна униформа может быть добавлена
     * несколько раз).
     *
     * @param uniform униформа, которая была обновлена.
     *
     * @see GLUniform
     * @see OneTypeGLUniform
     */
    @API(status = API.Status.INTERNAL)
    public void addUpdatedUniform(GLUniform uniform) {
        this.updatedUniforms.add(uniform);
    }

    /**
     * Возвращает униформу программы с данным именем и типом.
     * <p>
     * Если униформы с таким именем нет — бросает
     * {@link com.ferra13671.cometrenderer.exceptions.impl.NoSuchUniformException}.
     *
     * @param name имя требуемой униформы.
     * @param type тип требуемой униформы.
     * @param <T> униформа.
     * @return требуемая униформа.
     *
     * @throws RuntimeException если униформа не найдена.
     * @throws IllegalStateException если программа закрыта.
     *
     * @see GLUniform
     * @see UniformType
     */
    @API(status = API.Status.STABLE, since = "1.6")
    @Override
    public <T extends GLUniform> T getUniform(String name, UniformType<T> type) {
        assertClosed();

        T uniform = getUniformNullable(name, type);
        if (uniform == null)
            throw Exceptions.noSuchUniform(name, this.name);

        return uniform;
    }

    /**
     * Возвращает униформу программы с данным именем и типом.
     * <p>
     * Если униформы с таким именем нет — возвращает {@code null}.
     * <p>
     * <b>Внимание:</b> тип возвращаемой униформы проверяется только по
     * контракту — если униформа с этим именем есть, но объявлена с другим
     * типом, поведение не определено (в текущей реализации вернётся
     * униформа фактического типа; приведение к {@code T} может привести
     * к {@link ClassCastException} позже).
     *
     * @param name имя требуемой униформы.
     * @param type тип требуемой униформы.
     * @param <T> униформа.
     * @return требуемая униформа либо {@code null}, если таковой нет.
     *
     * @throws IllegalStateException если программа закрыта.
     *
     * @see GLUniform
     * @see UniformType
     */
    @API(status = API.Status.STABLE, since = "1.6")
    @Override
    public <T extends GLUniform> T getUniformNullable(String name, UniformType<T> type) {
        assertClosed();

        //TODO type check
        return (T) this.uniformsByName.get(name);
    }

    /**
     * Если униформа с таким именем существует в программе — передаёт её
     * в {@code consumer}.
     * <p>
     * Эквивалентно {@code T u = getUniformNullable(name, type); if (u != null) consumer.accept(u);}.
     *
     * @param name имя требуемой униформы.
     * @param type тип требуемой униформы.
     * @param consumer метод, который выполнится с униформой, если она есть.
     * @param <T> униформа.
     *
     * @throws IllegalStateException если программа закрыта.
     *
     * @see GLUniform
     * @see UniformType
     */
    @API(status = API.Status.MAINTAINED, since = "1.8.3")
    @Override
    public <T extends GLUniform> void consumeIfUniformPresent(String name, UniformType<T> type, Consumer<T> consumer) {
        assertClosed();

        T uniform = getUniformNullable(name, type);
        if (uniform != null)
            consumer.accept(uniform);
    }

    /**
     * Возвращает семплер программы по его индексу в списке семплеров.
     * <p>
     * Индекс — порядок объявления семплеров в программе (семплеры
     * шейдеров в порядке добавления шейдеров, затем семплеры программы).
     * Если семплера с данным индексом нет — бросает
     * {@link com.ferra13671.cometrenderer.exceptions.impl.NoSuchUniformException}.
     *
     * @param samplerId индекс требуемого семплера.
     * @return требуемый семплер.
     *
     * @throws RuntimeException если семплер не найден.
     * @throws IllegalStateException если программа закрыта.
     *
     * @see SamplerUniform
     */
    @API(status = API.Status.MAINTAINED, since = "1.5")
    @Override
    public SamplerUniform getSampler(int samplerId) {
        assertClosed();

        SamplerUniform sampler = getSamplerNullable(samplerId);
        if (sampler == null)
            throw Exceptions.noSuchUniform("Sampler[" + samplerId + "]", this.name);
        return sampler;
    }

    /**
     * Возвращает семплер программы по его индексу, либо {@code null},
     * если семплера с таким индексом нет.
     *
     * @param samplerId индекс требуемого семплера.
     * @return требуемый семплер либо {@code null}.
     *
     * @throws IllegalStateException если программа закрыта.
     *
     * @see SamplerUniform
     */
    @API(status = API.Status.MAINTAINED, since = "1.8.3")
    @Override
    public SamplerUniform getSamplerNullable(int samplerId) {
        assertClosed();

        return samplerId < 0 || samplerId > this.samplers.size() - 1 ? null : this.samplers.get(samplerId);
    }

    /**
     * Если семплер с данным индексом существует в программе — передаёт
     * его в {@code consumer}.
     *
     * @param samplerId индекс требуемого семплера.
     * @param consumer метод, который выполнится с семплером, если он есть.
     *
     * @throws IllegalStateException если программа закрыта.
     *
     * @see SamplerUniform
     */
    @API(status = API.Status.MAINTAINED, since = "1.8.3")
    @Override
    public void consumerIfSamplerPresent(int samplerId, Consumer<SamplerUniform> consumer) {
        assertClosed();

        SamplerUniform sampler = getSamplerNullable(samplerId);
        if (sampler != null)
            consumer.accept(sampler);
    }

    private void assertClosed() {
        if (this.closed)
            throw new IllegalStateException(String.format("Program[%s] is closed.", getName()));
    }

    /**
     * Освобождает ресурсы программы и всех её униформ.
     * <p>
     * Идемпотентен: повторные вызовы не дают эффекта. После закрытия
     * операции на программе (кроме {@link #isClosed()}) бросают
     * {@link IllegalStateException}. Удаление программы в графическом API
     * также сбрасывает {@code CometRenderer.getCurrentProgram()}, если
     * закрытая программа была текущей.
     */
    @Override
    public void close() {
        if (!this.closed) {
            this.closed = true;
            CometRenderer.getDevice().deleteProgram(this.id);

            this.uniformsByName.forEach((s, uniform) -> uniform.closeInternal());

            this.uniformsByName.clear();
            this.samplers.clear();
            this.bufferUniforms.clear();
            this.updatedUniforms.clear();
        }
    }

    /**
     * Создаёт новый builder программы.
     * <p>
     * Переданные {@code snippets} применяются к builder'у до начала
     * добавления шейдеров/униформ (см. {@link GLProgramSnippet}).
     * Удобно для подключения общих фрагментов (например,
     * {@link com.ferra13671.cometrenderer.CometRenderer#getColorSnippet()}).
     *
     * @param snippets фрагменты программы (могут отсутствовать).
     * @return новый builder.
     *
     * @see GLProgramBuilder
     */
    public static GLProgramBuilder builder(GLProgramSnippet... snippets) {
        return new GLProgramBuilder(snippets);
    }
}