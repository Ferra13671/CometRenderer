package com.ferra13671.cometrenderer.vertex.mesh;

import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.format.VertexFormat;
import org.apiguardian.api.API;

/**
 * Объект, хранящий в себе буфер вершин и различную информацию для него.
 * <p>
 * <b>Назначение.</b> Меш — это подготовленный набор вершин (в виде
 * {@link GpuBuffer}), привязанный к формату ({@link VertexFormat}) и типу
 * отрисовки ({@link DrawMode}). Готовится через {@link IMeshBuilder}
 * (обычно — {@link Mesh#builder} или
 * {@link com.ferra13671.cometrenderer.CometRenderer#createMesh}) и
 * отрисовывается через {@code CometRenderer.draw(...)}.
 * <p>
 * <b>Владение ресурсами.</b> Меш владеет своим {@link GpuBuffer}; вызов
 * {@link #close()} освобождает буфер ({@code GpuBuffer.close}). После
 * закрытия меш нельзя использовать для отрисовки — операции на его буфере
 * будут бросать {@link IllegalStateException}.
 * <p>
 * <b>Идемпотентность.</b> Повторные {@code close()} не дают эффекта.
 * <p>
 * <b>Потокобезопасность.</b> Не потокобезопасен.
 *
 * @see IMeshBuilder
 * @see Mesh
 * @see GpuBuffer
 */
@API(status = API.Status.MAINTAINED, since = "1.7")
public interface IMesh extends AutoCloseable {

    /**
     * Возвращает количество вершин для буфера вершин.
     *
     * @return количество вершин для буфера вершин.
     */
    int getVertexCount();

    /**
     * Возвращает количество индексов для буфера индексов.
     * <p>
     * Для неиндексированных режимов (где {@link DrawMode#indexBufferGenerator()}
     * возвращает {@code null}) совпадает с {@link #getVertexCount()}.
     *
     * @return количество индексов для буфера индексов.
     */
    int getIndexCount();

    /**
     * Возвращает буфер вершин.
     *
     * @return буфер вершин.
     */
    GpuBuffer getVertexBuffer();

    /**
     * Возвращает тип отрисовки вершин.
     *
     * @return тип отрисовки вершин.
     */
    DrawMode getDrawMode();

    /**
     * Возвращает формат вершин.
     *
     * @return формат вершин.
     */
    VertexFormat getVertexFormat();

    /**
     * Закрывает меш и освобождает его {@link GpuBuffer}.
     * <p>
     * Идемпотентен: повторные вызовы не дают эффекта. После закрытия
     * меш нельзя использовать для отрисовки.
     */
    @Override
    void close();
}