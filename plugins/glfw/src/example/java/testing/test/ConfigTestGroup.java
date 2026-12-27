package testing.test;

import com.ferra13671.cometrenderer.Config;
import com.ferra13671.cometrenderer.utils.GLVersion;
import testing.TestGroup;

import static testing.TestRunner.*;

public final class ConfigTestGroup extends TestGroup {

    public ConfigTestGroup() {
        super("Config");

        add("Config.DEFAULT exists", () -> assertNotNull(Config.DEFAULT, "Config.DEFAULT"));

        add("allocatorPoolSize clamped to [1, 256]", () -> {
            assertEquals(1, Config.builder().allocatorPoolSize(0).build().getAllocatorPoolSize(), "clamp low");
            assertEquals(256, Config.builder().allocatorPoolSize(999).build().getAllocatorPoolSize(), "clamp high");
            assertEquals(32, Config.builder().allocatorPoolSize(32).build().getAllocatorPoolSize(), "normal");
        });

        add("defaultMeshAllocatorSize clamped to >= 0", () -> {
            assertEquals(0, Config.builder().defaultMeshAllocatorSize(-100).build().getDefaultMeshAllocatorSize(), "clamp negative");
            assertEquals(1234, Config.builder().defaultMeshAllocatorSize(1234).build().getDefaultMeshAllocatorSize(), "normal");
        });

        add("minimumOpenGLVersion below GL33 rejected", () -> {
            GLVersion lower = null;
            for (GLVersion v : GLVersion.values()) {
                if (v.id < GLVersion.GL33.id) { lower = v; break; }
            }
            if (lower == null) return;
            final GLVersion low = lower;
            assertThrows(Throwable.class,
                    () -> Config.builder().minimumOpenGLVersion(low).build(),
                    "expected exception for unsupported min GL version");
        });

        add("minimumOpenGLVersion GL33 accepted", () -> {
            Config c = Config.builder().minimumOpenGLVersion(GLVersion.GL33).build();
            assertEquals(GLVersion.GL33, c.getMinimumOpenGLVersion(), "min version");
        });

        addLeakCheck();
    }
}