package testing;

import testing.test.*;

import static testing.EngineTestSupport.*;

public final class EngineTestSuite {
    private EngineTestSuite() {}

    public static TestSystem create() {
        resetRendererState();
        warmupStaticVertexFormats();
        clearGlErrors();
        int[] globalBaseline = snapshotCounts();

        return new TestSystem("CometRenderer Engine Suite")
                .register(new BasicTestGroup())
                .register(new ConfigTestGroup())
                .register(new ExceptionsTestGroup())
                .register(new ShaderColorTestGroup())
                .register(new ScissorStackTestGroup())
                .register(new TextureTestGroup())
                .register(new BufferAndMeshTestGroup())
                .register(new ProgramAndShaderTestGroup())
                .register(new FramebufferTestGroup())
                .register(new ClearBehaviorTestGroup())
                .register(new PipelineStateTestGroup())
                .register(new PSMDeleteInvalidationTestGroup())
                .register(new DefaultPathsTestGroup())
                .register(new RenderingTestGroup())
                .register(new UnitTestGroup())
                .register(new FinalLeakCheckGroup(globalBaseline));
    }
}