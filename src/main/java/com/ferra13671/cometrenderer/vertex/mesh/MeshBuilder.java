package com.ferra13671.cometrenderer.vertex.mesh;

import com.ferra13671.cometrenderer.Exceptions;
import com.ferra13671.cometrenderer.buffer.allocator.IAllocator;
import com.ferra13671.cometrenderer.utils.Builder;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.attribute.VertexAttribute;
import com.ferra13671.cometrenderer.vertex.attribute.VertexAttributeType;
import com.ferra13671.cometrenderer.vertex.format.VertexFormat;
import com.ferra13671.cometrenderer.vertex.format.VertexFormatType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryUtil;

import java.util.stream.Collectors;

/**
 * Основная реализация сборщика меша.
 * <p>
 * Поддерживает параллельную сборку: разные экземпляры могут использоваться
 * из разных потоков (каждый поток — свой экземпляр); методы
 * {@link #build()} / {@link #buildNullable()} должны вызываться в потоке
 * графического API.
 *
 * @see IMeshBuilder
 * @see Mesh
 */
public class MeshBuilder extends Builder<Mesh> implements IMeshBuilder {
    /** Аллокатор. **/
    private final IAllocator allocator;
    /** Тип отрисовки вершин. **/
    private final DrawMode drawMode;
    /** Формат вершин. **/
    private final VertexFormat vertexFormat;
    /** Размер вершины. **/
    private final int vertexSize;
    private final int positionOffset;
    /** Маска полноценной вершины. **/
    private final int requiredMask;
    /** Закрывать аллокатор после сборки меша или нет. **/
    private final boolean closeAllocatorAfterBuild;

    private long vertexPointer = -1L;
    /** Количество вершин в сборщике. **/
    private int vertexCount;
    /** Текущая маска вершины. **/
    private int currentMask;
    /** Закрыт сборщик меша или нет. **/
    private boolean built = false;

    /**
     * @param bufferAllocator аллокатор.
     * @param drawMode тип отрисовки вершин.
     * @param vertexFormat формат вершин.
     * @param closeAllocatorAfterBuild закрывать аллокатор после сборки меша или нет.
     */
    public MeshBuilder(IAllocator bufferAllocator, DrawMode drawMode, VertexFormat vertexFormat, boolean closeAllocatorAfterBuild) {
        super("mesh");
        this.allocator = bufferAllocator;
        this.drawMode = drawMode;
        this.vertexFormat = vertexFormat;
        this.vertexSize = vertexFormat.getVertexSize();
        this.positionOffset = vertexFormat.getType() == VertexFormatType.PerVertex ? vertexFormat.getAttribute("Position").getOffset() : 0;
        this.requiredMask = vertexFormat.getType() == VertexFormatType.PerVertex ? vertexFormat.getAttributesMask() & ~1 : vertexFormat.getAttributesMask();
        this.closeAllocatorAfterBuild = closeAllocatorAfterBuild;
    }

    /**
     * Проверяет, собирается ли меш данным сборщиком или нет.
     * Если нет, то вызывается ошибка.
     */
    private void assertNotBuilt() {
        if (this.built)
            throw new IllegalStateException("MeshBuilder has been already built.");
    }

    @Override
    public Mesh buildNullable() {
        assertNotBuilt();
        assertVertexStructure();
        Mesh mesh = buildInternal();
        if (this.closeAllocatorAfterBuild)
            this.allocator.close();
        else
            this.allocator.clear();
        this.built = true;
        this.vertexPointer = -1L;
        return mesh;
    }

    @Override
    public Mesh build() {
        Mesh mesh = buildNullable();
        if (mesh == null) {
            throw new IllegalStateException("MeshBuilder was empty.");
        } else {
            return mesh;
        }
    }

    /**
     * Собирает вершины и их атрибуты в цельный меш.
     *
     * @return цельный меш.
     */
    private Mesh buildInternal() {
        return
            this.vertexCount == 0 ?
                null
                :
                this.allocator.isEmpty() ?
                    null
                    :
                    new Mesh(
                            this.allocator,
                            this.vertexFormat,
                            this.vertexCount,
                            this.drawMode
                    );
    }

    /**
     * Начинает сборку новой вершины.
     *
     * @return адрес новой вершины.
     */
    private long beginVertex() {
        assertNotBuilt();
        assertVertexStructure();

        this.currentMask = this.requiredMask;

        this.vertexCount++;

        long l = this.allocator.allocate(this.vertexSize);
        this.vertexPointer = l;

        return l;
    }

    private void assertVertexStructure() {
        if (this.vertexCount != 0 && this.currentMask != 0) {
            String missingAttributes = this.vertexFormat.getAttributesFromMask(this.currentMask).map(VertexAttribute::getName).collect(Collectors.joining(", "));
            throw Exceptions.badVertexStructure(missingAttributes);
        }
    }

    /**
     * Начинает сборку атрибута вершины.
     *
     * @param attribute атрибут вершины.
     * @return адрес атрибута.
     */
    private long beginAttribute(VertexAttribute attribute) {
        int i = this.currentMask;
        int j = i & ~attribute.getMask();

        if (j == i) {
            return -1L;
        } else {
            this.currentMask = j;
            long l = this.vertexPointer;

            if (l == -1L) {
                throw new IllegalStateException("Not currently building vertex.");
            } else {
                return l + attribute.getOffset();
            }
        }
    }

    @Override
    public IMeshBuilder beginInstance() {
        if (this.vertexFormat.getType() != VertexFormatType.PerInstance)
            throw Exceptions.badMeshStructure("beginInstance() supports only for per-instance meshes");

        beginVertex();

        return this;
    }

    @Override
    public MeshBuilder vertex(float x, float y, float z) {
        if (this.vertexFormat.getType() != VertexFormatType.PerVertex)
            throw Exceptions.badMeshStructure("vertex(x, y, z) supports only for per-vertex meshes");

        long l = beginVertex() + this.positionOffset;

        MemoryUtil.memPutFloat(l, x);
        MemoryUtil.memPutFloat(l + 4L, y);
        MemoryUtil.memPutFloat(l + 8L, z);
        return this;
    }

    private final Vector3f tempVector = new Vector3f();
    @Override
    public MeshBuilder vertex(Matrix4f matrix4f, float x, float y, float z) {
        if (this.vertexFormat.getType() != VertexFormatType.PerVertex)
            throw Exceptions.badMeshStructure("vertex(matrix4f, x, y, z) supports only for per-vertex meshes");

        this.tempVector.set(x, y, z).mulPosition(matrix4f);
        return vertex(this.tempVector.x, this.tempVector.y, this.tempVector.z);
    }

    //TODO overloads attribute(..., T), attribute(..., T, T), attribute(..., T, T, T), ...
    //TODO attribute(int id, ...)
    @Override
    @SafeVarargs
    public final <T> MeshBuilder attribute(String name, VertexAttributeType<T> attributeType, T... values) {
        long pointer = beginAttribute(this.vertexFormat.getAttribute(name));
        if (pointer != -1L)
            attributeType.uploadFunction().upload(pointer, values);

        return this;
    }
}
