package com.ferra13671.cometrenderer.buffer;

import lombok.AllArgsConstructor;
import org.apiguardian.api.API;
import org.lwjgl.opengl.GL15;

/**
 * Тип использования GPU буфера.
 * <p>
 * Подсказка графическому API о том, как буфер будет использоваться — как
 * часто данные обновляются и как часто буфер читается/используется при
 * отрисовке. API может разместить буфер в более подходящей памяти
 * (например, в быстрой видеопамяти для статических буферов или в
 * host-visible для потоковых).
 * <p>
 * <b>Группы.</b>
 * <ul>
 *     <li><b>По частоте изменения:</b> {@code STREAM_*} (обновляется
 *         почти каждый кадр), {@code DYNAMIC_*} (обновляется регулярно),
 *         {@code STATIC_*} (задаётся один раз при создании);</li>
 *     <li><b>По направлению:</b> {@code *_DRAW} (CPU → GPU, для отрисовки),
 *         {@code *_READ} (GPU → CPU, для чтения), {@code *_COPY}
 *         (GPU → GPU, для копирования).</li>
 * </ul>
 * <p>
 * <b>Влияние на производительность.</b> Выбор подходящего режима может
 * заметно влиять на производительность (особенно для часто обновляемых
 * буферов). Для статических мешей — {@link #STATIC_DRAW}; для часто
 * меняющихся (частицы, UI) — {@link #DYNAMIC_DRAW} или {@link #STREAM_DRAW}.
 * <p>
 * <b>Дефолт библиотеки.</b> {@code Mesh} и {@code GpuBuffer} по умолчанию
 * используют {@link #STATIC_DRAW}.
 *
 * @see GpuBuffer
 */
@AllArgsConstructor
@API(status = API.Status.STABLE, since = "1.7.1")
public enum BufferUsage {
    /** Часто обновляется, редко используется в кадре (CPU → GPU). */
    STREAM_DRAW(GL15.GL_STREAM_DRAW),
    /** Задаётся один раз, используется многократно (CPU → GPU). */
    STATIC_DRAW(GL15.GL_STATIC_DRAW),
    /** Регулярно обновляется, регулярно используется (CPU → GPU). */
    DYNAMIC_DRAW(GL15.GL_DYNAMIC_DRAW),
    /** Часто обновляется, редко читается (GPU → CPU). */
    STREAM_READ(GL15.GL_STREAM_READ),
    /** Задаётся один раз, читается многократно (GPU → CPU). */
    STATIC_READ(GL15.GL_STATIC_READ),
    /** Регулярно обновляется, регулярно читается (GPU → CPU). */
    DYNAMIC_READ(GL15.GL_DYNAMIC_READ),
    /** Часто обновляется, редко копируется (GPU → GPU). */
    STREAM_COPY(GL15.GL_STREAM_COPY),
    /** Задаётся один раз, копируется многократно (GPU → GPU). */
    STATIC_COPY(GL15.GL_STATIC_COPY),
    /** Регулярно обновляется, регулярно копируется (GPU → GPU). */
    DYNAMIC_COPY(GL15.GL_DYNAMIC_COPY);

    /** Айди типа использования в графическом API. **/
    public final int glId;
}