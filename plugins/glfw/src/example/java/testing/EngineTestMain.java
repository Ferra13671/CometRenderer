package testing;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.Config;
import com.ferra13671.cometrenderer.plugins.glfw.*;
import com.ferra13671.cometrenderer.utils.Mesa3DVersion;

public final class EngineTestMain {
    public static final boolean VERBOSE = true;
    public static int TEST_FAILURES = 0;

    private EngineTestMain() {}

    public static void main(String[] args) {
        CometGLFW.init(
                WindowHints.builder().debugContext(true).build(),
                FullScreenSwitchCombination.F11
        );
        CometRenderer.init(Config.DEFAULT);

        Window window = CometGLFW.getWindow();
        window.setTitle("CometRenderer Engine Test Suite");
        window.setSize(800, 600);
        window.setVisible(false);

        CometGLFW.setVSync(VsyncMode.Disabled);

        System.out.printf(
                """
                Vendor: %s
                GPU:    %s
                GL:     %s
                Mesa3D: %s%n
                """,
                CometRenderer.getRegistry().get(CometTags.VENDOR).orElse(null),
                CometRenderer.getRegistry().get(CometTags.GPU).orElse(null),
                CometRenderer.getRegistry().get(CometTags.GL_VERSION).orElse(null),
                CometRenderer.getRegistry().get(CometTags.MESA_VERSION).map(m -> m == Mesa3DVersion.NONE ? null : m.version()).orElse(null)
        );

        window.setLoopCallback(() -> {
            TestSystem system = EngineTestSuite.create();
            int failed = system.runAll();
            TEST_FAILURES = failed;

            window.close();

            System.out.println();
            if (failed > 0)
                System.out.println("SUITE FINISHED WITH FAILURES: " + failed);
            else
                System.out.println("ALL TESTS PASSED");
            System.out.println("Total failures: " + TEST_FAILURES);
            if (TEST_FAILURES != 0)
                System.exit(1);
        });
        window.loop();
    }
}