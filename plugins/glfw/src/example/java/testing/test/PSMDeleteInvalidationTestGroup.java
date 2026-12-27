package testing.test;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.BufferTarget;
import com.ferra13671.cometrenderer.device.GLDevice;
import com.ferra13671.cometrenderer.device.state.PipelineStateManager;
import com.ferra13671.cometrenderer.glsl.GLProgram;
import org.lwjgl.opengl.*;
import testing.TestGroup;

import static testing.EngineTestSupport.*;
import static testing.TestRunner.assertEquals;

public class PSMDeleteInvalidationTestGroup extends TestGroup {

    public PSMDeleteInvalidationTestGroup() {
        super("PipelineStateManager delete invalidation");

        add("buffer delete invalidates cached binding", () -> {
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

        add("texture delete invalidates cached binding", () -> {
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

        add("framebuffer delete invalidates cached binding", () -> {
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

        add("sampler delete invalidates cached binding", () -> {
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

        add("VAO delete invalidates cached binding", () -> {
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

        add("program delete invalidates cached current program", () -> {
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

        addLeakCheck();
    }
}
