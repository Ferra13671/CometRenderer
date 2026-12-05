package com.ferra13671.cometrenderer.vertex.mesh;

import com.ferra13671.cometrenderer.vertex.attribute.VertexAttributeType;
import org.apiguardian.api.API;
import org.joml.Matrix4f;

/**
 * Объект, собирающий вершины в цельный меш.
 *
 * @see IMesh
 */
@API(status = API.Status.MAINTAINED, since = "1.7")
public interface IMeshBuilder {

    IMesh build();

    IMesh buildNullable();

    /**
     * Начинает новый инстанс в сборщике меша.
     * <p>
     * Доступен только для форматов с {@link com.ferra13671.cometrenderer.vertex.format.VertexFormatType#PerInstance}
     *
     * @return сборщик меша.
     */
    @API(status = API.Status.EXPERIMENTAL, since = "3.1")
    IMeshBuilder beginInstance();

    /**
     * Начинает новую вершину в сборщике меша.
     * <p>
     * Доступен только для форматов с {@link com.ferra13671.cometrenderer.vertex.format.VertexFormatType#PerVertex}
     *
     * @param x координата вершины по X.
     * @param y координата вершины по Y.
     * @param z координата вершины по Z.
     * @return сборщик меша.
     */
    IMeshBuilder vertex(float x, float y, float z);

    /**
     * Начинает новую вершину в сборщике меша.
     * <p>
     * Доступен только для форматов с {@link com.ferra13671.cometrenderer.vertex.format.VertexFormatType#PerVertex}
     *
     * @param matrix4f матрица, обрабатывающая координаты вершины.
     * @param x координата вершины по X.
     * @param y координата вершины по Y.
     * @param z координата вершины по Z.
     * @return сборщик меша.
     */
    IMeshBuilder vertex(Matrix4f matrix4f, float x, float y, float z);

    /**
     * Добавляет атрибут к последней созданной вершине в сборщике.
     *
     * @param name имя атрибута.
     * @param attributeType тип атрибута.
     * @param values значения атрибута.
     * @return сборщик меша.
     * @param <S> тип значений, передаваемых в атрибут.
     */
    <S> IMeshBuilder attribute(String name, VertexAttributeType<S> attributeType, S... values);
}
