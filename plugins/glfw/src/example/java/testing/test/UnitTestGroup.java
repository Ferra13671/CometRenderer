package testing.test;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.Config;
import com.ferra13671.cometrenderer.utils.GLVersion;
import com.ferra13671.cometrenderer.utils.Mesa3DVersion;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import com.ferra13671.cometrenderer.utils.tag.Tag;
import testing.TestGroup;

import static testing.TestRunner.*;

public final class UnitTestGroup extends TestGroup {

    public UnitTestGroup() {
        super("Unit (no GL)");

        add("Mesa3DVersion.fromString", () -> {
            assertEquals(Mesa3DVersion.NONE, Mesa3DVersion.fromString("4.6.0 NVIDIA 566.03", "NVIDIA Corporation"), "NVIDIA");
            assertEquals("25.0.0", Mesa3DVersion.fromString("4.5 (Core Profile) Mesa 25.0.0", "Mesa").version(), "Mesa");
            assertEquals("25.0.0", Mesa3DVersion.fromString("4.5 (Core Profile) Mesa 25.0.0", "Mesa/X.org").version(), "Mesa/X.org");
            assertEquals(Mesa3DVersion.NONE, Mesa3DVersion.fromString(null, null), "null input");
            assertEquals(Mesa3DVersion.NONE, Mesa3DVersion.fromString("1.0", "Intel"), "no Mesa anywhere");
        });

        add("GLVersion.fromString", () -> {
            assertEquals(GLVersion.GL46, GLVersion.fromString("4.6.0 NVIDIA 566.03"), "GL46");
            assertEquals(GLVersion.GL33, GLVersion.fromString("3.3.0"), "GL33");
            assertEquals(null, GLVersion.fromString("garbage"), "unknown → null");
        });

        add("Registry immutable enforces set/remove", () -> {
            Registry r = new Registry();
            Tag<String> t = new Tag<>("imm-test-tag");
            r.setImmutable(t, "v1");
            assertThrows(UnsupportedOperationException.class, () -> r.set(t, "v2"), "set on immutable");
            assertThrows(UnsupportedOperationException.class, () -> r.remove(t), "remove immutable");
            assertEquals("v1", r.get(t).orElseThrow(), "value unchanged");
        });

        add("CometRenderer.init repeated throws ISE", () -> {
            assertThrows(IllegalStateException.class, () -> CometRenderer.init(Config.DEFAULT), "repeated init");
        });
    }
}