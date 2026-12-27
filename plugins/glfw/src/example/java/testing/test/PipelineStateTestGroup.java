package testing.test;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.BufferTarget;
import com.ferra13671.cometrenderer.device.GLDevice;
import com.ferra13671.cometrenderer.device.state.PipelineStateManager;
import com.ferra13671.cometrenderer.device.state.UncachedPipelineStateManager;
import com.ferra13671.cometrenderer.glsl.GLProgram;
import com.ferra13671.cometrenderer.stencil.StencilOpAction;
import com.ferra13671.cometrenderer.utils.*;
import com.ferra13671.cometrenderer.utils.blend.DstFactor;
import com.ferra13671.cometrenderer.utils.blend.SrcFactor;
import org.lwjgl.opengl.*;
import testing.TestGroup;

import static testing.EngineTestSupport.*;
import static testing.TestRunner.*;

public final class PipelineStateTestGroup extends TestGroup {

    public PipelineStateTestGroup() {
        super("PipelineStateManager");

        addPsmTests("cached", false);
        addPsmTests("uncached", true);
        addPublicApiTest();

        addLeakCheck();
    }

    private void addPsmTests(String prefix, boolean uncached) {
        add(prefix + ": blend/depth/cull toggles", () -> {
            PipelineStateManager psm = freshPsm(uncached);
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

        add(prefix + ": blend func/equation/constants", () -> {
            PipelineStateManager psm = freshPsm(uncached);
            psm.setBlendFunc(SrcFactor.SRC_ALPHA, DstFactor.ONE_MINUS_SRC_ALPHA,
                    SrcFactor.ONE, DstFactor.ZERO);
            assertEquals(SrcFactor.SRC_ALPHA.glId, glGetInteger(GL14.GL_BLEND_SRC_RGB), "src rgb");
            assertEquals(DstFactor.ONE_MINUS_SRC_ALPHA.glId, glGetInteger(GL14.GL_BLEND_DST_RGB), "dst rgb");
            assertEquals(SrcFactor.ONE.glId, glGetInteger(GL14.GL_BLEND_SRC_ALPHA), "src alpha");
            assertEquals(DstFactor.ZERO.glId, glGetInteger(GL14.GL_BLEND_DST_ALPHA), "dst alpha");

            psm.setBlendEquation(BlendEquation.SUBTRACT, BlendEquation.ADD);
            assertEquals(BlendEquation.SUBTRACT.glId, glGetInteger(GL20.GL_BLEND_EQUATION_RGB), "eq RGB");
            assertEquals(BlendEquation.ADD.glId, glGetInteger(GL20.GL_BLEND_EQUATION_ALPHA), "eq Alpha");

            psm.setBlendConstants(0.1f, 0.2f, 0.3f, 0.4f);
            float[] bc = glGetFloatv(ARBImaging.GL_BLEND_COLOR, 4);
            assertEquals(0.1f, bc[0], 0.0001f, "r");
            assertEquals(0.2f, bc[1], 0.0001f, "g");
            assertEquals(0.3f, bc[2], 0.0001f, "b");
            assertEquals(0.4f, bc[3], 0.0001f, "a");
            assertNoGlError(prefix + " blend func/eq/const");
        });

        add(prefix + ": scissor and viewport", () -> {
            PipelineStateManager psm = freshPsm(uncached);
            psm.setScissor(true);
            psm.scissorBox(1, 2, 3, 4);
            assertTrue(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), "scissor enabled");
            int[] sb = glGetIntegerv(GL11.GL_SCISSOR_BOX, 4);
            assertEquals(1, sb[0], "x"); assertEquals(2, sb[1], "y");
            assertEquals(3, sb[2], "w"); assertEquals(4, sb[3], "h");
            psm.setScissor(false);
            assertFalse(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), "scissor disabled");

            psm.setViewport(1, 2, 3, 4);
            int[] vp = glGetIntegerv(GL11.GL_VIEWPORT, 4);
            assertEquals(1, vp[0], "vp x"); assertEquals(2, vp[1], "vp y");
            assertEquals(3, vp[2], "vp w"); assertEquals(4, vp[3], "vp h");
            assertNoGlError(prefix + " scissor/viewport");
        });

        add(prefix + ": stencil state", () -> {
            PipelineStateManager psm = freshPsm(uncached);
            psm.setStencil(true);
            assertTrue(GL11.glIsEnabled(GL11.GL_STENCIL_TEST), "stencil enabled");
            psm.setStencilMask(false);
            psm.setStencilMask(true);
            psm.setStencilFunc(CompareFunction.EQUAL, 2, 0xFF);
            assertEquals(GL11.GL_EQUAL, glGetInteger(GL11.GL_STENCIL_FUNC), "func");
            assertEquals(2, glGetInteger(GL11.GL_STENCIL_REF), "ref");
            assertEquals(0xFF, glGetInteger(GL11.GL_STENCIL_VALUE_MASK), "mask");
            psm.setStencilOp(StencilOpAction.ZERO, StencilOpAction.REPLACE, StencilOpAction.KEEP);
            assertEquals(GL11.GL_ZERO, glGetInteger(GL11.GL_STENCIL_FAIL), "fail");
            assertEquals(GL11.GL_REPLACE, glGetInteger(GL11.GL_STENCIL_PASS_DEPTH_FAIL), "pd fail");
            assertEquals(GL11.GL_KEEP, glGetInteger(GL11.GL_STENCIL_PASS_DEPTH_PASS), "pd pass");
            psm.setStencil(false);
            assertFalse(GL11.glIsEnabled(GL11.GL_STENCIL_TEST), "stencil disabled");
            assertNoGlError(prefix + " stencil");
        });

        add(prefix + ": program/framebuffer/VAO/buffer bindings", () -> {
            PipelineStateManager psm = freshPsm(uncached);
            GLDevice dev = CometRenderer.getDevice();
            GLProgram program = createSolidColorProgram(prefix + "_state_prog", 1f, 0f, 0f, 1f);
            int vao = dev.createVertexArray();
            int buf = dev.createBuffer();
            int ebuf = dev.createBuffer();
            int fb = dev.createFramebuffer();
            int fb2 = dev.createFramebuffer();
            try {
                psm.setProgram(program.getId());
                assertEquals(program.getId(), glGetInteger(GL20.GL_CURRENT_PROGRAM), "program");
                psm.bindVAO(vao);
                assertEquals(vao, glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING), "VAO");
                psm.bindBuffer(BufferTarget.ARRAY_BUFFER, buf);
                assertEquals(buf, glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING), "array buf");
                psm.bindBuffer(BufferTarget.ELEMENT_ARRAY_BUFFER, ebuf);
                assertEquals(ebuf, glGetInteger(GL15.GL_ELEMENT_ARRAY_BUFFER_BINDING), "element buf");
                psm.setFramebuffer(fb);
                assertEquals(fb, glGetInteger(GL30.GL_FRAMEBUFFER_BINDING), "fb");
                psm.setReadFramebuffer(fb2);
                assertEquals(fb2, glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING), "read fb");
                psm.setDrawFramebuffer(fb);
                assertEquals(fb, glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING), "draw fb");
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

        add(prefix + ": texture unit and bindings", () -> {
            PipelineStateManager psm = freshPsm(uncached);
            GLDevice dev = CometRenderer.getDevice();
            int tex = dev.createTexture();
            int sampler = dev.createSampler();
            try {
                psm.ensureTextureUnit(1);
                assertEquals(GL13.GL_TEXTURE1, glGetInteger(GL13.GL_ACTIVE_TEXTURE), "active unit");
                psm.bindTexture(1, tex);
                psm.ensureTextureUnit(1);
                assertEquals(tex, glGetInteger(GL11.GL_TEXTURE_BINDING_2D), "tex binding");
                psm.bindSampler(1, sampler);
                psm.ensureTextureUnit(1);
                assertEquals(sampler, glGetInteger(GL33.GL_SAMPLER_BINDING), "sampler binding");
                psm.ensureTextureUnit(0);
                assertNoGlError(prefix + " tex/sampler");
            } finally {
                dev.deleteSampler(sampler);
                dev.deleteTexture(tex);
            }
        });

        add("cached PSM getters reflect last set values", () -> {
            resetRendererState();
            GLDevice dev = CometRenderer.getDevice();
            PipelineStateManager psm = dev.getPipelineStateManager();

            int fb = dev.createFramebuffer();
            int sampler = dev.createSampler();
            try {
                psm.setColorMask(false, true, false, true);
                boolean[] cm = new boolean[4];
                psm.getColorMask(cm);
                assertFalse(cm[0], "cm.R"); assertTrue(cm[1], "cm.G");
                assertFalse(cm[2], "cm.B"); assertTrue(cm[3], "cm.A");

                psm.setDepthMask(false);
                assertFalse(psm.getDepthMask(), "depthMask");

                psm.setStencilMask(false);
                assertFalse(psm.getStencilMask(), "stencilMask");

                psm.setReadFramebuffer(fb);
                assertEquals(fb, psm.getReadFramebuffer(), "read fb");

                psm.setDrawFramebuffer(fb);
                assertEquals(fb, psm.getDrawFramebuffer(), "draw fb");

                psm.bindSampler(3, sampler);
                assertEquals(sampler, psm.getSampler(3), "sampler at index 3");
                assertNoGlError("PSM getters");
            } finally {
                dev.deleteFramebuffer(fb);
                dev.deleteSampler(sampler);
                psm.setColorMask(true, true, true, true);
                psm.setDepthMask(true);
                psm.setStencilMask(true);
            }
        });
    }

    private PipelineStateManager freshPsm(boolean uncached) {
        resetRendererState();
        if (uncached) {
            CometRenderer.getDevice().setPipelineStateManager(new UncachedPipelineStateManager());
        }
        return CometRenderer.getDevice().getPipelineStateManager();
    }

    private void addPublicApiTest() {
        add("public CometRenderer state API applies GL state", () -> {
            resetRendererState();

            CometRenderer.setDefaultBlend();
            assertTrue(GL11.glIsEnabled(GL11.GL_BLEND), "blend enabled");
            assertEquals(SrcFactor.SRC_ALPHA.glId, glGetInteger(GL14.GL_BLEND_SRC_RGB), "src rgb");
            assertEquals(DstFactor.ONE_MINUS_SRC_ALPHA.glId, glGetInteger(GL14.GL_BLEND_DST_RGB), "dst rgb");

            CometRenderer.setBlendEquation(BlendEquation.SUBTRACT);
            assertEquals(BlendEquation.SUBTRACT.glId, glGetInteger(GL20.GL_BLEND_EQUATION_RGB), "eq RGB");

            CometRenderer.setBlendConstants(0.25f, 0.5f, 0.75f, 1f);
            float[] bc = glGetFloatv(ARBImaging.GL_BLEND_COLOR, 4);
            assertEquals(0.25f, bc[0], 0.0001f, "r");
            assertEquals(0.5f, bc[1], 0.0001f, "g");
            assertEquals(0.75f, bc[2], 0.0001f, "b");
            assertEquals(1f, bc[3], 0.0001f, "a");

            CometRenderer.disableBlend();
            assertFalse(GL11.glIsEnabled(GL11.GL_BLEND), "blend disabled");

            CometRenderer.enableDepthTest();
            assertTrue(GL11.glIsEnabled(GL11.GL_DEPTH_TEST), "depth enabled");
            CometRenderer.setDepthFunc(CompareFunction.EQUAL);
            assertEquals(CompareFunction.EQUAL.glId, glGetInteger(GL11.GL_DEPTH_FUNC), "depth func");
            CometRenderer.disableDepthTest();

            CometRenderer.enableCullFace();
            assertTrue(GL11.glIsEnabled(GL11.GL_CULL_FACE), "cull enabled");
            CometRenderer.setCullFaceMode(Face.Front);
            assertEquals(GL11.GL_FRONT, glGetInteger(GL11.GL_CULL_FACE_MODE), "cull front");
            CometRenderer.setFrontFace(FrontFace.Clockwise);
            assertEquals(GL11.GL_CW, glGetInteger(GL11.GL_FRONT_FACE), "front CW");
            CometRenderer.setCullFaceMode(Face.Back);
            CometRenderer.setFrontFace(FrontFace.CounterClockwise);
            CometRenderer.disableCullFace();

            CometRenderer.setPolygonMode(PolygonMode.Line);
            assertEquals(GL11.GL_LINE, glGetInteger(GL11.GL_POLYGON_MODE), "polygon LINE");
            assertNoGlError("setPolygonMode LINE");

            CometRenderer.setPolygonMode(PolygonMode.Fill);
            assertEquals(GL11.GL_FILL, glGetInteger(GL11.GL_POLYGON_MODE), "polygon FILL");
            assertNoGlError("setPolygonMode FILL");

            CometRenderer.clearStencil(0);
            assertNoGlError("public state API");
            resetRendererState();
        });
    }
}