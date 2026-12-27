package testing.test;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.utils.GLCapabilities;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import testing.TestGroup;

import static testing.TestRunner.*;

public final class BasicTestGroup extends TestGroup {

    public BasicTestGroup() {
        super("Basic / Registry");

        add("registry contains environment tags", () -> {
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

        add("config and globals are non-null", () -> {
            assertNotNull(CometRenderer.getConfig(), "config");
            assertNotNull(CometRenderer.getShaderColor(), "shaderColor");
            assertNotNull(CometRenderer.getScissorStack(), "scissorStack");
            assertNotNull(CometRenderer.getColorSnippet(), "colorSnippet");
            assertNotNull(CometRenderer.getDevice(), "device");
            assertNotNull(CometRenderer.getAllocatorPool(), "allocatorPool");
        });

        add("GL capabilities flags are queryable", () -> {
            GLCapabilities.supportsDirectStateAccess();
            GLCapabilities.supportsVertexAttributeBindings();
            GLCapabilities.supportsBufferStorage();
        });

        add("CometRenderer.init(null) throws NullPointerException", () -> {
            assertThrows(NullPointerException.class, () -> CometRenderer.init(null), "init(null)");
        });

        addLeakCheck();
    }
}