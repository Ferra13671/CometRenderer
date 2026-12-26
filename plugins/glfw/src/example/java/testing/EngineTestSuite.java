package testing;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.Config;
import com.ferra13671.cometrenderer.Exceptions;
import com.ferra13671.cometrenderer.buffer.BufferTarget;
import com.ferra13671.cometrenderer.buffer.BufferUsage;
import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.buffer.allocator.IAllocator;
import com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferImpl;
import com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferInfo;
import com.ferra13671.cometrenderer.device.GLDevice;
import com.ferra13671.cometrenderer.device.directstate.DefaultDirectStateManager;
import com.ferra13671.cometrenderer.device.directstate.DirectStateManager;
import com.ferra13671.cometrenderer.device.state.PipelineStateManager;
import com.ferra13671.cometrenderer.device.state.UncachedPipelineStateManager;
import com.ferra13671.cometrenderer.device.vertexformat.DefaultVertexFormatManager;
import com.ferra13671.cometrenderer.exceptions.CometException;
import com.ferra13671.cometrenderer.glsl.GLProgram;
import com.ferra13671.cometrenderer.glsl.GLSLLoader;
import com.ferra13671.cometrenderer.glsl.compiler.CometCompiler;
import com.ferra13671.cometrenderer.glsl.compiler.CompilerExtension;
import com.ferra13671.cometrenderer.glsl.shader.GLShader;
import com.ferra13671.cometrenderer.glsl.shader.ShaderType;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.plugins.glfw.CometGLFW;
import com.ferra13671.cometrenderer.scissor.ScissorRect;
import com.ferra13671.cometrenderer.scissor.ScissorScope;
import com.ferra13671.cometrenderer.scissor.ScissorStack;
import com.ferra13671.cometrenderer.shadercolor.ShaderColor;
import com.ferra13671.cometrenderer.shadercolor.ShaderColorScope;
import com.ferra13671.cometrenderer.stencil.StencilOpAction;
import com.ferra13671.cometrenderer.texture.GLTexture;
import com.ferra13671.cometrenderer.texture.TextureFiltering;
import com.ferra13671.cometrenderer.texture.TextureWrapping;
import com.ferra13671.cometrenderer.texture.atlas.TextureAtlas;
import com.ferra13671.cometrenderer.texture.gif.GLGif;
import com.ferra13671.cometrenderer.utils.*;
import com.ferra13671.cometrenderer.utils.GLCapabilities;
import com.ferra13671.cometrenderer.utils.blend.DstFactor;
import com.ferra13671.cometrenderer.utils.blend.SrcFactor;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.attribute.VertexAttributeType;
import com.ferra13671.cometrenderer.vertex.format.VertexFormat;
import com.ferra13671.cometrenderer.vertex.format.VertexFormatType;
import com.ferra13671.cometrenderer.vertex.format.instanced.InstancedVertexFormat;
import com.ferra13671.cometrenderer.vertex.mesh.IMesh;
import com.ferra13671.cometrenderer.vertex.mesh.InstancedMesh;
import com.ferra13671.cometrenderer.vertex.mesh.Mesh;
import com.ferra13671.cometrenderer.vertex.mesh.MeshBuilder;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import org.lwjgl.opengl.*;
import org.lwjgl.system.MemoryUtil;

import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.*;

import static testing.EngineTestSupport.*;
import static testing.TestRunner.*;

public final class EngineTestSuite {
    private EngineTestSuite() {}

    public static void runAll() {
        TestRunner r = new TestRunner("CometRenderer Engine Suite");

        resetRendererState();
        warmupStaticVertexFormats();
        clearGlErrors();
        int[] baseline = snapshotCounts();

        testBasic(r);
        testConfig(r);
        testExceptions(r);
        testShaderColor(r);
        testScissorStack(r);
        testTextures(r);
        testBuffersAndMeshes(r);
        testProgramsAndShaders(r);
        testFramebuffers(r);
        testPipelineState(r);
        testDeleteInvalidation(r);
        testDefaultPaths(r);
        testRendering(r);

        r.section("Final resource leak check");
        r.test("final resource counts match baseline", () -> assertCountsEqual(baseline, "final"));

        int failed = r.finish();
        EngineTestMain.TEST_FAILURES = failed;
        if (failed > 0)
            System.out.println("SUITE FINISHED WITH FAILURES: " + failed);
        else
            System.out.println("ALL TESTS PASSED");
    }

    // ============================================================
    // Basic / Config / Exceptions
    // ============================================================

    private static void testBasic(TestRunner r) {
        r.section("Basic / Registry");
        int[] before = snapshotCounts();

        r.test("registry contains environment tags", () -> {
            Registry reg = CometRenderer.getRegistry();
            assertTrue(reg.contains(CometTags.INITIALIZED), "INITIALIZED");
            assertTrue(reg.contains(CometTags.VENDOR), "VENDOR");
            assertTrue(reg.contains(CometTags.GPU), "GPU");
            assertTrue(reg.contains(CometTags.GL_VERSION), "GL_VERSION");
            assertTrue(reg.contains(CometTags.GL_EXTENSIONS), "GL_EXTENSIONS");
            assertTrue(reg.contains(CometTags.MAX_VERTEX_ATTRIBUTES), "MAX_VERTEX_ATTRIBUTES");
            assertTrue(reg.contains(CometTags.COMET_RENDERER_VERSION), "VERSION");
            assertTrue(reg.get(CometTags.VENDOR).isPresent(), "vendor present");
        });

        r.test("config and globals are non-null", () -> {
            assertNotNull(CometRenderer.getConfig(), "config");
            assertNotNull(CometRenderer.getShaderColor(), "shaderColor");
            assertNotNull(CometRenderer.getScissorStack(), "scissorStack");
            assertNotNull(CometRenderer.getColorSnippet(), "colorSnippet");
            assertNotNull(CometRenderer.getDevice(), "device");
            assertNotNull(CometRenderer.getAllocatorPool(), "allocatorPool");
        });

        r.test("GL capabilities flags are queryable", () -> {
            GLCapabilities.supportsDirectStateAccess();
            GLCapabilities.supportsVertexAttributeBindings();
            GLCapabilities.supportsBufferStorage();
        });

        r.test("basic section leaves no resource leak", () -> assertCountsEqual(before, "basic"));
    }

    private static void testConfig(TestRunner r) {
        r.section("Config");
        int[] before = snapshotCounts();

        r.test("Config.DEFAULT exists", () -> assertNotNull(Config.DEFAULT, "Config.DEFAULT"));

        r.test("allocatorPoolSize clamped to [1, 256]", () -> {
            assertEquals(1, Config.builder().allocatorPoolSize(0).build().getAllocatorPoolSize(), "clamp low");
            assertEquals(256, Config.builder().allocatorPoolSize(999).build().getAllocatorPoolSize(), "clamp high");
            assertEquals(32, Config.builder().allocatorPoolSize(32).build().getAllocatorPoolSize(), "normal");
        });

        r.test("defaultMeshAllocatorSize clamped to >= 0", () -> {
            assertEquals(0, Config.builder().defaultMeshAllocatorSize(-100).build().getDefaultMeshAllocatorSize(), "clamp negative");
            assertEquals(1234, Config.builder().defaultMeshAllocatorSize(1234).build().getDefaultMeshAllocatorSize(), "normal");
        });

        r.test("minimumOpenGLVersion below GL33 rejected", () -> {
            GLVersion lower = null;
            for (GLVersion v : GLVersion.values()) {
                if (v.id < GLVersion.GL33.id) {
                    lower = v;
                    break;
                }
            }
            if (lower == null)
                return;
            final GLVersion low = lower;
            assertThrows(Throwable.class,
                    () -> Config.builder().minimumOpenGLVersion(low).build(),
                    "expected exception for unsupported min GL version");
        });

        r.test("minimumOpenGLVersion GL33 accepted", () -> {
            Config c = Config.builder().minimumOpenGLVersion(GLVersion.GL33).build();
            assertEquals(GLVersion.GL33, c.getMinimumOpenGLVersion(), "min version");
        });

        r.test("config section leaves no resource leak", () -> assertCountsEqual(before, "config"));
    }

    private static void testExceptions(TestRunner r) {
        r.section("Exceptions factory");
        int[] before = snapshotCounts();

        r.test("factory methods return CometException with non-empty message", () -> {
            assertException(Exceptions.wrongBufferTarget(GL15.GL_ARRAY_BUFFER, GL15.GL_ELEMENT_ARRAY_BUFFER), "wrongBufferTarget");
            assertException(Exceptions.unsupportedOpenGLVersion(GLVersion.GL33, GLVersion.GL33), "unsupportedOpenGLVersion");
            assertException(Exceptions.setUnsupportedOpenGLVersion(GLVersion.GL33, GLVersion.GL33), "setUnsupportedOpenGLVersion");
            assertException(Exceptions.compileProgramFailed("p", "reason"), "compileProgramFailed");
            assertException(Exceptions.compileShaderFailed("s", "reason", "src"), "compileShaderFailed");
            assertException(Exceptions.badMeshStructure("msg"), "badMeshStructure");
            assertException(Exceptions.wrongVertexFormatType(VertexFormatType.PerVertex, VertexFormatType.PerInstance), "wrongVertexFormatType");
            assertException(Exceptions.illegalBuilderArgument("msg"), "illegalBuilderArgument");
            assertException(Exceptions.badVertexStructure("Color"), "badVertexStructure");
            assertException(Exceptions.illegalVertexAttributeStructure(VertexAttributeType.FLOAT, "reason"), "illegalVertexAttributeStructure");
            assertException(Exceptions.noSuchVertexAttribute("attr"), "noSuchVertexAttribute");
            assertException(Exceptions.vertexFormatOverflow(16), "vertexFormatOverflow");
            assertException(Exceptions.allocatorOverflow(10L, 5L, 1L), "allocatorOverflow");
            assertException(Exceptions.loadGLSLContentFailed(new RuntimeException("cause")), "loadGLSLContentFailed");
            assertException(Exceptions.noSuchUniform("u", "p"), "noSuchUniform");
            assertException(Exceptions.unsupportedShader(ShaderType.Vertex), "unsupportedShader");
            assertException(Exceptions.unsupportedFramebufferConfiguration("fb", "desc"), "unsupportedFramebufferConfiguration");
        });

        r.test("exceptions section leaves no resource leak", () -> assertCountsEqual(before, "exceptions"));
    }

    private static void assertException(CometException e, String label) {
        assertNotNull(e, label + " exception");
        assertNotNull(e.getMessage(), label + " message");
        assertFalse(e.getMessage().isEmpty(), label + " message non-empty");
    }

    // ============================================================
    // ShaderColor
    // ============================================================

    private static void testShaderColor(TestRunner r) {
        r.section("ShaderColor");
        int[] before = snapshotCounts();

        r.test("default color is white", () -> {
            ShaderColor c = new ShaderColor();
            Vector4fc col = c.getColorRef();
            assertEquals(1f, col.x(), 0.0001f, "x");
            assertEquals(1f, col.y(), 0.0001f, "y");
            assertEquals(1f, col.z(), 0.0001f, "z");
            assertEquals(1f, col.w(), 0.0001f, "w");
        });

        r.test("push/pop and resetColor", () -> {
            ShaderColor c = new ShaderColor();
            c.setColor(0.25f, 0.5f, 0.75f, 1f);
            c.push();
            c.setColor(1f, 0f, 0f, 1f);
            assertEquals(1f, c.getColorRef().x(), 0.0001f, "inside push red");
            c.pop();
            assertEquals(0.25f, c.getColorRef().x(), 0.0001f, "restored x");
            assertEquals(0.5f, c.getColorRef().y(), 0.0001f, "restored y");
            assertEquals(0.75f, c.getColorRef().z(), 0.0001f, "restored z");

            c.resetColor();
            assertEquals(1f, c.getColorRef().x(), 0.0001f, "reset x");
        });

        r.test("pop on empty stack throws", () -> {
            ShaderColor c = new ShaderColor();
            assertThrows(IllegalStateException.class, c::pop, "pop empty");
        });

        r.test("masks multiply and popMask restores", () -> {
            ShaderColor c = new ShaderColor();
            c.resetColor();
            c.pushMask(0.5f, 0.5f, 0.5f, 0.5f);
            assertEquals(0.5f, c.getColorRef().x(), 0.0001f, "mask 1");
            c.pushMask(0.5f, 0.5f, 0.5f, 0.5f);
            assertEquals(0.25f, c.getColorRef().x(), 0.0001f, "mask nested");
            c.popMask();
            assertEquals(0.5f, c.getColorRef().x(), 0.0001f, "mask after pop");
            c.popMask();
            assertEquals(1f, c.getColorRef().x(), 0.0001f, "no mask");
        });

        r.test("popMask on empty stack throws", () -> {
            ShaderColor c = new ShaderColor();
            assertThrows(IllegalStateException.class, c::popMask, "popMask empty");
        });

        r.test("setColor(getColorRef()) is no-op with active mask", () -> {
            ShaderColor c = new ShaderColor();
            c.setColor(1f, 0f, 0f, 1f);
            c.pushMask(0.5f, 0.5f, 0.5f, 0.5f);
            Vector4fc beforeCol = new Vector4f(c.getColorRef());
            c.setColor(c.getColorRef());
            Vector4fc afterCol = c.getColorRef();
            assertEquals(beforeCol.x(), afterCol.x(), 0.0001f, "x unchanged");
            assertEquals(beforeCol.y(), afterCol.y(), 0.0001f, "y unchanged");
        });

        r.test("setColor(copy) with active mask applies mask twice (documented warning)", () -> {
            ShaderColor c = new ShaderColor();
            c.setColor(1f, 1f, 1f, 1f);
            c.pushMask(0.5f, 0.5f, 0.5f, 0.5f);
            Vector4f copy = c.getColor(new Vector4f()); // 0.5,0.5,0.5,0.5
            c.setColor(copy); // base becomes 0.5; mask applied again -> 0.25
            assertEquals(0.25f, c.getColorRef().x(), 0.0001f, "double mask x");
        });

        r.test("scoped() restores color after block", () -> {
            ShaderColor c = new ShaderColor();
            c.setColor(0.2f, 0.3f, 0.4f, 0.5f);
            Vector4fc orig = new Vector4f(c.getColorRef());
            try (ShaderColorScope scope = c.scoped()) {
                c.setColor(1f, 0f, 0f, 1f);
                assertEquals(1f, c.getColorRef().x(), 0.0001f, "inside scope red");
            }
            assertEquals(orig.x(), c.getColorRef().x(), 0.0001f, "restored x");
            assertEquals(orig.y(), c.getColorRef().y(), 0.0001f, "restored y");
        });

        r.test("scoped(color) and scopedMask()", () -> {
            ShaderColor c = new ShaderColor();
            c.resetColor();
            try (ShaderColorScope scope = c.scoped(0f, 1f, 0f, 1f)) {
                assertEquals(0f, c.getColorRef().x(), 0.0001f, "scoped red 0");
                assertEquals(1f, c.getColorRef().y(), 0.0001f, "scoped green 1");
            }
            assertEquals(1f, c.getColorRef().x(), 0.0001f, "restored white x");
            try (ShaderColorScope mask = c.scopedMask(0.5f, 0.5f, 0.5f, 1f)) {
                assertEquals(0.5f, c.getColorRef().x(), 0.0001f, "masked x");
            }
            assertEquals(1f, c.getColorRef().x(), 0.0001f, "mask restored");
        });

        r.test("null checks and failed scoped leave stack balanced", () -> {
            ShaderColor c = new ShaderColor();
            assertThrows(NullPointerException.class, () -> c.setColor((Vector4fc) null), "setColor(null)");
            assertThrows(NullPointerException.class, () -> c.getColor((Vector4f) null), "getColor(null)");
            assertThrows(NullPointerException.class, () -> c.pushMask((Vector4fc) null), "pushMask(null)");
            assertThrows(IllegalStateException.class, c::popMask, "popMask after failed pushMask");

            assertThrows(NullPointerException.class, () -> c.scoped((Vector4fc) null), "scoped(null)");
            assertThrows(IllegalStateException.class, c::pop, "pop after failed scoped");
        });

        r.test("shaderColor section leaves no resource leak", () -> assertCountsEqual(before, "shaderColor"));
    }

    // ============================================================
    // ScissorStack
    // ============================================================

    private static void testScissorStack(TestRunner r) {
        r.section("ScissorStack");
        resetRendererState();
        int[] before = snapshotCounts();

        r.test("push/pop toggles scissor and restores top", () -> {
            ScissorStack ss = CometRenderer.getScissorStack();
            assertTrue(ss.isEmpty(), "initially empty");
            assertFalse(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), "scissor disabled initially");

            ScissorRect a = new ScissorRect(0, 0, 16, 32);
            ScissorRect b = new ScissorRect(8, 0, 16, 32);

            ss.push(a);
            assertEquals(1, ss.size(), "size after a");
            assertSame(a, ss.peek(), "top is a");
            assertTrue(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), "scissor enabled after push a");

            ss.push(b);
            assertEquals(2, ss.size(), "size after b");
            assertNotNull(ss.peek(), "intersection rect");
            assertNotSame(b, ss.peek(), "intersection should be new rect");

            ss.pop();
            assertEquals(1, ss.size(), "size after pop top");
            assertSame(a, ss.peek(), "top restored to a");
            assertTrue(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), "scissor still enabled");

            ScissorRect poppedA = ss.pop();
            assertSame(a, poppedA, "pop returns a");
            assertTrue(ss.isEmpty(), "empty after pop a");
            assertFalse(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), "scissor disabled when empty");
            assertNoGlError("scissor push/pop");
        });

        r.test("scoped restores stack and scissor state", () -> {
            ScissorStack ss = CometRenderer.getScissorStack();
            ScissorRect rect = new ScissorRect(0, 0, 10, 10);
            try (ScissorScope scope = ss.scoped(rect)) {
                assertEquals(1, ss.size(), "inside scope size");
                assertTrue(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), "inside scope enabled");
            }
            assertTrue(ss.isEmpty(), "after scope empty");
            assertFalse(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), "after scope disabled");
            assertNoGlError("scissor scoped");
        });

        r.test("pop on empty throws NoSuchElementException", () -> {
            ScissorStack ss = CometRenderer.getScissorStack();
            assertTrue(ss.isEmpty(), "stack empty before pop");
            assertThrows(NoSuchElementException.class, ss::pop, "pop empty");
        });

        r.test("scissor section leaves no resource leak", () -> assertCountsEqual(before, "scissor"));
    }

    // ============================================================
    // Textures / Atlas / GIF
    // ============================================================

    private static void testTextures(TestRunner r) {
        r.section("Textures / Atlas / GIF");
        int[] before = snapshotCounts();

        r.test("GLTexture create/parameters/close", () -> {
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

        r.test("GLTexture cutTexture dimensions and framebuffer binding preservation", () -> {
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

        r.test("GLTexture drawImage copies pixels", () -> {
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

        r.test("TextureAtlas borders/filtering/close", () -> {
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

        r.test("GLGif single-frame gif getId does not fail", () -> {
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

        r.test("textures section leaves no resource leak", () -> assertCountsEqual(before, "textures"));
    }

    // ============================================================
    // Buffers / VertexFormat / Mesh / InstancedMesh
    // ============================================================

    private static void testBuffersAndMeshes(TestRunner r) {
        r.section("Buffers / VertexFormat / Mesh / Instanced");
        int[] before = snapshotCounts();

        r.test("VertexFormat attributes/offsets/toBuilder/removeAttribute", () -> {
            VertexFormat fmt = VertexFormat.builder(VertexFormatType.PerVertex)
                    .attribute("Color", VertexAttributeType.VECTOR_4_FLOAT, 1)
                    .attribute("Tex", VertexAttributeType.VECTOR_2_FLOAT, 1)
                    .build();
            try {
                assertTrue(fmt.hasAttribute("Position"), "has Position");
                assertTrue(fmt.hasAttribute("Color"), "has Color");
                assertTrue(fmt.hasAttribute("Tex"), "has Tex");
                assertFalse(fmt.hasAttribute("Missing"), "no Missing");
                assertThrows(Throwable.class, () -> fmt.getAttribute("Missing"), "getAttribute missing");

                int posOff = fmt.getAttribute("Position").getOffset();
                int colOff = fmt.getAttribute("Color").getOffset();
                int texOff = fmt.getAttribute("Tex").getOffset();
                assertEquals(0, posOff, "position offset");
                assertEquals(12, colOff, "color offset");
                assertEquals(28, texOff, "tex offset");
                assertEquals(36, fmt.getVertexSize(), "vertex size");

                VertexFormat withoutColor = fmt.toBuilder().removeAttribute("Color").build();
                try {
                    assertFalse(withoutColor.hasAttribute("Color"), "Color removed");
                    assertTrue(withoutColor.hasAttribute("Tex"), "Tex remains");
                    assertEquals(20, withoutColor.getVertexSize(), "size after removal");
                } finally {
                    closeVertexFormat(withoutColor);
                }
            } finally {
                closeVertexFormat(fmt);
            }
        });

        r.test("GpuBuffer bind/close lifecycle", () -> {
            GpuBuffer buf = new GpuBuffer(64, BufferUsage.STATIC_DRAW, BufferTarget.ARRAY_BUFFER);
            try {
                buf.bind();
                assertNoGlError("bind buffer");
            } finally {
                closeBuffer(buf);
            }
            assertThrows(IllegalStateException.class, buf::bind, "bind after close");
            buf.close(); // idempotent
        });

        r.test("GpuBuffer meshBuffer path (ARB/default manager)", () -> {
            ByteBuffer data = MemoryUtil.memAlloc(16);
            try {
                data.putFloat(0f).putFloat(0f).putFloat(0f).putFloat(1f);
                data.flip();
                GpuBuffer buf = new GpuBuffer(data, BufferUsage.STATIC_DRAW, BufferTarget.ARRAY_BUFFER, true);
                closeBuffer(buf);
                assertNoGlError("mesh buffer path");
            } finally {
                MemoryUtil.memFree(data);
            }
        });

        r.test("MeshBuilder empty buildNullable/build", () -> {
            MeshBuilder mb = Mesh.builder(DrawMode.TRIANGLES, VertexFormat.POSITION);
            assertNull(mb.buildNullable(), "empty buildNullable -> null");
            assertThrows(IllegalStateException.class, mb::buildNullable, "already built");

            assertThrows(IllegalStateException.class,
                    () -> Mesh.builder(DrawMode.TRIANGLES, VertexFormat.POSITION).build(),
                    "empty build throws");
        });

        r.test("MeshBuilder incomplete vertex structure throws (manual allocator)", () -> {
            IAllocator alloc = CometRenderer.getAllocatorPool().acquire(1024);
            try {
                MeshBuilder mb = Mesh.builder(alloc, DrawMode.TRIANGLES, VertexFormat.POSITION_COLOR, false);
                mb.vertex(0f, 0f, 0f); // Color missing
                assertThrows(Throwable.class, mb::buildNullable, "incomplete vertex structure");
            } finally {
                alloc.close();
            }
        });

        r.test("MeshBuilder unknown attribute throws (manual allocator)", () -> {
            IAllocator alloc = CometRenderer.getAllocatorPool().acquire(1024);
            try {
                MeshBuilder mb = Mesh.builder(alloc, DrawMode.TRIANGLES, VertexFormat.POSITION_COLOR, false);
                assertThrows(Throwable.class,
                        () -> mb.attribute("NoSuchAttr", VertexAttributeType.FLOAT, 1f),
                        "unknown attribute");
            } finally {
                alloc.close();
            }
        });

        r.test("MeshBuilder already-built guard", () -> {
            IAllocator alloc = CometRenderer.getAllocatorPool().acquire(1024);
            Mesh mesh = null;
            try {
                MeshBuilder mb = Mesh.builder(alloc, DrawMode.TRIANGLES, VertexFormat.POSITION, false);
                mb.vertex(0f, 0f, 0f);
                mesh = mb.buildNullable();
                assertNotNull(mesh, "mesh built");
                Mesh finalMesh = mesh;
                assertThrows(IllegalStateException.class, mb::buildNullable, "second buildNullable");
            } finally {
                closeMesh(mesh);
                alloc.close();
            }
        });

        r.test("Mesh QUADS creates index count", () -> {
            IMesh mesh = CometRenderer.createMesh(DrawMode.QUADS, VertexFormat.POSITION, b -> b
                    .vertex(-1f, -1f, 0f)
                    .vertex(1f, -1f, 0f)
                    .vertex(1f, 1f, 0f)
                    .vertex(-1f, 1f, 0f));
            try {
                assertNotNull(mesh, "mesh");
                assertEquals(4, mesh.getVertexCount(), "vertex count");
                assertTrue(mesh.getIndexCount() > 0, "index count");
                assertNotNull(mesh.getDrawMode().indexBufferGenerator(), "QUADS index generator");
            } finally {
                closeMesh(mesh);
            }
        });

        r.test("InstancedVertexFormat rejects wrong format types", () -> {
            assertThrows(Throwable.class,
                    () -> new InstancedVertexFormat(VertexFormat.POSITION, VertexFormat.POSITION),
                    "perInstance must be PerInstance");
            assertThrows(Throwable.class,
                    () -> new InstancedVertexFormat(
                            VertexFormat.builder(VertexFormatType.PerInstance).build(),
                            VertexFormat.POSITION),
                    "perVertex must be PerVertex");
        });

        r.test("InstancedMesh validation", () -> {
            VertexFormat perInstFmt = VertexFormat.builder(VertexFormatType.PerInstance)
                    .attribute("Dummy", VertexAttributeType.VECTOR_3_FLOAT, 1)
                    .build();
            InstancedVertexFormat instFmt = new InstancedVertexFormat(VertexFormat.POSITION, perInstFmt);

            IMesh pv = CometRenderer.createMesh(DrawMode.TRIANGLES, VertexFormat.POSITION, b -> b
                    .vertex(-0.5f, -0.5f, 0f)
                    .vertex(0.5f, -0.5f, 0f)
                    .vertex(0f, 0.5f, 0f));
            IMesh pi = CometRenderer.createMesh(DrawMode.QUADS, perInstFmt, b -> {
                b.beginInstance().attribute("Dummy", VertexAttributeType.FLOAT, 0f, 0f, 0f);
                b.beginInstance().attribute("Dummy", VertexAttributeType.FLOAT, 0f, 0f, 0f);
            });
            InstancedVertexFormat mismatchFormat = new InstancedVertexFormat(VertexFormat.POSITION_COLOR, perInstFmt);

            try {
                // wrong per-vertex mesh type
                assertThrows(Throwable.class, () -> new InstancedMesh(pi, pi, instFmt, 1),
                        "perVertexMesh must be PerVertex");

                // instanceCount > available (available = 2)
                assertThrows(Throwable.class, () -> new InstancedMesh(pv, pi, instFmt, 3),
                        "instanceCount too large");
                assertThrows(Throwable.class, () -> new InstancedMesh(pv, pi, instFmt, -1),
                        "instanceCount negative");

                // vertexFormat mismatch
                assertThrows(Throwable.class, () -> new InstancedMesh(pv, pi, mismatchFormat, 1),
                        "vertexFormat mismatch");

                // nulls
                assertThrows(NullPointerException.class, () -> new InstancedMesh(null, pi, instFmt, 1),
                        "null perVertexMesh");
                assertThrows(NullPointerException.class, () -> new InstancedMesh(pv, null, instFmt, 1),
                        "null perInstanceMesh");
                assertThrows(NullPointerException.class, () -> new InstancedMesh(pv, pi, null, 1),
                        "null vertexFormat");

                // valid with close flags false
                InstancedMesh valid = new InstancedMesh(pv, pi, instFmt, 1, false, false);
                valid.close(); // no meshes closed
                valid.close(); // idempotent
            } finally {
                closeInstancedFormat(mismatchFormat);
                closeMesh(pi);
                closeMesh(pv);
                closeInstancedFormat(instFmt);
                closeVertexFormat(perInstFmt);
            }
        });

        r.test("buffers/meshes section leaves no resource leak", () -> assertCountsEqual(before, "buffers/meshes"));
    }

    // ============================================================
    // Programs / Shaders / Uniforms / Warnings
    // ============================================================

    private static void testProgramsAndShaders(TestRunner r) {
        r.section("Programs / Shaders / Uniforms");
        int[] before = snapshotCounts();

        r.test("uniform program get/consume/set/bind", () -> {
            GLProgram program = createUniformProgram("test_uniform_prog");
            try {
                assertNotNull(program.getUniformNullable("proj", UniformType.MATRIX4), "proj present");
                assertNotNull(program.getUniform("uColor", UniformType.VEC4), "uColor present");
                assertNull(program.getUniformNullable("nope", UniformType.FLOAT), "missing nullable null");

                assertThrows(Throwable.class,
                        () -> program.getUniform("nope", UniformType.FLOAT),
                        "missing getUniform throws");

                boolean[] called = {false};
                program.consumeIfUniformPresent("proj", UniformType.MATRIX4, u -> called[0] = true);
                assertTrue(called[0], "consumeIfUniformPresent called for present");
                called[0] = false;
                program.consumeIfUniformPresent("nope", UniformType.FLOAT, u -> called[0] = true);
                assertFalse(called[0], "consumeIfUniformPresent not called for missing");

                program.getUniform("proj", UniformType.MATRIX4).set(new Matrix4f());
                program.getUniform("uColor", UniformType.VEC4).set(new Vector4f(1f, 0f, 0f, 1f));
                program.bind();
                assertNoGlError("uniform program bind");
            } finally {
                closeProgram(program);
            }
        });

        r.test("sampler order: shader samplers -> program samplers", () -> {
            String vsSrc = """
                    #version 330 core
                    uniform sampler2D sA;
                    out vec4 vColor;
                    void main() {
                        vColor = texture(sA, vec2(0.0));
                        gl_Position = vec4(0.0, 0.0, 0.0, 1.0);
                    }
                    """;
            String fsSrc = """
                    #version 330 core
                    uniform sampler2D sB;
                    uniform sampler2D sC;
                    in vec4 vColor;
                    out vec4 fragColor;
                    void main() {
                        fragColor = vColor * texture(sB, vec2(0.0)) + texture(sC, vec2(0.0));
                    }
                    """;

            GLShader vs = GLShader.builder()
                    .info("sampler_order_vs", GLSLLoader.STRING, vsSrc, ShaderType.Vertex)
                    .sampler("sA")
                    .build();
            GLShader fs = GLShader.builder()
                    .info("sampler_order_fs", GLSLLoader.STRING, fsSrc, ShaderType.Fragment)
                    .sampler("sB")
                    .build();

            GLProgram program = null;
            GLTexture tex = null;
            try {
                program = GLProgram.builder()
                        .name("sampler_order_prog")
                        .shader(vs)
                        .shader(fs)
                        .sampler("sC")
                        .build();

                GLProgram finalProgram = program;

                var sA = program.getUniform("sA", UniformType.SAMPLER);
                var sB = program.getUniform("sB", UniformType.SAMPLER);
                var sC = program.getUniform("sC", UniformType.SAMPLER);

                assertEquals(0, sA.getUnit(), "sA unit (shader 1)");
                assertEquals(1, sB.getUnit(), "sB unit (shader 2)");
                assertEquals(2, sC.getUnit(), "sC unit (program)");

                assertSame(sA, program.getSampler(0), "getSampler(0) == sA");
                assertNull(program.getSamplerNullable(-1), "sampler -1 null");
                assertThrows(Throwable.class, () -> finalProgram.getSampler(99), "sampler 99 throws");

                tex = createColorTexture("sampler_order_tex", 2, 2);
                sA.setTexture(tex);
                program.bind();

                CometRenderer.getDevice().getPipelineStateManager().ensureTextureUnit(sA.getUnit());
                assertEquals(tex.getId(), glGetInteger(GL11.GL_TEXTURE_BINDING_2D),
                        "sampler upload binds texture to its unit");
                assertNoGlError("sampler program bind");
            } finally {
                closeTexture(tex);
                closeProgram(program);
                closeShader(vs);
                closeShader(fs);
            }
        });

        r.test("duplicate uniform/shader/extension warnings via logger", () -> {
            Logger original = CometRenderer.getLogger();
            List<String> messages = new ArrayList<>();
            CometRenderer.setLogger(new Logger() {
                @Override public void log(String message) { messages.add("LOG:" + message); }
                @Override public void warn(String message) { messages.add("WARN:" + message); }
                @Override public void error(String message) { messages.add("ERROR:" + message); }
            });
            try {
                // duplicate uniform
                GLProgram.builder()
                        .uniform("dupU", UniformType.FLOAT)
                        .uniform("dupU", UniformType.FLOAT);

                // duplicate shader (same ShaderType)
                GLShader shA = new GLShader("shA", -1, ShaderType.Vertex, new Registry());
                GLShader shB = new GLShader("shB", -1, ShaderType.Vertex, new Registry());
                GLProgram.builder()
                        .shader(shA)
                        .shader(shB);

                // duplicate compiler extension
                String extName = "comet_test_dup_ext";
                NoopExtension e1 = new NoopExtension(extName);
                NoopExtension e2 = new NoopExtension(extName);
                CometCompiler.addExtensions(e1, e2);

                assertTrue(messages.stream().anyMatch(m -> m.contains("dupU")), "duplicate uniform logged");
                assertTrue(messages.stream().anyMatch(m -> m.contains("shA") && m.contains("shB")), "duplicate shader logged");
                assertTrue(messages.stream().anyMatch(m -> m.contains(extName)), "duplicate extension logged");
                assertSame(e2, CometCompiler.getExtension(extName).orElseThrow(), "extension overwritten");
            } finally {
                CometRenderer.setLogger(original);
            }
        });

        r.test("shader compile failure throws and includes context", () -> {
            String badSrc = "#version 330 core\nvoid main() { this is not valid glsl }";
            Throwable ex = assertThrows(Throwable.class, () -> GLShader.builder()
                            .info("bad_shader", GLSLLoader.STRING, badSrc, ShaderType.Vertex)
                            .build(),
                    "bad shader should fail");
            assertTrue(ex instanceof CometException, "expected CometException, got " + ex.getClass().getName());
            assertNotNull(ex.getMessage(), "error message");
            assertTrue(ex.getMessage().contains("bad_shader") || ex.getMessage().contains("syntax"),
                    "message contains shader context");
            clearGlErrors();
        });

        r.test("program link failure throws", () -> {
            String vsSrc = """
                    #version 330 core
                    uniform float uConflict;
                    void main() { gl_Position = vec4(uConflict, 0.0, 0.0, 1.0); }
                    """;
            String fsSrc = """
                    #version 330 core
                    uniform vec4 uConflict;
                    out vec4 fragColor;
                    void main() { fragColor = uConflict; }
                    """;

            GLShader vs = GLShader.builder()
                    .info("link_fail_vs", GLSLLoader.STRING, vsSrc, ShaderType.Vertex)
                    .build();
            GLShader fs = GLShader.builder()
                    .info("link_fail_fs", GLSLLoader.STRING, fsSrc, ShaderType.Fragment)
                    .build();
            try {
                Throwable ex = assertThrows(Throwable.class,
                        () -> GLProgram.builder()
                                .name("bad_link_program")
                                .shader(vs)
                                .shader(fs)
                                .build(),
                        "link should fail due to uniform type mismatch");
                assertTrue(ex instanceof CometException, "expected CometException, got " + ex.getClass().getName());
                assertNotNull(ex.getMessage(), "link error message");
            } finally {
                closeShader(vs);
                closeShader(fs);
                clearGlErrors();
            }
        });

        r.test("shader/program close idempotency and GL errors", () -> {
            GLShader shader = GLShader.builder()
                    .info("close_shader", GLSLLoader.STRING,
                            "#version 330 core\nvoid main() { gl_Position = vec4(0.0); }",
                            ShaderType.Vertex)
                    .build();
            shader.close();
            shader.close(); // should be idempotent, no GL error
            assertNoGlError("double shader close");

            GLProgram program = createSolidColorProgram("close_program", 1f, 0f, 0f, 1f);
            program.close();
            program.close(); // should be idempotent, no GL error
            assertNoGlError("double program close");
        });

        r.test("programs/shaders section leaves no resource leak", () -> assertCountsEqual(before, "programs"));
    }

    // ============================================================
    // Framebuffer
    // ============================================================

    private static void testFramebuffers(TestRunner r) {
        r.section("Framebuffer");
        resetRendererState();
        int[] before = snapshotCounts();

        r.test("framebuffer creation and attachment ids", () -> {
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

        r.test("bind sets viewport, bind(false) does not", () -> {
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

        r.test("bindRead/bindDraw independent bindings", () -> {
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

        r.test("resize changes dimensions and ignores non-positive sizes", () -> {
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

        r.test("clearColor readback", () -> {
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

        r.test("blit color and keeps target bound", () -> {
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

        r.test("close is idempotent and guarded methods throw", () -> {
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

        r.test("invalid framebuffer configurations rejected", () -> {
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

        r.test("framebuffer section leaves no resource leak", () -> assertCountsEqual(before, "framebuffer"));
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

    // ============================================================
    // PipelineStateManager (cached/uncached) + public state API
    // ============================================================

    private static void testPipelineState(TestRunner r) {
        r.section("PipelineStateManager");
        int[] before = snapshotCounts();

        resetRendererState();
        runPipelineStateTests(r, CometRenderer.getDevice().getPipelineStateManager(), "cached");

        resetRendererState();
        CometRenderer.getDevice().setPipelineStateManager(new UncachedPipelineStateManager());
        runPipelineStateTests(r, CometRenderer.getDevice().getPipelineStateManager(), "uncached");
        resetRendererState();

        r.test("public CometRenderer state API applies GL state", () -> {
            resetRendererState();

            CometRenderer.setDefaultBlend();
            assertTrue(GL11.glIsEnabled(GL11.GL_BLEND), "blend enabled");
            assertEquals(SrcFactor.SRC_ALPHA.glId,
                    glGetInteger(GL14.GL_BLEND_SRC_RGB), "blend src rgb");
            assertEquals(DstFactor.ONE_MINUS_SRC_ALPHA.glId,
                    glGetInteger(GL14.GL_BLEND_DST_RGB), "blend dst rgb");

            CometRenderer.setBlendEquation(BlendEquation.SUBTRACT);
            assertEquals(BlendEquation.SUBTRACT.glId,
                    glGetInteger(GL20.GL_BLEND_EQUATION_RGB), "blend equation RGB");

            CometRenderer.setBlendConstants(0.25f, 0.5f, 0.75f, 1f);
            float[] bc = glGetFloatv(ARBImaging.GL_BLEND_COLOR, 4);
            assertEquals(0.25f, bc[0], 0.0001f, "blend const r");
            assertEquals(0.5f, bc[1], 0.0001f, "blend const g");
            assertEquals(0.75f, bc[2], 0.0001f, "blend const b");
            assertEquals(1f, bc[3], 0.0001f, "blend const a");

            CometRenderer.disableBlend();
            assertFalse(GL11.glIsEnabled(GL11.GL_BLEND), "blend disabled");

            CometRenderer.enableDepthTest();
            assertTrue(GL11.glIsEnabled(GL11.GL_DEPTH_TEST), "depth enabled");
            CometRenderer.setDepthFunc(CompareFunction.EQUAL);
            assertEquals(CompareFunction.EQUAL.glId, glGetInteger(GL11.GL_DEPTH_FUNC), "depth func");
            CometRenderer.disableDepthTest();
            assertFalse(GL11.glIsEnabled(GL11.GL_DEPTH_TEST), "depth disabled");

            CometRenderer.enableCullFace();
            assertTrue(GL11.glIsEnabled(GL11.GL_CULL_FACE), "cull enabled");
            CometRenderer.setCullFaceMode(Face.Front);
            assertEquals(GL11.GL_FRONT, glGetInteger(GL11.GL_CULL_FACE_MODE), "cull mode front");
            CometRenderer.setFrontFace(FrontFace.Clockwise);
            assertEquals(GL11.GL_CW, glGetInteger(GL11.GL_FRONT_FACE), "front face CW");
            CometRenderer.setCullFaceMode(Face.Back);
            CometRenderer.setFrontFace(FrontFace.CounterClockwise);
            CometRenderer.disableCullFace();
            assertFalse(GL11.glIsEnabled(GL11.GL_CULL_FACE), "cull disabled");

            CometRenderer.setPolygonMode(PolygonMode.Line);
            int polygonMode = glGetInteger(GL11.GL_POLYGON_MODE);
            assertEquals(GL11.GL_LINE, polygonMode, "polygon mode (LINE)");
            assertNoGlError("setPolygonMode LINE");

            CometRenderer.setPolygonMode(PolygonMode.Fill);
            polygonMode = glGetInteger(GL11.GL_POLYGON_MODE);
            assertEquals(GL11.GL_FILL, polygonMode, "polygon mode (FILL)");
            assertNoGlError("setPolygonMode FILL");

            CometRenderer.clearStencil(0);
            assertNoGlError("public state API");
            resetRendererState();
        });

        r.test("pipeline state section leaves no resource leak", () -> assertCountsEqual(before, "pipeline state"));
    }

    private static void runPipelineStateTests(TestRunner r, PipelineStateManager psm, String prefix) {
        r.test(prefix + ": blend/depth/cull toggles", () -> {
            psm.setBlend(true);
            assertTrue(GL11.glIsEnabled(GL11.GL_BLEND), "blend enabled");
            psm.setBlend(false);
            assertFalse(GL11.glIsEnabled(GL11.GL_BLEND), "blend disabled");

            psm.setDepthTest(true);
            assertTrue(GL11.glIsEnabled(GL11.GL_DEPTH_TEST), "depth enabled");
            psm.setDepthFunc(CompareFunction.LEQUAL);
            assertEquals(GL11.GL_LEQUAL, glGetInteger(GL11.GL_DEPTH_FUNC), "depth func");
            psm.setDepthMask(false);
            psm.setDepthMask(true);
            psm.setDepthTest(false);
            assertFalse(GL11.glIsEnabled(GL11.GL_DEPTH_TEST), "depth disabled");

            psm.setCullFace(true);
            assertTrue(GL11.glIsEnabled(GL11.GL_CULL_FACE), "cull enabled");
            psm.setCullFaceMode(Face.Front);
            assertEquals(GL11.GL_FRONT, glGetInteger(GL11.GL_CULL_FACE_MODE), "cull mode front");
            psm.setFrontFace(FrontFace.Clockwise);
            assertEquals(GL11.GL_CW, glGetInteger(GL11.GL_FRONT_FACE), "front face CW");
            psm.setCullFaceMode(Face.Back);
            psm.setFrontFace(FrontFace.CounterClockwise);
            psm.setCullFace(false);
            assertFalse(GL11.glIsEnabled(GL11.GL_CULL_FACE), "cull disabled");
            assertNoGlError(prefix + " blend/depth/cull");
        });

        r.test(prefix + ": blend func/equation/constants", () -> {
            psm.setBlendFunc(SrcFactor.SRC_ALPHA, DstFactor.ONE_MINUS_SRC_ALPHA,
                    SrcFactor.ONE, DstFactor.ZERO);
            assertEquals(SrcFactor.SRC_ALPHA.glId, glGetInteger(GL14.GL_BLEND_SRC_RGB), "src rgb");
            assertEquals(DstFactor.ONE_MINUS_SRC_ALPHA.glId, glGetInteger(GL14.GL_BLEND_DST_RGB), "dst rgb");
            assertEquals(SrcFactor.ONE.glId, glGetInteger(GL14.GL_BLEND_SRC_ALPHA), "src alpha");
            assertEquals(DstFactor.ZERO.glId, glGetInteger(GL14.GL_BLEND_DST_ALPHA), "dst alpha");

            psm.setBlendEquation(BlendEquation.SUBTRACT, BlendEquation.ADD);
            assertEquals(BlendEquation.SUBTRACT.glId,
                    glGetInteger(GL20.GL_BLEND_EQUATION_RGB), "blend equation RGB");
            assertEquals(BlendEquation.ADD.glId,
                    glGetInteger(GL20.GL_BLEND_EQUATION_ALPHA), "blend equation Alpha");

            psm.setBlendConstants(0.1f, 0.2f, 0.3f, 0.4f);
            float[] bc = glGetFloatv(ARBImaging.GL_BLEND_COLOR, 4);
            assertEquals(0.1f, bc[0], 0.0001f, "blend const r");
            assertEquals(0.2f, bc[1], 0.0001f, "blend const g");
            assertEquals(0.3f, bc[2], 0.0001f, "blend const b");
            assertEquals(0.4f, bc[3], 0.0001f, "blend const a");
            assertNoGlError(prefix + " blend func/equation/constants");
        });

        r.test(prefix + ": scissor and viewport", () -> {
            psm.setScissor(true);
            psm.scissorBox(1, 2, 3, 4);
            assertTrue(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), "scissor enabled");
            int[] sb = glGetIntegerv(GL11.GL_SCISSOR_BOX, 4);
            assertEquals(1, sb[0], "scissor x");
            assertEquals(2, sb[1], "scissor y");
            assertEquals(3, sb[2], "scissor w");
            assertEquals(4, sb[3], "scissor h");
            psm.setScissor(false);
            assertFalse(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), "scissor disabled");

            psm.setViewport(1, 2, 3, 4);
            int[] vp = glGetIntegerv(GL11.GL_VIEWPORT, 4);
            assertEquals(1, vp[0], "viewport x");
            assertEquals(2, vp[1], "viewport y");
            assertEquals(3, vp[2], "viewport w");
            assertEquals(4, vp[3], "viewport h");
            assertNoGlError(prefix + " scissor/viewport");
        });

        r.test(prefix + ": stencil state", () -> {
            psm.setStencil(true);
            assertTrue(GL11.glIsEnabled(GL11.GL_STENCIL_TEST), "stencil enabled");
            psm.setStencilMask(false);
            psm.setStencilMask(true);
            psm.setStencilFunc(CompareFunction.EQUAL, 2, 0xFF);
            assertEquals(GL11.GL_EQUAL, glGetInteger(GL11.GL_STENCIL_FUNC), "stencil func");
            assertEquals(2, glGetInteger(GL11.GL_STENCIL_REF), "stencil ref");
            assertEquals(0xFF, glGetInteger(GL11.GL_STENCIL_VALUE_MASK), "stencil mask");

            psm.setStencilOp(StencilOpAction.ZERO, StencilOpAction.REPLACE, StencilOpAction.KEEP);
            assertEquals(GL11.GL_ZERO, glGetInteger(GL11.GL_STENCIL_FAIL), "stencil fail");
            assertEquals(GL11.GL_REPLACE, glGetInteger(GL11.GL_STENCIL_PASS_DEPTH_FAIL), "stencil pass depth fail");
            assertEquals(GL11.GL_KEEP, glGetInteger(GL11.GL_STENCIL_PASS_DEPTH_PASS), "stencil pass depth pass");

            psm.setStencil(false);
            assertFalse(GL11.glIsEnabled(GL11.GL_STENCIL_TEST), "stencil disabled");
            assertNoGlError(prefix + " stencil");
        });

        r.test(prefix + ": program/framebuffer/VAO/buffer bindings", () -> {
            GLDevice dev = CometRenderer.getDevice();
            GLProgram program = createSolidColorProgram(prefix + "_state_prog", 1f, 0f, 0f, 1f);
            int vao = dev.createVertexArray();
            int buf = dev.createBuffer();
            int ebuf = dev.createBuffer();
            int fb = dev.createFramebuffer();
            int fb2 = dev.createFramebuffer();
            try {
                psm.setProgram(program.getId());
                assertEquals(program.getId(), glGetInteger(GL20.GL_CURRENT_PROGRAM), "current program");

                psm.bindVAO(vao);
                assertEquals(vao, glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING), "VAO binding");

                psm.bindBuffer(BufferTarget.ARRAY_BUFFER, buf);
                assertEquals(buf, glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING), "array buffer binding");

                psm.bindBuffer(BufferTarget.ELEMENT_ARRAY_BUFFER, ebuf);
                assertEquals(ebuf, glGetInteger(GL15.GL_ELEMENT_ARRAY_BUFFER_BINDING), "element buffer binding");

                psm.setFramebuffer(fb);
                assertEquals(fb, glGetInteger(GL30.GL_FRAMEBUFFER_BINDING), "framebuffer binding");
                psm.setReadFramebuffer(fb2);
                assertEquals(fb2, glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING), "read framebuffer binding");
                psm.setDrawFramebuffer(fb);
                assertEquals(fb, glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING), "draw framebuffer binding");
                assertNoGlError(prefix + " bindings");
            } finally {
                closeProgram(program);
                dev.deleteFramebuffer(fb2);
                dev.deleteFramebuffer(fb);
                dev.deleteBuffer(ebuf);
                dev.deleteBuffer(buf);
                dev.deleteVertexArray(vao);
            }
        });

        r.test(prefix + ": texture unit and bindings", () -> {
            GLDevice dev = CometRenderer.getDevice();
            int tex = dev.createTexture();
            int sampler = dev.createSampler();
            try {
                psm.ensureTextureUnit(1);
                assertEquals(GL13.GL_TEXTURE1, glGetInteger(GL13.GL_ACTIVE_TEXTURE), "active texture unit");

                psm.bindTexture(1, tex);
                psm.ensureTextureUnit(1);
                assertEquals(tex, glGetInteger(GL11.GL_TEXTURE_BINDING_2D), "texture binding unit 1");

                psm.bindSampler(1, sampler);
                psm.ensureTextureUnit(1);
                assertEquals(sampler, glGetInteger(GL33.GL_SAMPLER_BINDING), "sampler binding unit 1");

                psm.ensureTextureUnit(0);
                assertNoGlError(prefix + " texture/sampler");
            } finally {
                dev.deleteSampler(sampler);
                dev.deleteTexture(tex);
            }
        });
    }

    // ============================================================
    // Delete invalidation in PipelineStateManager
    // ============================================================

    private static void testDeleteInvalidation(TestRunner r) {
        r.section("PipelineStateManager delete invalidation");
        int[] before = snapshotCounts();

        r.test("buffer delete invalidates cached binding", () -> {
            resetRendererState();
            GLDevice dev = CometRenderer.getDevice();
            PipelineStateManager psm = dev.getPipelineStateManager();

            int buf = dev.createBuffer();
            psm.bindBuffer(BufferTarget.ARRAY_BUFFER, buf);
            assertEquals(buf, glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING), "initial buffer bound");

            dev.deleteBuffer(buf);
            int buf2 = dev.createBuffer();
            psm.bindBuffer(BufferTarget.ARRAY_BUFFER, buf2);
            assertEquals(buf2, glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING), "new buffer bound after delete");
            dev.deleteBuffer(buf2);
            assertNoGlError("buffer delete invalidation");
        });

        r.test("texture delete invalidates cached binding", () -> {
            resetRendererState();
            GLDevice dev = CometRenderer.getDevice();
            PipelineStateManager psm = dev.getPipelineStateManager();

            int tex = dev.createTexture();
            psm.bindTexture(0, tex);
            psm.ensureTextureUnit(0);
            assertEquals(tex, glGetInteger(GL11.GL_TEXTURE_BINDING_2D), "initial texture bound");

            dev.deleteTexture(tex);
            int tex2 = dev.createTexture();
            psm.bindTexture(0, tex2);
            psm.ensureTextureUnit(0);
            assertEquals(tex2, glGetInteger(GL11.GL_TEXTURE_BINDING_2D), "new texture bound after delete");
            dev.deleteTexture(tex2);
            assertNoGlError("texture delete invalidation");
        });

        r.test("framebuffer delete invalidates cached binding", () -> {
            resetRendererState();
            GLDevice dev = CometRenderer.getDevice();
            PipelineStateManager psm = dev.getPipelineStateManager();

            int fb = dev.createFramebuffer();
            psm.setFramebuffer(fb);
            assertEquals(fb, glGetInteger(GL30.GL_FRAMEBUFFER_BINDING), "initial framebuffer bound");

            dev.deleteFramebuffer(fb);
            int fb2 = dev.createFramebuffer();
            psm.setFramebuffer(fb2);
            assertEquals(fb2, glGetInteger(GL30.GL_FRAMEBUFFER_BINDING), "new framebuffer bound after delete");
            dev.deleteFramebuffer(fb2);
            assertNoGlError("framebuffer delete invalidation");
        });

        r.test("sampler delete invalidates cached binding", () -> {
            resetRendererState();
            GLDevice dev = CometRenderer.getDevice();
            PipelineStateManager psm = dev.getPipelineStateManager();

            int sampler = dev.createSampler();
            psm.bindSampler(0, sampler);
            psm.ensureTextureUnit(0);
            assertEquals(sampler, glGetInteger(GL33.GL_SAMPLER_BINDING), "initial sampler bound");

            dev.deleteSampler(sampler);
            int sampler2 = dev.createSampler();
            psm.bindSampler(0, sampler2);
            psm.ensureTextureUnit(0);
            assertEquals(sampler2, glGetInteger(GL33.GL_SAMPLER_BINDING), "new sampler bound after delete");
            dev.deleteSampler(sampler2);
            assertNoGlError("sampler delete invalidation");
        });

        r.test("VAO delete invalidates cached binding", () -> {
            resetRendererState();
            GLDevice dev = CometRenderer.getDevice();
            PipelineStateManager psm = dev.getPipelineStateManager();

            int vao = dev.createVertexArray();
            psm.bindVAO(vao);
            assertEquals(vao, glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING), "initial VAO bound");

            dev.deleteVertexArray(vao);
            int vao2 = dev.createVertexArray();
            psm.bindVAO(vao2);
            assertEquals(vao2, glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING), "new VAO bound after delete");
            dev.deleteVertexArray(vao2);
            assertNoGlError("VAO delete invalidation");
        });

        r.test("program delete invalidates cached current program", () -> {
            resetRendererState();
            GLDevice dev = CometRenderer.getDevice();
            PipelineStateManager psm = dev.getPipelineStateManager();

            GLProgram p1 = createSolidColorProgram("del_inv_p1", 1f, 0f, 0f, 1f);
            psm.setProgram(p1.getId());
            assertEquals(p1.getId(), glGetInteger(GL20.GL_CURRENT_PROGRAM), "p1 current");
            p1.close();

            GLProgram p2 = createSolidColorProgram("del_inv_p2", 0f, 1f, 0f, 1f);
            psm.setProgram(p2.getId());
            assertEquals(p2.getId(), glGetInteger(GL20.GL_CURRENT_PROGRAM), "p2 current");
            p2.close();
            assertNoGlError("program delete invalidation");
        });

        r.test("delete invalidation section leaves no resource leak", () -> assertCountsEqual(before, "delete invalidation"));
    }

    // ============================================================
    // Default managers
    // ============================================================

    private static void testDefaultPaths(TestRunner r) {
        r.section("Default managers");
        int[] before = snapshotCounts();

        resetRendererState();

        r.test("DefaultDirectStateManager create/delete resources", () -> {
            resetRendererState();
            DefaultDirectStateManager dsm = new DefaultDirectStateManager();
            GLDevice dev = CometRenderer.getDevice();
            PipelineStateManager psm = dev.getPipelineStateManager();

            int tex = dsm.createTexture();
            psm.bindTexture(0, tex);
            dev.deleteTexture(tex);

            int fb = dsm.createFramebuffer();
            psm.setFramebuffer(fb);
            dev.deleteFramebuffer(fb);

            int buf = dsm.createBuffer();
            psm.bindBuffer(BufferTarget.ARRAY_BUFFER, buf);
            dev.deleteBuffer(buf);

            int vao = dsm.createVertexArray();
            psm.bindVAO(vao);
            dev.deleteVertexArray(vao);

            int sampler = dsm.createSampler();
            psm.bindSampler(0, sampler);
            dev.deleteSampler(sampler);

            assertNoGlError("DefaultDSM create/delete");
        });

        r.test("DefaultDSM attachFramebufferTexture preserves framebuffer binding", () -> {
            resetRendererState();
            DefaultDirectStateManager dsm = new DefaultDirectStateManager();
            FramebufferImpl target = createTestFramebuffer("def_attach_target", 4, 4, Color.BLACK, false, false);
            FramebufferImpl guard = createTestFramebuffer("def_attach_guard", 4, 4, Color.BLACK, false, false);
            GLTexture tex = createColorTexture("def_attach_tex", 4, 4);
            try {
                prepareRenderTarget(guard);
                guard.clearColor();
                int beforeBinding = glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);

                dsm.attachFramebufferTexture(target, GL30.GL_COLOR_ATTACHMENT0, tex);
                assertNoGlError("DefaultDSM attach");

                int afterBinding = glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
                assertEquals(beforeBinding, afterBinding, "framebuffer binding preserved");

                dsm.attachFramebufferTexture(target, GL30.GL_COLOR_ATTACHMENT0, null);
            } finally {
                closeFramebuffer(guard);
                closeFramebuffer(target);
                closeTexture(tex);
            }
        });

        r.test("DefaultDSM blitFramebuffer works and keeps target bound", () -> {
            resetRendererState();
            DefaultDirectStateManager dsm = new DefaultDirectStateManager();
            FramebufferImpl src = createTestFramebuffer("def_blit_src", 8, 8, new Color(255, 0, 0, 255), false, false);
            FramebufferImpl dst = createTestFramebuffer("def_blit_dst", 8, 8, Color.BLACK, false, false);
            try {
                prepareRenderTarget(src);
                src.clearColor();
                prepareRenderTarget(dst);
                dst.clearColor();

                dsm.blitFramebuffer(src.getId(), dst.getId(),
                        0, 0, 8, 8,
                        0, 0, 8, 8,
                        GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
                assertNoGlError("DefaultDSM blit");
                assertEquals(dst.getId(), glGetInteger(GL30.GL_FRAMEBUFFER_BINDING), "dst bound after blit");

                int[] px = readPixelRGBA(dst, 4, 4);
                assertTrue(px[0] > 200 && px[1] < 50 && px[2] < 50,
                        "blitted pixel red, got " + Arrays.toString(px));
            } finally {
                closeFramebuffer(dst);
                closeFramebuffer(src);
            }
        });

        r.test("DefaultDSM buffer and texture operations", () -> {
            resetRendererState();
            DefaultDirectStateManager dsm = new DefaultDirectStateManager();

            DirectStateManager prevDsm = CometRenderer.getDevice().getDirectStateManager();
            CometRenderer.getDevice().setDirectStateManager(dsm);

            GpuBuffer buf = new GpuBuffer(64, BufferUsage.STATIC_DRAW, BufferTarget.ARRAY_BUFFER);
            GLTexture tex = createColorTexture("def_tex_ops", 2, 2);
            try {
                ByteBuffer data = MemoryUtil.memAlloc(16);
                try {
                    dsm.bufferData(buf, 64L);
                    dsm.bufferData(buf, data);
                } finally {
                    MemoryUtil.memFree(data);
                }

                dsm.textureParameterInt(tex, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
                dsm.textureParameterFloat(tex, GL14.GL_TEXTURE_LOD_BIAS, 0.5f);
                dsm.textureStorage(tex);

                int pixelSize = tex.getColorMode().pixelSize();
                ByteBuffer onePixel = MemoryUtil.memAlloc(pixelSize);
                try {
                    dsm.textureImage(tex, 0, 0, 1, 1, onePixel);
                } finally {
                    MemoryUtil.memFree(onePixel);
                }

                CometGLFW.getWindow().getFramebuffer().bind(true);
                dsm.copyTexture(tex, 0, 0, 1, 1);

                ByteBuffer full = MemoryUtil.memAlloc(tex.getWidth() * tex.getHeight() * pixelSize);
                try {
                    dsm.copyTextureToBuffer(tex, full);
                } finally {
                    MemoryUtil.memFree(full);
                }
                assertNoGlError("DefaultDSM buffer/texture ops");
            } finally {
                closeTexture(tex);
                closeBuffer(buf);

                CometRenderer.getDevice().setDirectStateManager(prevDsm);
            }
        });

        r.test("DefaultDSM vertex attribute ARB functions", () -> {
            if (!GLCapabilities.supportsVertexAttributeBindings()) {
                System.out.println("[SKIP] ARB_vertex_attrib_binding not supported");
                return;
            }
            resetRendererState();
            DefaultDirectStateManager dsm = new DefaultDirectStateManager();
            GLDevice dev = CometRenderer.getDevice();
            int vao = dev.createVertexArray();
            try {
                dev.getPipelineStateManager().bindVAO(vao);
                dsm.enableVertexAttributeArray(vao, 0);
                dsm.vertexAttributeFormat(vao, 0, 3, GL11.GL_FLOAT, false, 0);
                dsm.vertexAttributeBinding(vao, 0, 0);
                dsm.vertexBindingDivisor(vao, 0, 1);
                assertNoGlError("DefaultDSM vertex attribute functions");
            } finally {
                dev.deleteVertexArray(vao);
            }
        });

        r.test("DefaultVertexFormatManager non-instanced draw", () -> {
            resetRendererState();
            GLProgram program = createSolidColorProgram("def_vfm_prog", 1f, 0f, 0f, 1f);
            FramebufferImpl fb = createTestFramebuffer("def_vfm_fb", 32, 32, Color.BLACK, false, false);
            VertexFormat format = VertexFormat.builder(VertexFormatType.PerVertex).build();
            GpuBuffer vbuf = null;
            try {
                ByteBuffer data = MemoryUtil.memAlloc(9 * Float.BYTES);
                FloatBuffer floats = data.asFloatBuffer();
                floats.put(-0.5f).put(-0.5f).put(0f);
                floats.put(0.5f).put(-0.5f).put(0f);
                floats.put(0f).put(0.5f).put(0f);
                data.limit(9 * Float.BYTES);
                data.position(0);

                vbuf = new GpuBuffer(data, BufferUsage.STATIC_DRAW, BufferTarget.ARRAY_BUFFER, false);
                MemoryUtil.memFree(data);

                prepareRenderTarget(fb);
                fb.clearColor();
                CometRenderer.setCurrentProgram(program);
                program.bind();

                new DefaultVertexFormatManager().bindFormatBuffer(vbuf, format);
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);

                assertNoGlError("DefaultVFM non-instanced draw");
                int[] px = readPixelRGBA(fb, 16, 16);
                assertTrue(px[0] > 200 && px[1] < 50 && px[2] < 50,
                        "pixel should be red, got " + Arrays.toString(px));
            } finally {
                closeBuffer(vbuf);
                closeVertexFormat(format);
                closeProgram(program);
                closeFramebuffer(fb);
            }
        });

        r.test("DefaultVertexFormatManager instanced draw", () -> {
            resetRendererState();
            GLProgram program = createSolidColorProgram("def_vfm_inst_prog", 1f, 0f, 0f, 1f);
            FramebufferImpl fb = createTestFramebuffer("def_vfm_inst_fb", 32, 32, Color.BLACK, false, false);
            VertexFormat perVertexFmt = VertexFormat.builder(VertexFormatType.PerVertex).build();
            VertexFormat perInstFmt = VertexFormat.builder(VertexFormatType.PerInstance)
                    .attribute("Dummy", VertexAttributeType.VECTOR_3_FLOAT, 1)
                    .build();
            InstancedVertexFormat instFmt = new InstancedVertexFormat(perVertexFmt, perInstFmt);
            GpuBuffer vbuf = null;
            GpuBuffer ibuf = null;
            try {
                ByteBuffer vdata = MemoryUtil.memAlloc(9 * Float.BYTES);
                FloatBuffer floats = vdata.asFloatBuffer();
                floats.put(-0.5f).put(-0.5f).put(0f);
                floats.put(0.5f).put(-0.5f).put(0f);
                floats.put(0f).put(0.5f).put(0f);
                vdata.limit(9 * Float.BYTES);
                vdata.position(0);
                vbuf = new GpuBuffer(vdata, BufferUsage.STATIC_DRAW, BufferTarget.ARRAY_BUFFER, false);
                MemoryUtil.memFree(vdata);

                ByteBuffer idata = MemoryUtil.memAlloc(12);
                ibuf = new GpuBuffer(idata, BufferUsage.STATIC_DRAW, BufferTarget.ARRAY_BUFFER, false);
                MemoryUtil.memFree(idata);

                prepareRenderTarget(fb);
                fb.clearColor();
                CometRenderer.setCurrentProgram(program);
                program.bind();

                new DefaultVertexFormatManager().bindInstancedFormatBuffer(vbuf, ibuf, instFmt);
                GL31.glDrawArraysInstanced(GL11.GL_TRIANGLES, 0, 3, 1);

                assertNoGlError("DefaultVFM instanced draw");
                int[] px = readPixelRGBA(fb, 16, 16);
                assertTrue(px[0] > 200 && px[1] < 50 && px[2] < 50,
                        "pixel should be red, got " + Arrays.toString(px));
            } finally {
                closeBuffer(ibuf);
                closeBuffer(vbuf);
                closeInstancedFormat(instFmt);
                closeVertexFormat(perInstFmt);
                closeVertexFormat(perVertexFmt);
                closeProgram(program);
                closeFramebuffer(fb);
            }
        });

        r.test("default managers section leaves no resource leak", () -> assertCountsEqual(before, "default managers"));
    }

    // ============================================================
    // Rendering
    // ============================================================

    private static void testRendering(TestRunner r) {
        r.section("Rendering");
        int[] before = snapshotCounts();

        r.test("simple triangle draw to FBO", () -> {
            resetRendererState();
            GLProgram program = createSolidColorProgram("render_solid", 1f, 0f, 0f, 1f);
            FramebufferImpl fb = createTestFramebuffer("render_solid_fb", 32, 32, Color.BLACK, false, false);
            IMesh mesh = null;
            try {
                mesh = CometRenderer.createMesh(DrawMode.TRIANGLES, VertexFormat.POSITION, b -> b
                        .vertex(-0.5f, -0.5f, 0f)
                        .vertex(0.5f, -0.5f, 0f)
                        .vertex(0f, 0.5f, 0f));

                prepareRenderTarget(fb);
                fb.clearColor();

                CometRenderer.setCurrentProgram(program);
                CometRenderer.draw(mesh, true);
                mesh = null;

                assertNoGlError("simple draw");
                int[] center = readPixelRGBA(fb, 16, 16);
                assertTrue(center[0] > 200 && center[1] < 50 && center[2] < 50,
                        "center red, got " + Arrays.toString(center));
                int[] corner = readPixelRGBA(fb, 1, 1);
                assertTrue(corner[0] < 50 && corner[1] < 50 && corner[2] < 50,
                        "corner black, got " + Arrays.toString(corner));
            } finally {
                closeMesh(mesh);
                closeProgram(program);
                closeFramebuffer(fb);
            }
        });

        r.test("uniform program draw (QUADS indexed path)", () -> {
            resetRendererState();
            GLProgram program = createUniformProgram("render_uniform");
            FramebufferImpl fb = createTestFramebuffer("render_uniform_fb", 16, 16, Color.BLACK, false, false);
            IMesh mesh = null;
            try {
                program.getUniform("proj", UniformType.MATRIX4).set(new Matrix4f());
                program.getUniform("uColor", UniformType.VEC4).set(new Vector4f(0f, 1f, 0f, 1f));

                mesh = CometRenderer.createMesh(DrawMode.QUADS, VertexFormat.POSITION, b -> b
                        .vertex(-1f, -1f, 0f)
                        .vertex(1f, -1f, 0f)
                        .vertex(1f, 1f, 0f)
                        .vertex(-1f, 1f, 0f));

                prepareRenderTarget(fb);
                fb.clearColor();

                CometRenderer.setCurrentProgram(program);
                CometRenderer.draw(mesh, true);
                mesh = null;

                assertNoGlError("uniform draw");
                int[] px = readPixelRGBA(fb, 8, 8);
                assertTrue(px[1] > 200 && px[0] < 50 && px[2] < 50,
                        "center green, got " + Arrays.toString(px));
            } finally {
                closeMesh(mesh);
                closeProgram(program);
                closeFramebuffer(fb);
            }
        });

        r.test("global shaderColor uniform applied on draw", () -> {
            resetRendererState();
            GLProgram program = createShaderColorProgram("render_color");
            FramebufferImpl fb = createTestFramebuffer("render_color_fb", 16, 16, Color.BLACK, false, false);
            IMesh mesh = null;
            ShaderColor color = CometRenderer.getShaderColor();
            color.resetColor();
            try (ShaderColorScope scope = color.scoped(0f, 1f, 0f, 1f)) {
                mesh = CometRenderer.createMesh(DrawMode.QUADS, VertexFormat.POSITION, b -> b
                        .vertex(-1f, -1f, 0f)
                        .vertex(1f, -1f, 0f)
                        .vertex(1f, 1f, 0f)
                        .vertex(-1f, 1f, 0f));

                prepareRenderTarget(fb);
                fb.clearColor();

                CometRenderer.setCurrentProgram(program);
                CometRenderer.applyShaderColorUniform();
                CometRenderer.draw(mesh, true);
                mesh = null;

                assertNoGlError("shaderColor draw");
                int[] px = readPixelRGBA(fb, 8, 8);
                assertTrue(px[1] > 200 && px[0] < 50 && px[2] < 50,
                        "center green, got " + Arrays.toString(px));
            } finally {
                closeMesh(mesh);
                color.resetColor();
                closeProgram(program);
                closeFramebuffer(fb);
            }
        });

        r.test("shaderColor mask draw", () -> {
            resetRendererState();
            GLProgram program = createShaderColorProgram("render_color_mask");
            FramebufferImpl fb = createTestFramebuffer("render_color_mask_fb", 16, 16, Color.BLACK, false, false);
            IMesh mesh = null;
            ShaderColor color = CometRenderer.getShaderColor();
            color.resetColor();
            try (ShaderColorScope baseScope = color.scoped(1f, 1f, 1f, 1f);
                 ShaderColorScope maskScope = color.scopedMask(0.5f, 0.5f, 0.5f, 1f)) {
                mesh = CometRenderer.createMesh(DrawMode.QUADS, VertexFormat.POSITION, b -> b
                        .vertex(-1f, -1f, 0f)
                        .vertex(1f, -1f, 0f)
                        .vertex(1f, 1f, 0f)
                        .vertex(-1f, 1f, 0f));

                prepareRenderTarget(fb);
                fb.clearColor();

                CometRenderer.setCurrentProgram(program);
                CometRenderer.applyShaderColorUniform();
                CometRenderer.draw(mesh, true);
                mesh = null;

                assertNoGlError("shaderColor mask draw");
                int[] px = readPixelRGBA(fb, 8, 8);
                assertTrue(px[0] >= 120 && px[0] <= 135
                                && px[1] >= 120 && px[1] <= 135
                                && px[2] >= 120 && px[2] <= 135,
                        "center ~half gray, got " + Arrays.toString(px));
            } finally {
                closeMesh(mesh);
                color.resetColor();
                closeProgram(program);
                closeFramebuffer(fb);
            }
        });

        r.test("nested scissor intersection affects draw", () -> {
            resetRendererState();
            GLProgram program = createSolidColorProgram("render_scissor", 1f, 0f, 0f, 1f);
            FramebufferImpl fb = createTestFramebuffer("render_scissor_fb", 32, 32, Color.BLACK, false, false);
            IMesh mesh = null;
            ScissorStack ss = CometRenderer.getScissorStack();
            try {
                mesh = CometRenderer.createMesh(DrawMode.QUADS, VertexFormat.POSITION, b -> b
                        .vertex(-1f, -1f, 0f)
                        .vertex(1f, -1f, 0f)
                        .vertex(1f, 1f, 0f)
                        .vertex(-1f, 1f, 0f));

                prepareRenderTarget(fb);
                fb.clearColor();

                CometRenderer.setCurrentProgram(program);
                ss.push(new ScissorRect(0, 0, 32, 32));
                ss.push(new ScissorRect(16, 0, 16, 32));
                CometRenderer.draw(mesh, true);
                mesh = null;

                assertNoGlError("scissor draw");
                int[] left = readPixelRGBA(fb, 8, 16);
                int[] right = readPixelRGBA(fb, 24, 16);
                assertTrue(left[0] < 50 && left[1] < 50 && left[2] < 50,
                        "left outside scissor black, got " + Arrays.toString(left));
                assertTrue(right[0] > 200 && right[1] < 50 && right[2] < 50,
                        "right inside scissor red, got " + Arrays.toString(right));
            } finally {
                closeScissorStack(ss);
                closeMesh(mesh);
                closeProgram(program);
                closeFramebuffer(fb);
            }
        });

        r.test("instanced draw (triangles and quads)", () -> {
            resetRendererState();
            GLProgram program = createSolidColorProgram("render_inst", 1f, 0f, 0f, 1f);
            FramebufferImpl fb = createTestFramebuffer("render_inst_fb", 32, 32, Color.BLACK, false, false);
            VertexFormat perInstFmt = VertexFormat.builder(VertexFormatType.PerInstance)
                    .attribute("Dummy", VertexAttributeType.VECTOR_3_FLOAT, 1)
                    .build();
            InstancedVertexFormat instFmt = new InstancedVertexFormat(VertexFormat.POSITION, perInstFmt);
            IMesh pvTri = null;
            IMesh pi = null;
            IMesh pvQuad = null;
            try {
                pvTri = CometRenderer.createMesh(DrawMode.TRIANGLES, VertexFormat.POSITION, b -> b
                        .vertex(-0.5f, -0.5f, 0f)
                        .vertex(0.5f, -0.5f, 0f)
                        .vertex(0f, 0.5f, 0f));
                pi = CometRenderer.createMesh(DrawMode.QUADS, perInstFmt, b -> {
                    b.beginInstance().attribute("Dummy", VertexAttributeType.FLOAT, 0f, 0f, 0f);
                    b.beginInstance().attribute("Dummy", VertexAttributeType.FLOAT, 0f, 0f, 0f);
                });

                InstancedMesh im = new InstancedMesh(pvTri, pi, instFmt, 2, true, true);
                prepareRenderTarget(fb);
                fb.clearColor();
                CometRenderer.setCurrentProgram(program);
                CometRenderer.drawInstanced(im, true);
                pvTri = null;
                pi = null;

                assertNoGlError("instanced draw triangles");
                int[] px = readPixelRGBA(fb, 16, 16);
                assertTrue(px[0] > 200 && px[1] < 50,
                        "instanced triangle red, got " + Arrays.toString(px));

                pvQuad = CometRenderer.createMesh(DrawMode.QUADS, VertexFormat.POSITION, b -> b
                        .vertex(-1f, -1f, 0f)
                        .vertex(1f, -1f, 0f)
                        .vertex(1f, 1f, 0f)
                        .vertex(-1f, 1f, 0f));
                pi = CometRenderer.createMesh(DrawMode.QUADS, perInstFmt, b ->
                        b.beginInstance().attribute("Dummy", VertexAttributeType.FLOAT, 0f, 0f, 0f));

                InstancedMesh imQuad = new InstancedMesh(pvQuad, pi, instFmt, 1, true, true);
                prepareRenderTarget(fb);
                fb.clearColor();
                CometRenderer.setCurrentProgram(program);
                CometRenderer.drawInstanced(imQuad, true);
                pvQuad = null;
                pi = null;

                assertNoGlError("instanced draw quads");
                px = readPixelRGBA(fb, 16, 16);
                assertTrue(px[0] > 200 && px[1] < 50,
                        "instanced quad red, got " + Arrays.toString(px));
            } finally {
                closeMesh(pvTri);
                closeMesh(pvQuad);
                closeMesh(pi);
                closeInstancedFormat(instFmt);
                closeVertexFormat(perInstFmt);
                closeProgram(program);
                closeFramebuffer(fb);
            }
        });

        r.test("rendering section leaves no resource leak", () -> assertCountsEqual(before, "rendering"));
    }

    // ============================================================
    // Compiler extension for warnings test
    // ============================================================

    private static final class NoopExtension extends CompilerExtension {

        private NoopExtension(String name) {
            super(name);
        }

        @Override
        public void onCreateGLSLBuilder(Registry registry) {
        }

        @Override
        public void processCompile(Registry shaderRegistry, Registry builderRegistry) {
        }
    }
}