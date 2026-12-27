package testing.test;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferImpl;
import com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferInfo;
import com.ferra13671.cometrenderer.sampler.GLSampler;
import com.ferra13671.cometrenderer.texture.ColorMode;
import com.ferra13671.cometrenderer.texture.GLTexture;
import com.ferra13671.cometrenderer.texture.TextureFiltering;
import com.ferra13671.cometrenderer.texture.TextureWrapping;
import com.ferra13671.cometrenderer.texture.atlas.TextureAtlas;
import com.ferra13671.cometrenderer.texture.gif.GLGif;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;
import testing.TestGroup;

import java.awt.*;
import java.io.ByteArrayInputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

import static testing.EngineTestSupport.*;
import static testing.TestRunner.*;
import static testing.TestRunner.assertThrows;

public class TextureTestGroup extends TestGroup {

    public TextureTestGroup() {
        super("Textures / Atlas / GIF");

        add("GLTexture create/parameters/close", () -> {
            GLTexture tex = createColorTexture("test_tex_basic", 4, 4);
            try {
                assertTrue(tex.getId() > 0, "texture id");
                tex.setFiltering(TextureFiltering.SMOOTH);
                assertEquals(TextureFiltering.SMOOTH, tex.getFiltering(), "filtering");
                tex.setWrapping(TextureWrapping.DEFAULT);
                assertEquals(TextureWrapping.DEFAULT, tex.getWrapping(), "wrapping");
                tex.bind();
                assertNoGlError("bind texture");
            } finally {
                closeTexture(tex);
            }

            assertThrows(IllegalStateException.class, tex::getId, "getId after close");
            assertThrows(IllegalStateException.class, tex::bind, "bind after close");
            assertThrows(IllegalStateException.class, () -> tex.setFiltering(TextureFiltering.SMOOTH), "setFiltering after close");
            assertThrows(IllegalStateException.class, () -> tex.setWrapping(TextureWrapping.DEFAULT), "setWrapping after close");
            tex.close(); // idempotent
        });

        add("GLTexture cutTexture dimensions and framebuffer binding preservation", () -> {
            GLTexture base = createColorTexture("test_cut_base", 8, 8);
            GLTexture cut = null;
            FramebufferImpl guard = createTestFramebuffer("test_cut_guard", 4, 4, Color.BLACK, false, false);
            try {
                prepareRenderTarget(guard);
                guard.clearColor();
                int beforeBinding = glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);

                cut = base.cutTexture(0f, 0f, 0.5f, 0.5f);
                assertEquals(4, cut.getWidth(), "cut width");
                assertEquals(4, cut.getHeight(), "cut height");
                assertNoGlError("cutTexture");

                int afterBinding = glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
                assertEquals(beforeBinding, afterBinding, "framebuffer binding preserved after cutTexture");
            } finally {
                closeTexture(cut);
                closeFramebuffer(guard);
                closeTexture(base);
            }
        });

        add("GLTexture drawImage copies pixels", () -> {
            GLTexture src = createColorTexture("test_draw_src", 4, 4);
            GLTexture dst = createColorTexture("test_draw_dst", 8, 8);
            FramebufferImpl tmp = null;
            try {
                tmp = new FramebufferImpl(FramebufferInfo.builder()
                        .name("test_draw_src_fb")
                        .width(4)
                        .height(4)
                        .useColor(true)
                        .useDepth(false)
                        .useStencil(false)
                        .clearColor(new Color(255, 0, 0, 255))
                        .build());

                GLTexture tmpColor = tmp.getColorTexture();
                tmpColor.close();
                tmp.setColorTexture(src);
                tmp.clearColor();
                tmp.setColorTexture(null);
                tmp.close();
                tmp = null;

                dst.drawImage(src, 0, 0);
                assertNoGlError("drawImage");

                int pixelSize = dst.getColorMode().pixelSize();
                assertEquals(4, pixelSize, "test expects RGBA8-like color mode");
                ByteBuffer buf = MemoryUtil.memAlloc(dst.getWidth() * dst.getHeight() * pixelSize);
                try {
                    CometRenderer.getDevice().getDirectStateManager().copyTextureToBuffer(dst, buf);
                    int[] px = new int[]{
                            buf.get(0) & 0xFF,
                            buf.get(1) & 0xFF,
                            buf.get(2) & 0xFF,
                            buf.get(3) & 0xFF
                    };
                    assertTrue(px[0] > 200 && px[1] < 50 && px[2] < 50,
                            "copied pixel should be red, got " + Arrays.toString(px));
                } finally {
                    MemoryUtil.memFree(buf);
                }
            } finally {
                closeFramebuffer(tmp);
                closeTexture(dst);
                closeTexture(src);
            }
        });

        add("GLTexture setFiltering(null) resets to DEFAULT", () -> {
            GLTexture tex = createColorTexture("tex_null_filter", 4, 4);
            try {
                tex.setFiltering(TextureFiltering.SMOOTH);
                assertEquals(TextureFiltering.SMOOTH, tex.getFiltering(), "SMOOTH set");
                tex.setFiltering(null);
                assertEquals(TextureFiltering.DEFAULT, tex.getFiltering(), "null → DEFAULT");

                tex.setWrapping(TextureWrapping.REPEAT);
                assertEquals(TextureWrapping.REPEAT, tex.getWrapping(), "REPEAT set");
                tex.setWrapping(null);
                assertEquals(TextureWrapping.DEFAULT, tex.getWrapping(), "null → DEFAULT");
            } finally {
                closeTexture(tex);
            }
        });

        add("GLSampler guards after close", () -> {
            GLSampler sampler = new GLSampler();
            sampler.setFiltering(TextureFiltering.SMOOTH);   // до close — ок
            sampler.setWrapping(TextureWrapping.DEFAULT);
            int id = sampler.getId();
            assertTrue(id > 0, "sampler id");

            sampler.close();
            sampler.close();                                  // идемпотентно

            assertThrows(IllegalStateException.class, sampler::getId, "getId after close");
            assertThrows(IllegalStateException.class, () -> sampler.setFiltering(TextureFiltering.SMOOTH), "setFiltering after close");
            assertThrows(IllegalStateException.class, () -> sampler.setWrapping(TextureWrapping.DEFAULT), "setWrapping after close");
            assertNoGlError("GLSampler guards");
        });

        add("TextureAtlas borders/filtering/close", () -> {
            GLTexture a = createColorTexture("atlas_a", 4, 4);
            GLTexture b = createColorTexture("atlas_b", 8, 8);
            GLTexture c = createColorTexture("atlas_c", 2, 16);

            TextureAtlas atlas = new TextureAtlas("test_atlas", List.of(a, b, c));
            a.close();
            b.close();
            c.close();

            try {
                assertFalse(atlas.isClosed(), "atlas not closed");
                assertTrue(atlas.getWidth() >= 8, "atlas width");
                assertTrue(atlas.getHeight() >= 16, "atlas height");
                assertNotNull(atlas.getBorder("atlas_a"), "border a");
                assertNotNull(atlas.getBorder("atlas_b"), "border b");
                assertNotNull(atlas.getBorder("atlas_c"), "border c");
                assertNull(atlas.getBorder("missing_texture"), "border missing");
                assertTrue(atlas.getId() > 0, "atlas id");

                atlas.setFiltering(TextureFiltering.SMOOTH);
                assertEquals(TextureFiltering.SMOOTH, atlas.getFiltering(), "atlas filtering");
                atlas.setWrapping(TextureWrapping.DEFAULT);
                assertEquals(TextureWrapping.DEFAULT, atlas.getWrapping(), "atlas wrapping");

                atlas.bind();
                assertNoGlError("atlas bind");
            } finally {
                atlas.close();
            }

            assertTrue(atlas.isClosed(), "atlas closed");
            assertThrows(IllegalStateException.class, atlas::getId, "atlas getId after close");
            assertThrows(IllegalStateException.class, atlas::bind, "atlas bind after close");
            assertThrows(IllegalStateException.class, () -> atlas.setFiltering(TextureFiltering.SMOOTH), "atlas setFiltering after close");
            atlas.close(); // idempotent
        });

        add("GLGif single-frame gif getId does not fail", () -> {
            byte[] gifBytes = Base64.getDecoder()
                    .decode("R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7");
            GLGif gif = new GLGif("test_gif", new ByteArrayInputStream(gifBytes));
            try {
                assertFalse(gif.isClosed(), "gif not closed");
                assertTrue(gif.getWidth() > 0, "gif width");
                assertTrue(gif.getHeight() > 0, "gif height");

                int id = gif.getId(); // currently ArithmeticException for single frame
                assertTrue(id > 0, "gif id");

                gif.setFiltering(TextureFiltering.SMOOTH);
                assertEquals(TextureFiltering.SMOOTH, gif.getFiltering(), "gif filtering");
                gif.setWrapping(TextureWrapping.DEFAULT);
                assertEquals(TextureWrapping.DEFAULT, gif.getWrapping(), "gif wrapping");
                assertNoGlError("gif access");
            } finally {
                gif.close();
            }

            assertTrue(gif.isClosed(), "gif closed");
            assertThrows(IllegalStateException.class, gif::getId, "gif getId after close");
            assertThrows(IllegalStateException.class, gif::bind, "gif bind after close");
            gif.close(); // idempotent
        });

        add("ColorMode.DEPTH and DEPTH_AND_STENCIL have pixelSize 4", () -> {
            assertEquals(4, ColorMode.DEPTH.pixelSize(), "DEPTH pixelSize");
            assertEquals(4, ColorMode.DEPTH_AND_STENCIL.pixelSize(), "DEPTH_AND_STENCIL pixelSize");
        });

        addLeakCheck();
    }
}
