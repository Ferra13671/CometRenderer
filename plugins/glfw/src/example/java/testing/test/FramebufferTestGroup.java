package testing.test;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.Config;
import com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferImpl;
import com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferInfo;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import testing.TestGroup;

import java.awt.*;
import java.util.Arrays;

import static testing.EngineTestSupport.*;
import static testing.TestRunner.*;
import static testing.TestRunner.assertTrue;

public class FramebufferTestGroup extends TestGroup {

    public FramebufferTestGroup() {
        super("Framebuffer");

        add("framebuffer creation and attachment ids", () -> {
            FramebufferImpl colorOnly = createTestFramebuffer("fb_color_only", 8, 8, Color.BLACK, false, false);
            FramebufferImpl full = createTestFramebuffer("fb_full", 8, 8, Color.BLACK, true, true);
            try {
                assertTrue(colorOnly.isUseColor(), "colorOnly useColor");
                assertFalse(colorOnly.isUseDepth(), "colorOnly useDepth false");
                assertFalse(colorOnly.isUseStencil(), "colorOnly useStencil false");
                assertTrue(colorOnly.getColorTextureId() > 0, "colorOnly color tex");
                assertEquals(-1, colorOnly.getDepthAndStencilTextureId(), "colorOnly no depth tex");

                assertTrue(full.isUseDepth(), "full useDepth");
                assertTrue(full.isUseStencil(), "full useStencil");
                assertTrue(full.getColorTextureId() > 0, "full color tex");
                assertTrue(full.getDepthAndStencilTextureId() > 0, "full depth/stencil tex");
                assertNoGlError("framebuffer creation");
            } finally {
                closeFramebuffer(full);
                closeFramebuffer(colorOnly);
            }
        });

        add("bind sets viewport, bind(false) does not", () -> {
            FramebufferImpl fb = createTestFramebuffer("fb_viewport", 7, 5, Color.BLACK, false, false);
            try {
                fb.bind(true);
                assertEquals(fb.getId(), glGetInteger(GL30.GL_FRAMEBUFFER_BINDING), "bound framebuffer");
                int[] vp = glGetIntegerv(GL11.GL_VIEWPORT, 4);
                assertEquals(0, vp[0], "viewport x");
                assertEquals(0, vp[1], "viewport y");
                assertEquals(7, vp[2], "viewport w");
                assertEquals(5, vp[3], "viewport h");

                CometRenderer.getDevice().getPipelineStateManager().setViewport(1, 2, 3, 4);
                fb.bind(false);
                int[] vp2 = glGetIntegerv(GL11.GL_VIEWPORT, 4);
                assertEquals(1, vp2[0], "viewport x preserved");
                assertEquals(2, vp2[1], "viewport y preserved");
                assertEquals(3, vp2[2], "viewport w preserved");
                assertEquals(4, vp2[3], "viewport h preserved");
                assertNoGlError("bind viewport");
            } finally {
                closeFramebuffer(fb);
            }
        });

        add("bindRead/bindDraw independent bindings", () -> {
            FramebufferImpl a = createTestFramebuffer("fb_read", 4, 4, Color.BLACK, false, false);
            FramebufferImpl b = createTestFramebuffer("fb_draw", 4, 4, Color.BLACK, false, false);
            try {
                a.bindRead();
                b.bindDraw(false);
                assertEquals(a.getId(), glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING), "read binding a");
                assertEquals(b.getId(), glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING), "draw binding b");
                assertNoGlError("bindRead/bindDraw");
            } finally {
                closeFramebuffer(b);
                closeFramebuffer(a);
            }
        });

        add("resize changes dimensions and ignores non-positive sizes", () -> {
            FramebufferImpl fb = createTestFramebuffer("fb_resize", 4, 4, Color.BLACK, false, false);
            try {
                fb.resize(8, 6);
                assertEquals(8, fb.getWidth(), "width after resize");
                assertEquals(6, fb.getHeight(), "height after resize");
                assertTrue(fb.getColorTextureId() > 0, "color texture after resize");

                fb.resize(0, 10);
                assertEquals(8, fb.getWidth(), "width unchanged after 0");
                assertEquals(6, fb.getHeight(), "height unchanged after 0");

                fb.resize(10, 0);
                assertEquals(8, fb.getWidth(), "width unchanged after height 0");
                assertEquals(6, fb.getHeight(), "height unchanged after height 0");

                fb.resize(-1, -1);
                assertEquals(8, fb.getWidth(), "width unchanged after negative");
                assertEquals(6, fb.getHeight(), "height unchanged after negative");
                assertNoGlError("resize");
            } finally {
                closeFramebuffer(fb);
            }
        });

        add("clearColor readback", () -> {
            FramebufferImpl fb = createTestFramebuffer("fb_clear_color", 4, 4, new Color(255, 0, 0, 255), false, false);
            try {
                prepareRenderTarget(fb);
                fb.clearColor();
                assertNoGlError("clearColor");
                int[] px = readPixelRGBA(fb, 2, 2);
                assertTrue(px[0] > 200 && px[1] < 50 && px[2] < 50,
                        "cleared pixel red, got " + Arrays.toString(px));
            } finally {
                closeFramebuffer(fb);
            }
        });

        add("blit color and keeps target bound", () -> {
            FramebufferImpl src = createTestFramebuffer("fb_blit_src", 8, 8, new Color(255, 0, 0, 255), false, false);
            FramebufferImpl dst = createTestFramebuffer("fb_blit_dst", 8, 8, Color.BLACK, false, false);
            try {
                prepareRenderTarget(src);
                src.clearColor();
                prepareRenderTarget(dst);
                dst.clearColor();

                src.blit(dst, false, false);
                assertNoGlError("blit");
                assertEquals(dst.getId(), glGetInteger(GL30.GL_FRAMEBUFFER_BINDING), "target bound after blit");

                int[] px = readPixelRGBA(dst, 4, 4);
                assertTrue(px[0] > 200 && px[1] < 50 && px[2] < 50,
                        "blitted pixel red, got " + Arrays.toString(px));
            } finally {
                closeFramebuffer(dst);
                closeFramebuffer(src);
            }
        });

        add("close is idempotent and guarded methods throw", () -> {
            FramebufferImpl fb = createTestFramebuffer("fb_close", 4, 4, Color.BLACK, false, false);
            fb.close();
            fb.close(); // idempotent

            assertThrows(IllegalStateException.class, fb::getWidth, "getWidth after close");
            assertThrows(IllegalStateException.class, fb::getHeight, "getHeight after close");
            assertThrows(IllegalStateException.class, fb::getColorTextureId, "getColorTextureId after close");
            assertThrows(IllegalStateException.class, () -> fb.resize(8, 8), "resize after close");
            assertThrows(IllegalStateException.class, () -> fb.bind(true), "bind after close");
            assertThrows(IllegalStateException.class, fb::bindRead, "bindRead after close");
            assertThrows(IllegalStateException.class, () -> fb.bindDraw(true), "bindDraw after close");
            assertThrows(IllegalStateException.class, fb::clearColor, "clearColor after close");
            assertThrows(IllegalStateException.class, fb::clearAll, "clearAll after close");
            assertNoGlError("framebuffer close");
        });

        add("invalid framebuffer configurations rejected", () -> {
            assertFramebufferRejected(FramebufferInfo.builder()
                            .name("fb_zero_width").width(0).height(4)
                            .useColor(true).useDepth(false).useStencil(false).build(),
                    "width 0 must be rejected");

            assertFramebufferRejected(FramebufferInfo.builder()
                            .name("fb_neg").width(-1).height(-1)
                            .useColor(true).useDepth(false).useStencil(false).build(),
                    "negative size must be rejected");

            assertFramebufferRejected(FramebufferInfo.builder()
                            .name("fb_no_attachments").width(4).height(4)
                            .useColor(false).useDepth(false).useStencil(false).build(),
                    "no color/depth must be rejected");

            assertFramebufferRejected(FramebufferInfo.builder()
                            .name("fb_stencil_without_depth").width(4).height(4)
                            .useColor(true).useDepth(false).useStencil(true).build(),
                    "stencil without depth must be rejected");
        });

        add("FramebufferInfo defaults come from Config", () -> {
            Config cfg = CometRenderer.getConfig();
            FramebufferInfo info = FramebufferInfo.builder()
                    .name("defaults-test").width(4).height(4).build();

            assertEquals(cfg.getDefaultClearColor(), info.getClearColor(), "clearColor from config");
            assertEquals((float) cfg.getDefaultClearDepth(), (float) info.getClearDepth(), 0.0001f, "clearDepth from config");
            assertEquals(cfg.getDefaultClearStencil(), info.getClearStencil(), "clearStencil from config");
        });

        addLeakCheck();
    }

    @Override
    public void beforeGroup() throws Throwable {
        resetRendererState();
        super.beforeGroup();
    }

    private static void assertFramebufferRejected(FramebufferInfo info, String message) {
        FramebufferImpl fb = null;
        boolean thrown = false;
        try {
            fb = new FramebufferImpl(info);
        } catch (Throwable t) {
            thrown = true;
        } finally {
            if (fb != null)
                fb.close();
        }
        if (!thrown)
            throw new AssertionError(message);
    }
}
