package com.ferra13671.cometrenderer.glsl;

import com.ferra13671.cometrenderer.glsl.uniform.GLUniform;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.SamplerUniform;
import com.ferra13671.cometrenderer.utils.Bindable;
import org.apiguardian.api.API;

import java.io.Closeable;
import java.util.function.Consumer;

/**
 * Абстракция программы — набора шейдеров и униформ, готового к отрисовке.
 * <p>
 * Базовая реализация — {@link GLProgram}. Интерфейс выделен для будущей
 * поддержки альтернативных бэкендов (например, Vulkan: {@code VkPipeline} +
 * {@code DescriptorSet}), где конкретная реализация устроена иначе, но
 * пользовательский API остаётся тем же.
 * <p>
 * <b>Жизненный цикл.</b> После {@link Closeable#close()} программа
 * считается закрытой; методы, работающие с ресурсом ({@link #getId()},
 * геттеры униформ/семплеров, {@link Bindable#bind()}), бросают
 * {@link IllegalStateException}. {@link #isClosed()} возвращает
 * {@code true}. Закрытие идемпотентно.
 * <p>
 * <b>Потокобезопасность.</b> Не потокобезопасен. Все операции — из потока
 * графического API.
 *
 * @see GLProgram
 * @see GLUniform
 * @see Bindable
 */
@API(status = API.Status.MAINTAINED, since = "3.1")
public interface Program extends Bindable, Closeable {

    /**
     * Возвращает имя программы.
     *
     * @return имя программы.
     */
    String getName();

    /**
     * Возвращает идентификатор программы в графическом API.
     *
     * @return идентификатор программы.
     *
     * @throws IllegalStateException если программа закрыта.
     */
    int getId();

    /**
     * Возвращает униформу программы с данным именем и типом.
     *
     * @param name имя униформы.
     * @param type тип униформы.
     * @param <T> тип униформы.
     * @return униформа.
     *
     * @throws RuntimeException если униформа не найдена.
     * @throws IllegalStateException если программа закрыта.
     */
    <T extends GLUniform> T getUniform(String name, UniformType<T> type);

    /**
     * Возвращает униформу программы с данным именем и типом, либо
     * {@code null}, если её нет.
     *
     * @param name имя униформы.
     * @param type тип униформы.
     * @param <T> тип униформы.
     * @return униформа либо {@code null}.
     *
     * @throws IllegalStateException если программа закрыта.
     */
    <T extends GLUniform> T getUniformNullable(String name, UniformType<T> type);

    /**
     * Вызывает {@code consumer} с униформой, если она есть в программе.
     *
     * @param name имя униформы.
     * @param type тип униформы.
     * @param consumer метод, вызываемый при наличии униформы.
     * @param <T> тип униформы.
     *
     * @throws IllegalStateException если программа закрыта.
     */
    <T extends GLUniform> void consumeIfUniformPresent(String name, UniformType<T> type, Consumer<T> consumer);

    /**
     * Возвращает семплер программы по его индексу.
     *
     * @param samplerId индекс семплера.
     * @return семплер.
     *
     * @throws RuntimeException если семплер не найден.
     * @throws IllegalStateException если программа закрыта.
     */
    SamplerUniform getSampler(int samplerId);

    /**
     * Возвращает семплер программы по его индексу, либо {@code null},
     * если такового нет.
     *
     * @param samplerId индекс семплера.
     * @return семплер либо {@code null}.
     *
     * @throws IllegalStateException если программа закрыта.
     */
    SamplerUniform getSamplerNullable(int samplerId);

    /**
     * Вызывает {@code consumer} с семплером, если он есть в программе.
     *
     * @param samplerId индекс семплера.
     * @param consumer метод, вызываемый при наличии семплера.
     *
     * @throws IllegalStateException если программа закрыта.
     */
    void consumerIfSamplerPresent(int samplerId, Consumer<SamplerUniform> consumer);

    /**
     * Возвращает, закрыта ли программа.
     *
     * @return {@code true}, если программа закрыта.
     */
    @API(status = API.Status.MAINTAINED, since = "3.1")
    boolean isClosed();
}