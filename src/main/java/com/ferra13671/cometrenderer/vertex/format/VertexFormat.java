package com.ferra13671.cometrenderer.vertex.format;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.Exceptions;
import com.ferra13671.cometrenderer.vertex.attribute.VertexAttribute;
import com.ferra13671.cometrenderer.vertex.attribute.VertexAttributeType;
import lombok.Getter;
import org.apiguardian.api.API;

import java.io.Closeable;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Формат вершины, представляющий собой структуру, используемую для привязки к буфферу вершин для последующей передачи в OpenGL и обработки рендерингом.
 * Если программа будет использоваться с буффером вершин, имеющим формат вершины, непредназначенным для данной программы, то последствия могут быть разными.
 *
 * @see VertexAttribute
 */
@API(status = API.Status.MAINTAINED, since = "1.4")
public class VertexFormat implements Closeable {
    public static final VertexFormat POSITION = VertexFormat.builder(VertexFormatType.PerVertex)
            .build();
    public static final VertexFormat POSITION_COLOR = VertexFormat.builder(VertexFormatType.PerVertex)
            .attribute("Color", VertexAttributeType.VECTOR_4_FLOAT, 1)
            .build();
    public static final VertexFormat POSITION_TEXTURE = VertexFormat.builder(VertexFormatType.PerVertex)
            .attribute("Texture", VertexAttributeType.VECTOR_2_FLOAT, 1)
            .build();
    public static final VertexFormat POSITION_COLOR_TEXTURE = POSITION_COLOR.toBuilder()
            .attribute("Texture", VertexAttributeType.VECTOR_2_FLOAT, 1)
            .build();
    public static final VertexFormat POSITION_TEXTURE_COLOR = POSITION_TEXTURE.toBuilder()
            .attribute("Color", VertexAttributeType.VECTOR_4_FLOAT, 1)
            .build();

    @Getter
    @API(status = API.Status.EXPERIMENTAL, since = "3.1")
    private final VertexFormatType type;
    /** Массив атрибутов формата вершины. **/
    @Getter
    @API(status = API.Status.INTERNAL)
    private final VertexAttribute[] vertexAttributes;
    /** Массив имен атрибутов формата вершины. **/
    private final String[] names;
    private final HashMap<String, VertexAttribute> attributesForNames = new HashMap<>();
    /** Маска формата вершины, используемая в билдере меша для проверки целостности вершины при окончании её сборки. **/
    @Getter
    @API(status = API.Status.INTERNAL)
    private final int attributesMask;
    /** Размер вершины в байтах. **/
    @Getter
    @API(status = API.Status.INTERNAL)
    private final int vertexSize;
    /** Офсеты атрибутов формата вершины. **/
    @Getter
    @API(status = API.Status.INTERNAL)
    private final int[] attributeOffsets;
    /** Буфер формата вершины, используемый для быстрой привязки атрибутов буферу вершин. **/
    private VertexFormatBuffer buffer = null;

    /**
     * @param vertexAttributes список атрибутов формата вершины.
     * @param attributeNames список имен атрибутов формата вершины.
     */
    @API(status = API.Status.INTERNAL)
    public VertexFormat(VertexFormatType type, List<VertexAttribute> vertexAttributes, List<String> attributeNames) {
        this.type = type;
        this.vertexAttributes = vertexAttributes.toArray(new VertexAttribute[0]);
        this.names = attributeNames.toArray(new String[0]);
        this.attributeOffsets = new int[this.vertexAttributes.length];
        this.attributesMask = Arrays.stream(this.vertexAttributes).mapToInt(VertexAttribute::getMask).reduce(0, (a, b) -> a | b);

        int size = 0;
        int attributeOffset = 0;
        for (int i = 0; i < this.vertexAttributes.length; i++) {
            VertexAttribute vertexAttribute = this.vertexAttributes[i];
            size += vertexAttribute.getSize();

            this.attributeOffsets[i] = attributeOffset;
            attributeOffset += vertexAttribute.getSize();

            this.attributesForNames.put(this.names[i], vertexAttribute);
        }
        this.vertexSize = size;
    }

    @Override
    public void close() {
        if (this.buffer != null) {
            CometRenderer.getDevice().deleteVertexArray(this.buffer.getGlId());

            this.buffer = null;
        }
    }

    /**
     * Возвращает Stream атрибутов вершины по остаточной маске.
     *
     * @param mask маска атрибутов вершины.
     * @return список атрибутов вершин, соответствующих маске.
     *
     * @see VertexAttribute
     */
    @API(status = API.Status.INTERNAL)
    public Stream<VertexAttribute> getAttributesFromMask(int mask) {
        return Arrays.stream(this.vertexAttributes).filter(attribute -> attribute != null && (mask & attribute.getMask()) != 0);
    }

    /**
     * Возвращает то, есть ли атрибут с нужным именем в формате вершины.
     *
     * @param name имя атрибута.
     * @return то, есть ли атрибут в формате вершины.
     */
    @API(status = API.Status.MAINTAINED, since = "3.1")
    public boolean hasAttribute(String name) {
        return this.attributesForNames.containsKey(name);
    }

    /**
     * Возвращает атрибут формата вершины по его имени.
     * Если в формате вершины атрибута с данным именем не существует, то вызовется ошибка.
     *
     * @param name имя атрибута формата вершины.
     * @return атрибут формата вершины.
     *
     * @see VertexAttribute
     */
    @API(status = API.Status.MAINTAINED)
    public VertexAttribute getAttribute(String name) {
        VertexAttribute vertexAttribute = this.attributesForNames.get(name);
        if (vertexAttribute == null)
            throw Exceptions.noSuchVertexAttribute(name);
        return vertexAttribute;
    }

    /**
     * Возвращает имя атрибута формата вершины.
     *
     * @param vertexAttribute атрибут формата вершины.
     * @return имя атрибута формата вершины.
     *
     * @see VertexAttribute
     */
    @API(status = API.Status.INTERNAL)
    public String getAttributeName(VertexAttribute vertexAttribute) {
        return this.names[vertexAttribute.getId()];
    }

    /**
     * Возвращает оффсет для данного атрибута формата вершины.
     *
     * @param vertexAttribute атрибут формата вершины.
     * @return оффсет для данного атрибута.
     */
    @API(status = API.Status.INTERNAL)
    public int getAttributeOffset(VertexAttribute vertexAttribute) {
        return this.attributeOffsets[vertexAttribute.getId()];
    }

    /**
     * Создаёт новый буфер формата вершины, если он ещё не был создан, и возвращает его.
     *
     * @param bufferSupplier метод, создающий новый буфер формата вершины.
     * @return буфер формата вершины.
     */
    @API(status = API.Status.INTERNAL)
    public VertexFormatBuffer getOrCreateBuffer(Supplier<VertexFormatBuffer> bufferSupplier) {
        if (this.buffer == null)
            this.buffer = bufferSupplier.get();

        return this.buffer;
    }

    @API(status = API.Status.EXPERIMENTAL, since = "2.7")
    public VertexFormatBuilder toBuilder() {
        VertexFormatBuilder builder = new VertexFormatBuilder(this.type);

        for (String name : this.names) {
            VertexAttribute attribute = this.attributesForNames.get(name);

            builder.attribute(name, attribute.getType(), attribute.getCount());
        }

        return builder;
    }

    /**
     * Возвращает новый сборщик формата вершины.
     *
     * @return новый сборщик формата вершины.
     */
    public static VertexFormatBuilder builder(VertexFormatType type) {
        VertexFormatBuilder builder = new VertexFormatBuilder(type);

        if (type == VertexFormatType.PerVertex)
            builder.attribute("Position", VertexAttributeType.FLOAT, 3);

        return builder;
    }
}
