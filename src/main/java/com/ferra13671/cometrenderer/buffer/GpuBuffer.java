package com.ferra13671.cometrenderer.buffer;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.utils.Bindable;
import lombok.Getter;
import org.apiguardian.api.API;

import java.nio.ByteBuffer;

/**
 * Буффер, хранящийся на GPU и используемый в различных направлениях.
 */
@API(status = API.Status.MAINTAINED, since = "1.7.1")
public class GpuBuffer implements Bindable, AutoCloseable {
    /** Айди буффера в OpenGL. **/
    private final int id;
    /** Тип использования буффера. **/
    @Getter
    private final BufferUsage usage;
    /** Тип цели использования буффера. **/
    @Getter
    private final BufferTarget target;
    /** Закрыт буффер или нет. **/
    private boolean closed = false;

    /**
     * @param data информация, которая будет добавлена в GPU буффер.
     * @param usage тип использования буффера.
     * @param target тип цели использования буффера.
     */
    public GpuBuffer(ByteBuffer data, BufferUsage usage, BufferTarget target, boolean meshBuffer) {
        this(usage, target);

        if (meshBuffer)
            CometRenderer.getDevice().getMeshBufferManager().allocateMeshBuffer(this, data);
        else
            CometRenderer.getDevice().getDirectStateManager().bufferData(this, data);
    }

    /**
     * @param capacity размер буффера.
     * @param usage тип использования буффера.
     * @param target тип цели использования буффера.
     */
    public GpuBuffer(int capacity, BufferUsage usage, BufferTarget target) {
        this(usage, target);

        CometRenderer.getDevice().getDirectStateManager().bufferData(this, capacity);
    }

    private GpuBuffer(BufferUsage usage, BufferTarget target) {
        this.id = CometRenderer.getDevice().createBuffer();
        this.usage = usage;
        this.target = target;
    }

    public int getId() {
        assertClosed();

        return this.id;
    }

    @Override
    public void bind() {
        assertClosed();

        CometRenderer.getDevice().getPipelineStateManager().bindBuffer(this.target, this.id);
    }

    private void assertClosed() {
        if (this.closed)
            throw new IllegalStateException("GpuBuffer is closed.");
    }

    @Override
    public void close() {
        if (!this.closed)
            CometRenderer.getDevice().deleteBuffer(getId());
        this.closed = true;
    }
}
