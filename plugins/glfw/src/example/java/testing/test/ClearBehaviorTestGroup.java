package testing.test;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferImpl;
import com.ferra13671.cometrenderer.device.state.PipelineStateManager;
import com.ferra13671.cometrenderer.glsl.GLProgram;
import com.ferra13671.cometrenderer.scissor.ScissorRect;
import com.ferra13671.cometrenderer.scissor.ScissorStack;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.format.VertexFormat;
import com.ferra13671.cometrenderer.vertex.mesh.IMesh;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;
import testing.TestGroup;

import java.awt.Color;
import java.nio.ByteBuffer;

import static testing.EngineTestSupport.*;
import static testing.TestRunner.*;

public final class ClearBehaviorTestGroup extends TestGroup {

    public ClearBehaviorTestGroup() {
        super("Framebuffer clear behavior");

        add("clearColor respects scissor test", () -> {
            resetRendererState();
            FramebufferImpl fb = createTestFramebuffer("fb_clear_scissor", 8, 8, new Color(0, 255, 0, 255), false, false);
            GLProgram program = createSolidColorProgram("clear_scissor_prog", 1f, 0f, 0f, 1f);
            IMesh mesh = CometRenderer.createMesh(DrawMode.QUADS, VertexFormat.POSITION, b -> b
                    .vertex(-1f, -1f, 0f).vertex(1f, -1f, 0f)
                    .vertex(1f, 1f, 0f).vertex(-1f, 1f, 0f));
            ScissorStack ss = CometRenderer.getScissorStack();
            try {
                prepareRenderTarget(fb);
                fb.clearColor();                       // зелёный

                CometRenderer.setCurrentProgram(program);
                CometRenderer.draw(mesh, false);       // красный

                int[] before = readPixelRGBA(fb, 6, 6);
                assertTrue(before[0] > 200 && before[1] < 50,
                        "initially red, got " + java.util.Arrays.toString(before));

                ss.push(new ScissorRect(0, 0, 4, 4));   // scissor: только нижняя-левая четверть
                fb.clearColor();                         // очистит ТОЛЬКО область внутри scissor

                int[] inside = readPixelRGBA(fb, 2, 2);
                assertTrue(inside[1] > 200 && inside[0] < 50,
                        "inside scissor should be green, got " + java.util.Arrays.toString(inside));

                int[] outside = readPixelRGBA(fb, 6, 6);
                assertTrue(outside[0] > 200 && outside[1] < 50,
                        "outside scissor should stay red, got " + java.util.Arrays.toString(outside));

                assertNoGlError("clearColor respects scissor");
            } finally {
                closeScissorStack(ss);
                closeMesh(mesh);
                closeProgram(program);
                closeFramebuffer(fb);
            }
        });

        add("clearColor works with colorMask=false", () -> {
            resetRendererState();
            FramebufferImpl fb = createTestFramebuffer("fb_clear_cmask", 8, 8, new Color(0, 255, 0, 255), false, false);
            GLProgram program = createSolidColorProgram("clear_cmask_prog", 1f, 0f, 0f, 1f);
            IMesh mesh = CometRenderer.createMesh(DrawMode.QUADS, VertexFormat.POSITION, b -> b
                    .vertex(-1f, -1f, 0f).vertex(1f, -1f, 0f)
                    .vertex(1f, 1f, 0f).vertex(-1f, 1f, 0f));
            PipelineStateManager psm = CometRenderer.getDevice().getPipelineStateManager();
            try {
                prepareRenderTarget(fb);
                CometRenderer.setCurrentProgram(program);
                CometRenderer.draw(mesh, false);       // красный

                psm.setColorMask(false, false, false, false);
                fb.clearColor();                        // должно очистить зелёным (force mask)

                int[] after = readPixelRGBA(fb, 4, 4);
                assertTrue(after[1] > 200 && after[0] < 50,
                        "cleared green despite colorMask=false, got " + java.util.Arrays.toString(after));

                boolean[] cm = new boolean[4];
                psm.getColorMask(cm);
                assertFalse(cm[0], "colorMask.R restored to false");
                assertFalse(cm[1], "colorMask.G restored to false");
                assertFalse(cm[2], "colorMask.B restored to false");
                assertFalse(cm[3], "colorMask.A restored to false");
                assertNoGlError("clearColor with colorMask=false");
            } finally {
                psm.setColorMask(true, true, true, true);
                closeMesh(mesh);
                closeProgram(program);
                closeFramebuffer(fb);
            }
        });

        add("clearStencil works with stencilMask=false", () -> {
            resetRendererState();
            FramebufferImpl fb = createTestFramebuffer("fb_clear_smask", 4, 4, Color.BLACK, true, true);
            PipelineStateManager psm = CometRenderer.getDevice().getPipelineStateManager();
            try {
                prepareRenderTarget(fb);

                // Записываем ненулевое значение в stencil (mask по умолчанию — 0xFF)
                fb.bind(false);
                GL11.glClearStencil(5);
                GL11.glClear(GL11.GL_STENCIL_BUFFER_BIT);
                assertEquals(5, readStencil(fb, 2, 2), "stencil initially 5");

                psm.setStencilMask(false);
                fb.clearStencil();                       // должно обнулить (force mask=true → clear → restore false)

                assertEquals(0, readStencil(fb, 2, 2), "stencil cleared despite stencilMask=false");
                assertFalse(psm.getStencilMask(), "stencilMask restored to false");
                assertNoGlError("clearStencil with stencilMask=false");
            } finally {
                psm.setStencilMask(true);
                closeFramebuffer(fb);
            }
        });

        add("clearColor restores previous draw framebuffer", () -> {
            resetRendererState();
            FramebufferImpl fb = createTestFramebuffer("fb_clear_restore", 8, 8, Color.BLACK, false, false);
            FramebufferImpl guard = createTestFramebuffer("fb_clear_guard", 8, 8, Color.BLACK, false, false);
            try {
                prepareRenderTarget(guard);
                int before = glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
                assertEquals(guard.getId(), before, "guard bound as draw");

                fb.clearColor();

                int after = glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
                assertEquals(before, after, "draw framebuffer restored after clearColor");
                assertNoGlError("clearColor restores draw framebuffer");
            } finally {
                closeFramebuffer(guard);
                closeFramebuffer(fb);
            }
        });

        addLeakCheck();
    }

    private static int readStencil(FramebufferImpl fb, int x, int y) {
        fb.bindRead();
        GL11.glReadBuffer(GL30.GL_COLOR_ATTACHMENT0);
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
        ByteBuffer buf = MemoryUtil.memAlloc(1);
        try {
            buf.clear();
            GL11.glReadPixels(x, y, 1, 1, GL11.GL_STENCIL_INDEX, GL11.GL_UNSIGNED_BYTE, buf);
            return buf.get(0) & 0xFF;
        } finally {
            MemoryUtil.memFree(buf);
        }
    }
}