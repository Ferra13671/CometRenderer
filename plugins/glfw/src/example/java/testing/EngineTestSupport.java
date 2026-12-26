package testing;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.BufferTarget;
import com.ferra13671.cometrenderer.buffer.BufferUsage;
import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferImpl;
import com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferInfo;
import com.ferra13671.cometrenderer.device.state.PipelineStateManagerImpl;
import com.ferra13671.cometrenderer.glsl.GLProgram;
import com.ferra13671.cometrenderer.glsl.GLSLLoader;
import com.ferra13671.cometrenderer.glsl.shader.GLShader;
import com.ferra13671.cometrenderer.glsl.shader.ShaderType;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.plugins.glfw.CometGLFW;
import com.ferra13671.cometrenderer.texture.GLTexture;
import com.ferra13671.cometrenderer.vertex.format.VertexFormat;
import org.lwjgl.opengl.*;
import org.lwjgl.system.MemoryUtil;

import java.awt.Color;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import static testing.TestRunner.*;

public final class EngineTestSupport {
    private EngineTestSupport() {}

    // ------------------------------------------------------------
    // GL error helpers
    // ------------------------------------------------------------

    public static void clearGlErrors() {
        for (int i = 0; i < 256; i++) {
            int err = GL11.glGetError();
            if (err == GL11.GL_NO_ERROR)
                return;
        }
        throw new AssertionError("Too many GL errors while clearing queue");
    }

    public static String glErrorName(int err) {
        switch (err) {
            case GL11.GL_NO_ERROR: return "GL_NO_ERROR";
            case GL11.GL_INVALID_ENUM: return "GL_INVALID_ENUM";
            case GL11.GL_INVALID_VALUE: return "GL_INVALID_VALUE";
            case GL11.GL_INVALID_OPERATION: return "GL_INVALID_OPERATION";
            case GL11.GL_STACK_OVERFLOW: return "GL_STACK_OVERFLOW";
            case GL11.GL_STACK_UNDERFLOW: return "GL_STACK_UNDERFLOW";
            case GL11.GL_OUT_OF_MEMORY: return "GL_OUT_OF_MEMORY";
            default: return "GL_ERROR_0x" + Integer.toHexString(err);
        }
    }

    public static void assertNoGlError(String label) {
        int first = 0;
        for (int i = 0; i < 256; i++) {
            int err = GL11.glGetError();
            if (err == GL11.GL_NO_ERROR)
                break;
            if (first == 0)
                first = err;
        }
        if (first != 0) {
            throw new AssertionError(label + ": GL error " + glErrorName(first)
                    + " (0x" + Integer.toHexString(first) + ")");
        }
    }

    // ------------------------------------------------------------
    // glGet helpers
    // ------------------------------------------------------------

    public static int glGetInteger(int pname) {
        return GL11.glGetInteger(pname);
    }

    public static int[] glGetIntegerv(int pname, int count) {
        ByteBuffer bb = MemoryUtil.memAlloc(count * Integer.BYTES);
        try {
            IntBuffer buf = bb.asIntBuffer();
            buf.clear();
            GL11.glGetIntegerv(pname, buf);
            int[] out = new int[count];
            for (int i = 0; i < count; i++)
                out[i] = buf.get(i);
            return out;
        } finally {
            MemoryUtil.memFree(bb);
        }
    }

    public static float[] glGetFloatv(int pname, int count) {
        ByteBuffer bb = MemoryUtil.memAlloc(count * Float.BYTES);
        try {
            FloatBuffer buf = bb.asFloatBuffer();
            buf.clear();
            GL11.glGetFloatv(pname, buf);
            float[] out = new float[count];
            for (int i = 0; i < count; i++)
                out[i] = buf.get(i);
            return out;
        } finally {
            MemoryUtil.memFree(bb);
        }
    }

    // ------------------------------------------------------------
    // State reset
    // ------------------------------------------------------------

    public static void resetGLStateToDefaults() {
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_STENCIL_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);

        GL11.glCullFace(GL11.GL_BACK);
        GL11.glFrontFace(GL11.GL_CCW);
        GL11.glPolygonMode(GL11.GL_FRONT_AND_BACK, GL11.GL_FILL);

        GL11.glColorMask(true, true, true, true);
        GL11.glDepthMask(true);
        GL11.glStencilMask(0xFF);

        GL14.glBlendFuncSeparate(GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ONE, GL11.GL_ZERO);
        GL20.glBlendEquationSeparate(GL14.GL_FUNC_ADD, GL14.GL_FUNC_ADD);
        GL14.glBlendColor(0f, 0f, 0f, 0f);

        GL11.glDepthFunc(GL11.GL_LESS);
        GL11.glStencilFunc(GL11.GL_ALWAYS, 0, 0xFFFFFFFF);
        GL11.glStencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_KEEP);

        GL11.glClearColor(0f, 0f, 0f, 0f);
        GL11.glClearDepth(1.0);
        GL11.glClearStencil(0);

        GL20.glUseProgram(0);
        GL30.glBindVertexArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, 0);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);

        for (int i = 0; i < 32; i++) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + i);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
            GL33.glBindSampler(i, 0);
        }
        GL13.glActiveTexture(GL13.GL_TEXTURE0);

        try {
            int w = CometGLFW.getWindow().getFramebufferWidth();
            int h = CometGLFW.getWindow().getFramebufferHeight();
            if (w > 0 && h > 0) {
                GL11.glViewport(0, 0, w, h);
                GL11.glScissor(0, 0, w, h);
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Полный сброс глобального состояния: чистим scissor stack, сбрасываем GL
     * и создаём свежий cached PipelineStateManagerImpl (чтобы его кэш совпадал
     * с реальным GL после сброса).
     */
    public static void resetRendererState() {
        CometRenderer.getScissorStack().clear();
        resetGLStateToDefaults();
        CometRenderer.getDevice().setPipelineStateManager(new PipelineStateManagerImpl());
        clearGlErrors();
    }

    // ------------------------------------------------------------
    // Resource counts
    // ------------------------------------------------------------

    public static int[] snapshotCounts() {
        return new int[]{
                CometRenderer.getProgramsCount(),
                CometRenderer.getShadersCount(),
                CometRenderer.getTexturesCount(),
                CometRenderer.getFramebuffersCount(),
                CometRenderer.getSamplersCount(),
                CometRenderer.getVertexArraysCount()
        };
    }

    public static void assertCountsEqual(int[] expected, String label) {
        int[] actual = snapshotCounts();
        assertEquals(expected[0], actual[0], label + ": programs");
        assertEquals(expected[1], actual[1], label + ": shaders");
        assertEquals(expected[2], actual[2], label + ": textures");
        assertEquals(expected[3], actual[3], label + ": framebuffers");
        assertEquals(expected[4], actual[4], label + ": samplers");
        assertEquals(expected[5], actual[5], label + ": vertex arrays");
    }

    /**
     * Прогревает VAO для статического VertexFormat.POSITION с помощью активного
     * VertexFormatManager, чтобы дальше не было «ленивого» создания ресурса
     * посреди проверок утечек.
     */
    public static void warmupStaticVertexFormats() {
        GpuBuffer temp = new GpuBuffer(36, BufferUsage.STATIC_DRAW, BufferTarget.ARRAY_BUFFER);
        try {
            CometRenderer.getDevice().getVertexFormatManager()
                    .bindFormatBuffer(temp, VertexFormat.POSITION);
        } finally {
            temp.close();
        }
    }

    // ------------------------------------------------------------
    // Framebuffer / texture helpers
    // ------------------------------------------------------------

    public static FramebufferImpl createTestFramebuffer(String name, int w, int h,
                                                        Color clearColor,
                                                        boolean useDepth,
                                                        boolean useStencil) {
        return new FramebufferImpl(FramebufferInfo.builder()
                .name(name)
                .width(w)
                .height(h)
                .useColor(true)
                .useDepth(useDepth)
                .useStencil(useStencil)
                .clearColor(clearColor)
                .build());
    }

    public static GLTexture createColorTexture(String name, int w, int h) {
        return GLTexture.builder()
                .name(name)
                .info(w, h)
                .build();
    }

    public static void prepareRenderTarget(FramebufferImpl fb) {
        while (!CometRenderer.getScissorStack().isEmpty())
            CometRenderer.getScissorStack().pop();

        CometRenderer.disableBlend();
        CometRenderer.disableDepthTest();
        CometRenderer.disableStencil();
        CometRenderer.disableCullFace();
        CometRenderer.getDevice().getPipelineStateManager().setScissor(false);

        fb.bind(true);
    }

    public static int[] readPixelRGBA(FramebufferImpl fb, int x, int y) {
        GLTexture colorTex = fb.getColorTexture();
        assertNotNull(colorTex, "Framebuffer has no color texture");

        fb.bindRead();
        GL11.glReadBuffer(GL30.GL_COLOR_ATTACHMENT0);
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);

        ByteBuffer buf = MemoryUtil.memAlloc(4);
        try {
            buf.clear();
            GL11.glReadPixels(x, y, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);
            int[] out = new int[4];
            for (int i = 0; i < 4; i++)
                out[i] = buf.get(i) & 0xFF;
            return out;
        } finally {
            MemoryUtil.memFree(buf);
        }
    }

    // ------------------------------------------------------------
    // Program helpers
    // ------------------------------------------------------------

    public static GLProgram createSolidColorProgram(String name, float r, float g, float b, float a) {
        String vsSrc = """
                #version 330 core
                layout(location = 0) in vec3 aPos;
                void main() { gl_Position = vec4(aPos, 1.0); }
                """;
        String fsSrc = "#version 330 core\n"
                + "out vec4 fragColor;\n"
                + "void main() { fragColor = vec4(" + r + ", " + g + ", " + b + ", " + a + "); }";

        GLShader vs = GLShader.builder()
                .info(name + "_vs", GLSLLoader.STRING, vsSrc, ShaderType.Vertex)
                .build();
        GLShader fs = GLShader.builder()
                .info(name + "_fs", GLSLLoader.STRING, fsSrc, ShaderType.Fragment)
                .build();

        try {
            return GLProgram.builder()
                    .name(name)
                    .shader(vs)
                    .shader(fs)
                    .build();
        } finally {
            vs.close();
            fs.close();
        }
    }

    public static GLProgram createUniformProgram(String name) {
        String vsSrc = """
                #version 330 core
                layout(location = 0) in vec3 aPos;
                uniform mat4 proj;
                void main() { gl_Position = proj * vec4(aPos, 1.0); }
                """;
        String fsSrc = """
                #version 330 core
                uniform vec4 uColor;
                out vec4 fragColor;
                void main() { fragColor = uColor; }
                """;

        GLShader vs = GLShader.builder()
                .info(name + "_vs", GLSLLoader.STRING, vsSrc, ShaderType.Vertex)
                .uniform("proj", UniformType.MATRIX4)
                .build();
        GLShader fs = GLShader.builder()
                .info(name + "_fs", GLSLLoader.STRING, fsSrc, ShaderType.Fragment)
                .uniform("uColor", UniformType.VEC4)
                .build();

        try {
            return GLProgram.builder()
                    .name(name)
                    .shader(vs)
                    .shader(fs)
                    .build();
        } finally {
            vs.close();
            fs.close();
        }
    }

    public static GLProgram createShaderColorProgram(String name) {
        String vsSrc = """
                #version 330 core
                layout(location = 0) in vec3 aPos;
                void main() { gl_Position = vec4(aPos, 1.0); }
                """;
        String fsSrc = """
                #version 330 core
                uniform vec4 shaderColor;
                out vec4 fragColor;
                void main() { fragColor = shaderColor; }
                """;

        GLShader vs = GLShader.builder()
                .info(name + "_vs", GLSLLoader.STRING, vsSrc, ShaderType.Vertex)
                .build();
        GLShader fs = GLShader.builder()
                .info(name + "_fs", GLSLLoader.STRING, fsSrc, ShaderType.Fragment)
                .build();

        try {
            return GLProgram.builder(CometRenderer.getColorSnippet())
                    .name(name)
                    .shader(vs)
                    .shader(fs)
                    .build();
        } finally {
            vs.close();
            fs.close();
        }
    }

    // ------------------------------------------------------------
    // Explicit close helpers (avoid relying on interface inheritance)
    // ------------------------------------------------------------

    public static void closeBuffer(GpuBuffer buffer) {
        if (buffer != null) buffer.close();
    }

    public static void closeTexture(GLTexture texture) {
        if (texture != null) texture.close();
    }

    public static void closeFramebuffer(FramebufferImpl framebuffer) {
        if (framebuffer != null) framebuffer.close();
    }

    public static void closeProgram(GLProgram program) {
        if (program != null) program.close();
    }

    public static void closeShader(GLShader shader) {
        if (shader != null) shader.close();
    }

    public static void closeVertexFormat(VertexFormat format) {
        if (format != null) format.close();
    }

    public static void closeInstancedFormat(
            com.ferra13671.cometrenderer.vertex.format.instanced.InstancedVertexFormat format) {
        if (format != null) format.close();
    }

    public static void closeMesh(com.ferra13671.cometrenderer.vertex.mesh.IMesh mesh) {
        if (mesh != null) mesh.close();
    }

    public static void closeScissorStack(com.ferra13671.cometrenderer.scissor.ScissorStack stack) {
        while (!stack.isEmpty())
            stack.pop();
    }
}