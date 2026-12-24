package com.ferra13671.cometrenderer.scissor;

import com.ferra13671.cometrenderer.CometRenderer;
import org.apiguardian.api.API;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

@API(status = API.Status.STABLE, since = "1.1")
public class ScissorStack {
    private final Deque<ScissorRect> stack = new ArrayDeque<>();

    public ScissorRect push(ScissorRect rect) {
        Objects.requireNonNull(rect, "rect");

        ScissorRect scissorRect = rect;
        if (!this.stack.isEmpty())
            scissorRect = Objects.requireNonNullElse(rect.intersection(peek()), new ScissorRect(0, 0, 0, 0));

        this.stack.push(scissorRect);
        syncState();

        return scissorRect;
    }

    public ScissorRect pop() {
        ScissorRect r = this.stack.pop();
        syncState();

        return r;
    }

    @API(status = API.Status.MAINTAINED, since = "3.1")
    public ScissorRect peek() {
        return this.stack.peek();
    }

    @API(status = API.Status.MAINTAINED, since = "3.1")
    public boolean isEmpty() {
        return this.stack.isEmpty();
    }

    @API(status = API.Status.MAINTAINED, since = "3.1")
    public int size() {
        return this.stack.size();
    }

    @API(status = API.Status.MAINTAINED, since = "3.1")
    public void clear() {
        this.stack.clear();
        syncState();
    }

    @API(status = API.Status.MAINTAINED, since = "3.1")
    public ScissorScope scoped(ScissorRect rect) {
        push(rect);
        return this::pop;
    }

    private void syncState() {
        if (!this.stack.isEmpty()) {
            CometRenderer.getDevice().getPipelineStateManager().setScissor(true);
            this.stack.peek().bind();
        } else
            CometRenderer.getDevice().getPipelineStateManager().setScissor(false);
    }
}
