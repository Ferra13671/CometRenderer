package testing;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.Config;
import com.ferra13671.cometrenderer.plugins.glfw.*;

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

        System.out.println("Vendor: " + CometRenderer.getRegistry().get(CometTags.VENDOR));
        System.out.println("GPU:    " + CometRenderer.getRegistry().get(CometTags.GPU));
        System.out.println("GL:     " + CometRenderer.getRegistry().get(CometTags.GL_VERSION));
        System.out.println();

        window.setLoopCallback(() -> {
            EngineTestSuite.runAll();
            window.close();

            System.out.println();
            System.out.println("Total failures: " + TEST_FAILURES);
            if (TEST_FAILURES != 0)
                System.exit(1);
        });
        window.loop();
    }
}