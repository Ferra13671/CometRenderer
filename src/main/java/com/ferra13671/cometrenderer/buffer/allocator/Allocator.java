package com.ferra13671.cometrenderer.buffer.allocator;

import com.ferra13671.cometrenderer.Exceptions;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;

public class Allocator implements IAllocator {
    private static final MemoryUtil.MemoryAllocator ALLOCATOR = MemoryUtil.getAllocator(false);
    private long pointer;
    private long offset;
    private final int size;
    private final ByteBuffer cachedBuffer;

    protected boolean closed;

    public Allocator(int size) {
        this.pointer = ALLOCATOR.malloc(size);
        this.size = size;
        this.cachedBuffer = MemoryUtil.memByteBuffer(this.pointer, this.size);
    }

    public long allocate(int size) {
        assertClosed();

        if (this.offset + size > this.size)
            throw Exceptions.allocatorOverflow(size, this.size, this.size - this.offset);

        long address = this.offset;
        this.offset += size;
        return this.pointer + address;
    }

    @Override
    public boolean isEmpty() {
        assertClosed();

        return this.offset == 0L;
    }

    @Override
    public void clear() {
        assertClosed();

        this.offset = 0L;
    }

    @Override
    public ByteBuffer getBuffer() {
        assertClosed();

        this.cachedBuffer
                .position(0)
                .limit((int) this.offset);

        return this.cachedBuffer;
    }

    private void assertClosed() {
        if (this.closed)
            throw new IllegalStateException("Allocator is closed.");
    }

    @Override
    public void close() {
        if (!this.closed) {
            this.closed = true;

            ALLOCATOR.free(this.pointer);
            this.pointer = 0L;
        }
    }
}
