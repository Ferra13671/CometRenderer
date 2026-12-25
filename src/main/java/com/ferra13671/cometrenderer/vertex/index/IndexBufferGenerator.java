package com.ferra13671.cometrenderer.vertex.index;

import com.ferra13671.cometrenderer.buffer.BufferTarget;
import com.ferra13671.cometrenderer.buffer.BufferUsage;
import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.utils.MathUtils;
import lombok.Getter;
import org.apiguardian.api.API;
import org.lwjgl.system.MemoryUtil;

import java.io.Closeable;
import java.nio.ByteBuffer;

/**
 * Объект, представляющий собой сборщик буффера индексов для определенного буффера вершин.
 * Данный сборщик позволяет разбивать при помощи индексов объекты на множество составляющих.
 *
 * @see Indexer
 * @see IndexType
 * @see GpuBuffer
 */
@API(status = API.Status.MAINTAINED, since = "1.4")
public final class IndexBufferGenerator implements Closeable {
	/** Количество вершин до индексирования. **/
	@Getter
	private final int vertexCountShape;
	/** Количество вершин после индексирования. **/
	@Getter
	private final int vertexCountIndexed;
	/** Индексатор. **/
	private final Indexer indexer;
	/** Буффер индексов. **/
	private GpuBuffer indexBuffer;
	/** Тип индексов. **/
	@Getter
	private IndexType indexType = IndexType.SHORT;
	/** Прошлый требуемый размер. Необходимо для того, что бы если несколько раз отрисовывать одни и те же вершины, то не нужно было каждый раз создавать новый буффер индексов. **/
	private int size;

	public IndexBufferGenerator(int vertexCountShape, int vertexCountIndexed, Indexer indexer) {
		this.vertexCountShape = vertexCountShape;
		this.vertexCountIndexed = vertexCountIndexed;
		this.indexer = indexer;
	}

	/**
	 * Возвращает количество индексов для данного количества вершин.
	 *
	 * @param vertices количество вершин, для которых нужно подсчитать количество индексов.
	 * @return количество индексов для данного количества вершин.
	 */
	public int getIndexCount(int vertices) {
		return vertices / this.vertexCountShape * this.vertexCountIndexed;
	}

	/**
	 * Возвращает буффер вершин с требуемым количеством индексов.
	 *
	 * @param requiredSize требуемый размер.
	 * @return буффер вершин с требуемым количеством индексов.
	 */
	public GpuBuffer getIndexBuffer(int requiredSize) {
		if (requiredSize > this.size) {
			if (this.indexBuffer != null)
				this.indexBuffer.close();

			this.indexBuffer = generateIndexBuffer(requiredSize);
			this.size = requiredSize;
		}
		return this.indexBuffer;
	}

	@Override
	public void close() {
		if (this.indexBuffer != null) {
			this.indexBuffer.close();
			this.indexBuffer = null;
			this.size = 0;
		}
	}

	private GpuBuffer generateIndexBuffer(int requiredSize) {
		requiredSize = MathUtils.roundUpToMultiple(requiredSize, this.vertexCountIndexed);

		this.indexType = IndexType.best(requiredSize);
		ByteBuffer buffer = MemoryUtil.memAlloc(requiredSize * indexType.bytes);

		int shapeCount = requiredSize / this.vertexCountIndexed;
		try {
			for (int i = 0; i < shapeCount; i++)
				this.indexer.accept(
						new IndexList() {
							@Override
							public void index(int index) {
								indexType.putConsumer.accept(buffer, index);
							}

							@Override
							public void indexes(int... indexes) {
								for (int index : indexes)
									index(index);
							}
						},
						i * this.vertexCountShape
				);

			buffer.flip();

			return new GpuBuffer(buffer, BufferUsage.STATIC_DRAW, BufferTarget.ELEMENT_ARRAY_BUFFER, true);
		} finally {
			MemoryUtil.memFree(buffer);
		}
	}
}