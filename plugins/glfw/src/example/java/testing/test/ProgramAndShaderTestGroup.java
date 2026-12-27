package testing.test;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.exceptions.CometException;
import com.ferra13671.cometrenderer.glsl.GLProgram;
import com.ferra13671.cometrenderer.glsl.GLSLLoader;
import com.ferra13671.cometrenderer.glsl.compiler.CometCompiler;
import com.ferra13671.cometrenderer.glsl.compiler.CompilerExtension;
import com.ferra13671.cometrenderer.glsl.shader.GLShader;
import com.ferra13671.cometrenderer.glsl.shader.ShaderType;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.Matrix4FGLUniform;
import com.ferra13671.cometrenderer.texture.GLTexture;
import com.ferra13671.cometrenderer.utils.Logger;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import testing.TestGroup;

import java.util.ArrayList;
import java.util.List;

import static testing.EngineTestSupport.*;
import static testing.TestRunner.*;

public class ProgramAndShaderTestGroup extends TestGroup {

    public ProgramAndShaderTestGroup() {
        super("Programs / Shaders / Uniforms");

        add("uniform program get/consume/set/bind", () -> {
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

        add("sampler order: shader samplers -> program samplers", () -> {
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

        add("duplicate uniform/shader/extension warnings via logger", () -> {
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

        add("GLProgram after close: getId/getUniform/getSampler throw ISE", () -> {
            GLProgram p = createSolidColorProgram("closed_prog_access", 1f, 0f, 0f, 1f);
            p.close();
            assertThrows(IllegalStateException.class, p::getId, "getId after close");
            assertThrows(IllegalStateException.class, () -> p.getUniform("u", UniformType.FLOAT), "getUniform after close");
            assertThrows(IllegalStateException.class, () -> p.getUniformNullable("u", UniformType.FLOAT), "getUniformNullable after close");
            assertThrows(IllegalStateException.class, () -> p.getSampler(0), "getSampler after close");
            assertThrows(IllegalStateException.class, () -> p.getSamplerNullable(0), "getSamplerNullable after close");
        });

        add("GLShader after close: getId throws ISE", () -> {
            GLShader sh = GLShader.builder()
                    .info("closed_shader_access", GLSLLoader.STRING,
                            "#version 330 core\nvoid main() { gl_Position = vec4(0.0); }",
                            ShaderType.Vertex)
                    .build();
            sh.close();
            assertThrows(IllegalStateException.class, sh::getId, "getId after close");
        });

        add("GLShader.builder().build() without info throws IllegalBuilderArgument", () -> {
            Throwable t = assertThrows(Throwable.class, () -> GLShader.builder().build(), "no info");
            assertTrue(t instanceof CometException, "expected CometException, got " + t.getClass().getName());
        });

        add("GLProgram.builder().build() without name throws", () -> {
            GLShader vs = GLShader.builder()
                    .info("noname_vs", GLSLLoader.STRING,
                            "#version 330 core\nvoid main() { gl_Position = vec4(0.0); }",
                            ShaderType.Vertex)
                    .build();
            GLShader fs = GLShader.builder()
                    .info("noname_fs", GLSLLoader.STRING,
                            "#version 330 core\nout vec4 fc;\nvoid main() { fc = vec4(1.0); }",
                            ShaderType.Fragment)
                    .build();
            try {
                Throwable t = assertThrows(Throwable.class,
                        () -> GLProgram.builder().shader(vs).shader(fs).build(),
                        "no name");
                assertTrue(t instanceof CometException, "expected CometException");
            } finally {
                closeShader(vs);
                closeShader(fs);
            }
        });

        add("GLProgram.builder().build() without vertex/fragment shaders throws", () -> {
            Throwable t = assertThrows(Throwable.class,
                    () -> GLProgram.builder().name("no_shaders").build(),
                    "no shaders");
            assertTrue(t instanceof CometException, "expected CometException");
        });

        add("shader compile failure throws and includes context", () -> {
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

        add("program link failure throws", () -> {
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

        add("shader/program close idempotency and GL errors", () -> {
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

        add("Matrix uniform set/upload after close throws", () -> {
            GLProgram p = createUniformProgram("matrix_close_prog");
            Matrix4FGLUniform u = p.getUniform("proj", UniformType.MATRIX4);
            p.close();
            assertThrows(IllegalStateException.class, () -> u.set(new Matrix4f()), "set after close");
            assertThrows(IllegalStateException.class, u::upload, "upload after close");
        });

        add("Matrix uniform set twice does not overflow", () -> {
            GLProgram p = createUniformProgram("matrix_double_set_prog");
            try {
                Matrix4FGLUniform u = p.getUniform("proj", UniformType.MATRIX4);
                u.set(new Matrix4f());
                u.set(new Matrix4f().scale(2f));          // без BufferOverflowException
                u.upload();
                assertNoGlError("matrix uniform double set");
            } finally {
                closeProgram(p);
            }
        });

        add("GLDevice.deleteProgram clears currentProgram", () -> {
            resetRendererState();
            GLProgram p = createSolidColorProgram("delete_current_prog", 1f, 0f, 0f, 1f);
            CometRenderer.setCurrentProgram(p);
            assertSame(p, CometRenderer.getCurrentProgram(), "p is current");
            p.close();
            assertNull(CometRenderer.getCurrentProgram(), "currentProgram cleared on delete");
        });

        add("removeComments preserves code between block comments", () -> {
            String src = """
            #version 330 core
            /* first comment */ void main() { /* second comment */ gl_Position = vec4(0.0); }
            """;
            GLShader shader = GLShader.builder()
                    .info("block_comments_shader", GLSLLoader.STRING, src, ShaderType.Vertex)
                    .build();
            shader.close();
            assertNoGlError("block comments shader compile");
        });

        addLeakCheck();
    }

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
