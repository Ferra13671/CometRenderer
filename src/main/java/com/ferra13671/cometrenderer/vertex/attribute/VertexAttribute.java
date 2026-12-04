package com.ferra13671.cometrenderer.vertex.attribute;

import lombok.Getter;
import org.apiguardian.api.API;

/**
 * Объект, представляющий собой структурный атрибут формата вершины.
 * Совокупность нескольких таких атрибутов формата вершины составляют целостный формат вершины.
 */
@Getter
@API(status = API.Status.INTERNAL, since = "1.4")
public class VertexAttribute {
    /** Имя атрибута. **/
    private final String name;
    /** Айди атрибута в формате вершины. **/
    private final int id;
    /** Маска атрибута. **/
    private final int mask;
    /** Количество данных в атрибуте. **/
    private final int count;
    /** Количество данных в атрибуте после обработки типом атрибута. **/
    private final int typeCount;
    /** Размер атрибута в байтах. **/
    private final int size;
    private final int offset;
    /** Тип данных атрибута. **/
    private final VertexAttributeType<?> type;

    /**
     * @param id айди атрибута в формате вершины.
     * @param count количество данных в атрибуте.
     * @param type тип данных атрибута.
     */
    public VertexAttribute(String name, int id, int count, int offset, VertexAttributeType<?> type) {
        type.verify();

        this.name = name;
        this.id = id;
        this.mask = 1 << this.id;
        this.count = count;
        this.typeCount = count * (type.size() / type.offset());
        this.size = count * type.size();
        this.offset = offset;
        this.type = type;
    }
}
