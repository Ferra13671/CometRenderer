package testing.test;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferImpl;
import com.ferra13671.cometrenderer.glsl.GLProgram;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.scissor.ScissorRect;
import com.ferra13671.cometrenderer.scissor.ScissorStack;
import com.ferra13671.cometrenderer.shadercolor.ShaderColor;
import com.ferra13671.cometrenderer.shadercolor.ShaderColorScope;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.attribute.VertexAttributeType;
import com.ferra13671.cometrenderer.vertex.format.VertexFormat;
import com.ferra13671.cometrenderer.vertex.format.VertexFormatType;
import com.ferra13671.cometrenderer.vertex.format.instanced.InstancedVertexFormat;
import com.ferra13671.cometrenderer.vertex.mesh.IMesh;
import com.ferra13671.cometrenderer.vertex.mesh.InstancedMesh;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import testing.TestGroup;

import java.awt.*;
import java.util.Arrays;

import static testing.EngineTestSupport.*;
import static testing.TestRunner.*;

public class RenderingTestGroup extends TestGroup {

    public RenderingTestGroup() {
        super("Rendering");

        add("simple triangle draw to FBO", () -> {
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

        add("uniform program draw (QUADS indexed path)", () -> {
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

        add("global shaderColor uniform applied on draw", () -> {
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

        add("shaderColor mask draw", () -> {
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

        add("nested scissor intersection affects draw", () -> {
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

        add("instanced draw (triangles and quads)", () -> {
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

        add("drawInstanced with instanceCount=0 is no-op", () -> {
            resetRendererState();
            VertexFormat perInstFmt = VertexFormat.builder(VertexFormatType.PerInstance)
                    .attribute("Dummy", VertexAttributeType.VECTOR_3_FLOAT, 1).build();
            InstancedVertexFormat instFmt = new InstancedVertexFormat(VertexFormat.POSITION, perInstFmt);
            IMesh pv = CometRenderer.createMesh(DrawMode.TRIANGLES, VertexFormat.POSITION, b -> b
                    .vertex(-0.5f, -0.5f, 0f).vertex(0.5f, -0.5f, 0f).vertex(0f, 0.5f, 0f));
            IMesh pi = CometRenderer.createMesh(DrawMode.QUADS, perInstFmt, b ->
                    b.beginInstance().attribute("Dummy", VertexAttributeType.FLOAT, 0f, 0f, 0f));
            try {
                InstancedMesh im = new InstancedMesh(pv, pi, instFmt, 0, false, false);
                CometRenderer.setCurrentProgram(null);   // программа не требуется при instanceCount=0
                CometRenderer.drawInstanced(im, false);  // no-op
                assertNoGlError("drawInstanced instanceCount=0");
                im.close();
            } finally {
                closeMesh(pi);
                closeMesh(pv);
                closeInstancedFormat(instFmt);
                closeVertexFormat(perInstFmt);
            }
        });

        add("draw(null) throws NullPointerException", () -> {
            assertThrows(NullPointerException.class, () -> CometRenderer.draw(null, false), "draw(null)");
        });

        add("draw without current program throws NullPointerException", () -> {
            resetRendererState();
            IMesh mesh = CometRenderer.createMesh(DrawMode.TRIANGLES, VertexFormat.POSITION, b -> b
                    .vertex(0f, 0f, 0f).vertex(1f, 0f, 0f).vertex(0f, 1f, 0f));
            try {
                CometRenderer.setCurrentProgram(null);
                assertThrows(NullPointerException.class, () -> CometRenderer.draw(mesh, false),
                        "draw without current program");
            } finally {
                closeMesh(mesh);
            }
        });

        add("applyShaderColorUniform with null program is no-op", () -> {
            resetRendererState();
            CometRenderer.setCurrentProgram(null);
            CometRenderer.applyShaderColorUniform();  // no exception
            assertNoGlError("applyShaderColorUniform null program");
        });

        addLeakCheck();
    }
}
