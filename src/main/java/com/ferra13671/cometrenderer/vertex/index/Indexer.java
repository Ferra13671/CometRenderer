package com.ferra13671.cometrenderer.vertex.index;

import org.apiguardian.api.API;

/**
 * Объект, обрабатывающий и разбивающий вершины на множество индексов.
 */
@API(status = API.Status.MAINTAINED, since = "1.4")
public interface Indexer {

	void accept(IndexList indexList, int firstVertexIndex);
}