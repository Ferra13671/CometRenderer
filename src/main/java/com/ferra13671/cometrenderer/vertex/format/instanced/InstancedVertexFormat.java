package com.ferra13671.cometrenderer.vertex.format.instanced;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.Exceptions;
import com.ferra13671.cometrenderer.vertex.format.VertexFormat;
import com.ferra13671.cometrenderer.vertex.format.VertexFormatType;
import lombok.Getter;
import org.apiguardian.api.API;

import java.io.Closeable;
import java.util.function.Supplier;

@API(status = API.Status.EXPERIMENTAL, since = "3.1")
public class InstancedVertexFormat implements Closeable {
    @Getter
    private final VertexFormat perVertexFormat;
    @Getter
    private final VertexFormat perInstanceFormat;

    private InstancedVertexFormatBuffer buffer = null;

    public InstancedVertexFormat(VertexFormat perVertexFormat, VertexFormat perInstanceFormat) {
        if (perVertexFormat.getType() != VertexFormatType.PerVertex)
            throw Exceptions.wrongVertexFormatType(perVertexFormat.getType(), VertexFormatType.PerVertex);
        if (perInstanceFormat.getType() != VertexFormatType.PerInstance)
            throw Exceptions.wrongVertexFormatType(perInstanceFormat.getType(), VertexFormatType.PerInstance);

        this.perVertexFormat = perVertexFormat;
        this.perInstanceFormat = perInstanceFormat;
    }

    @API(status = API.Status.INTERNAL)
    public InstancedVertexFormatBuffer getOrCreateBuffer(Supplier<InstancedVertexFormatBuffer> supplier) {
        if (this.buffer == null)
            this.buffer = supplier.get();

        return this.buffer;
    }

    @Override
    public void close() {
        if (this.buffer != null) {
            CometRenderer.getDevice().deleteVertexArray(this.buffer.getGlId());

            this.buffer = null;
        }
    }
}
