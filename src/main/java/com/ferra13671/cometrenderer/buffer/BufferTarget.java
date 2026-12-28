package com.ferra13671.cometrenderer.buffer;

import lombok.AllArgsConstructor;
import org.apiguardian.api.API;
import org.lwjgl.opengl.*;

/**
 * Тип цели использования GPU буффера.
 * <p>
 * Соответствует «binding target point» графического API — какой именно
 * ролью буфер выступает в конвейере. Один и тот же буфер может быть привязан
 * к разным целям в разное время, но обычно создаётся под конкретную цель.
 * <p>
 * <b>Выбор цели.</b> Обычно:
 * <ul>
 *     <li>{@link #ARRAY_BUFFER} — вершинные данные (vertex buffer);</li>
 *     <li>{@link #ELEMENT_ARRAY_BUFFER} — индексы (index buffer);</li>
 *     <li>{@link #UNIFORM_BUFFER} — UBO (uniform buffer object);</li>
 *     <li>{@link #SHADER_STORAGE_BUFFER} — SSBO (shader storage buffer object);</li>
 *     <li>{@link #PIXEL_PACK_BUFFER}/{@link #PIXEL_UNPACK_BUFFER} —
 *         асинхронная передача пикселей между GPU и CPU;</li>
 *     <li>{@link #DRAW_INDIRECT_BUFFER}/{@link #DISPATCH_INDIRECT_BUFFER} —
 *         параметры для indirect draw/compute.</li>
 * </ul>
 *
 * @see GpuBuffer
 */
@AllArgsConstructor
@API(status = API.Status.STABLE, since = "1.7.1")
public enum BufferTarget {
    /** Вершинные атрибуты (vertex buffer). */
    ARRAY_BUFFER(GL15.GL_ARRAY_BUFFER),
    /** Индексы (index buffer). */
    ELEMENT_ARRAY_BUFFER(GL15.GL_ELEMENT_ARRAY_BUFFER),
    /** Источник для операций чтения пикселей с GPU ({@code glReadPixels}, {@code glGetTexImage} и т.п.). */
    PIXEL_PACK_BUFFER(GL21.GL_PIXEL_PACK_BUFFER),
    /** Источник для операций передачи пикселей на GPU ({@code glTexImage2D}, {@code glTexSubImage2D} и т.п.). */
    PIXEL_UNPACK_BUFFER(GL21.GL_PIXEL_UNPACK_BUFFER),
    /** Результаты transform feedback. */
    TRANSFORM_FEEDBACK_BUFFER(GL30.GL_TRANSFORM_FEEDBACK_BUFFER),
    /** Uniform buffer object (UBO). */
    UNIFORM_BUFFER(GL31.GL_UNIFORM_BUFFER),
    /** Текстурный буфер (для {@code samplerBuffer}). */
    TEXTURE_BUFFER(GL31.GL_TEXTURE_BUFFER),
    /** Источник при копировании между буферами ({@code glCopyBufferSubData}). */
    COPY_READ_BUFFER(GL31.GL_COPY_READ_BUFFER),
    /** Цель при копировании между буферами ({@code glCopyBufferSubData}). */
    COPY_WRITE_BUFFER(GL31.GL_COPY_WRITE_BUFFER),
    /** Аргументы для {@code glDrawArraysIndirect}/{@code glDrawElementsIndirect}. */
    DRAW_INDIRECT_BUFFER(GL40.GL_DRAW_INDIRECT_BUFFER),
    /** Атомарные счётчики в шейдерах. */
    ATOMIC_COUNTER_BUFFER(GL42.GL_ATOMIC_COUNTER_BUFFER),
    /** Аргументы для {@code glDispatchComputeIndirect}. */
    DISPATCH_INDIRECT_BUFFER(GL43.GL_DISPATCH_INDIRECT_BUFFER),
    /** Shader storage buffer object (SSBO). */
    SHADER_STORAGE_BUFFER(GL43.GL_SHADER_STORAGE_BUFFER),
    /** Параметры для {@code ARB_indirect_parameters} (расширение). */
    PARAMETER_BUFFER_ARB(ARBIndirectParameters.GL_PARAMETER_BUFFER_ARB);

    /** Айди типа цели использования в графическом API. **/
    public final int glId;
}