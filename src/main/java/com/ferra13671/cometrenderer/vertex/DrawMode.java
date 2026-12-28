package com.ferra13671.cometrenderer.vertex;

import com.ferra13671.cometrenderer.vertex.index.IndexBufferGenerator;
import org.apiguardian.api.API;
import org.lwjgl.opengl.GL11;

import java.io.Closeable;

/**
 * Тип отрисовки вершин.
 * <p>
 * Определяет, как вершины группируются в примитивы графического API
 * ({@code LINES}, {@code TRIANGLES}, {@code TRIANGLE_STRIP} и т.д.), и
 * опционально — генератор индексного буфера для режимов, которым нужна
 * индексация ({@link #QUADS}).
 * <p>
 * <b>Индексация.</b> Если {@link #indexBufferGenerator()} возвращает
 * {@code null} — отрисовка идёт напрямую по вершинам (без индексов);
 * {@link #getIndexCount(int)} в этом случае возвращает количество вершин.
 * Если генератор есть — отрисовка идёт по индексам, а индексный буфер
 * подготавливается лениво при первом draw (см. {@link IndexBufferGenerator}).
 * <p>
 * <b>Потокобезопасность.</b> Не потокобезопасен (индексный буфер —
 * разделяемое состояние). Все операции с DrawMode должны происходить в
 * потоке графического API.
 *
 * @param glId айди типа отрисовки в графическом API.
 * @param indexBufferGenerator генератор буффера индексов (может быть {@code null}).
 *
 * @see com.ferra13671.cometrenderer.CometRenderer#draw(com.ferra13671.cometrenderer.vertex.mesh.IMesh, boolean)
 */
@API(status = API.Status.MAINTAINED, since = "1.4")
public record DrawMode(int glId, IndexBufferGenerator indexBufferGenerator) implements Closeable {
	public static final DrawMode LINES = new DrawMode(GL11.GL_LINES, null);
	public static final DrawMode LINE_STRIP = new DrawMode(GL11.GL_LINE_STRIP, null);
	public static final DrawMode TRIANGLES = new DrawMode(GL11.GL_TRIANGLES, null);
	public static final DrawMode TRIANGLE_STRIP = new DrawMode(GL11.GL_TRIANGLE_STRIP, null);
	public static final DrawMode TRIANGLE_FAN = new DrawMode(GL11.GL_TRIANGLE_FAN, null);
	/**
	 * Квады (4 вершины → 2 треугольника). Реализован через
	 * {@code GL_TRIANGLES} + индексный буфер (6 индексов на 4 вершины).
	 * <p>
	 * <b>Внимание:</b> это разделяемая статическая константа — у неё общий
	 * {@link IndexBufferGenerator} на всё приложение. Не вызывайте
	 * {@link #close()} у {@code QUADS} во время работы с другими квадами
	 * (закроется общий индексный буфер; при следующем draw он пересоздастся,
	 * но это лишняя работа и возможный re-upload на ARB-пути). Для временного
	 * освобождения буфера — не трогайте статическую константу.
	 */
	public static final DrawMode QUADS = new DrawMode(
			GL11.GL_TRIANGLES,
			new IndexBufferGenerator(4, 6, (indexList, firstVertexIndex) ->
					indexList.indexes(
							firstVertexIndex,
							firstVertexIndex + 1,
							firstVertexIndex + 2,
							firstVertexIndex + 2,
							firstVertexIndex + 3,
							firstVertexIndex
					)
			)
	);

	/**
	 * Возвращает количество индексов для указанного количества вершин.
	 * <p>
	 * Для неиндексированных режимов ({@link #indexBufferGenerator()} == {@code null})
	 * возвращает {@code vertexCount}. Для индексированных — количество
	 * индексов, которое будет сгенерировано ({@code vertexCount / vertexCountShape * vertexCountIndexed};
	 * для QUADS: {@code vertexCount / 4 * 6}).
	 *
	 * @param vertexCount количество вершин в меше.
	 * @return количество индексов для отрисовки.
	 */
	@API(status = API.Status.MAINTAINED, since = "2.9.1")
	public int getIndexCount(int vertexCount) {
		return this.indexBufferGenerator == null ? vertexCount : this.indexBufferGenerator.getIndexCount(vertexCount);
	}

	/**
	 * Освобождает ресурсы, связанные с этим DrawMode.
	 * <p>
	 * Если у режима есть {@link #indexBufferGenerator()} — закрывает его
	 * ({@link IndexBufferGenerator#close()}). Для неиндексированных режимов —
	 * no-op.
	 * <p>
	 * Для статических констант ({@link #QUADS} и т.д.) вызывать не следует —
	 * они разделяются между всеми пользователями.
	 */
	@Override
	public void close() {
		if (this.indexBufferGenerator != null)
			this.indexBufferGenerator.close();
	}
}