package testing.test;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.BufferTarget;
import com.ferra13671.cometrenderer.buffer.BufferUsage;
import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferImpl;
import com.ferra13671.cometrenderer.device.GLDevice;
import com.ferra13671.cometrenderer.device.directstate.DefaultDirectStateManager;
import com.ferra13671.cometrenderer.device.directstate.DirectStateManager;
import com.ferra13671.cometrenderer.device.state.PipelineStateManager;
import com.ferra13671.cometrenderer.device.vertexformat.DefaultVertexFormatManager;
import com.ferra13671.cometrenderer.glsl.GLProgram;
import com.ferra13671.cometrenderer.plugins.glfw.CometGLFW;
import com.ferra13671.cometrenderer.texture.GLTexture;
import com.ferra13671.cometrenderer.utils.GLCapabilities;
import com.ferra13671.cometrenderer.vertex.attribute.VertexAttributeType;
import com.ferra13671.cometrenderer.vertex.format.VertexFormat;
import com.ferra13671.cometrenderer.vertex.format.VertexFormatType;
import com.ferra13671.cometrenderer.vertex.format.instanced.InstancedVertexFormat;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.system.MemoryUtil;
import testing.TestGroup;

import java.awt.*;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.Arrays;

import static testing.EngineTestSupport.*;
import static testing.TestRunner.assertEquals;
import static testing.TestRunner.assertTrue;

public class DefaultPathsTestGroup extends TestGroup {

    public DefaultPathsTestGroup() {
        super("Default managers");

        add("DefaultDirectStateManager create/delete resources", () -> {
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

        add("DefaultDSM attachFramebufferTexture preserves framebuffer binding", () -> {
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

        add("DefaultDSM blitFramebuffer works and keeps target bound", () -> {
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

        add("DefaultDSM buffer and texture operations", () -> {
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

        add("DefaultDSM vertex attribute ARB functions", () -> {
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

        add("DefaultVertexFormatManager non-instanced draw", () -> {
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

        add("DefaultVertexFormatManager instanced draw", () -> {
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

        addLeakCheck();
    }

    @Override
    public void beforeGroup() throws Throwable {
        resetRendererState();
        super.beforeGroup();
    }
}
