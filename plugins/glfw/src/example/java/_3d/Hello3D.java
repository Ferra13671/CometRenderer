package _3d;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.Config;
import com.ferra13671.cometrenderer.glsl.GLProgram;
import com.ferra13671.cometrenderer.plugins.glfw.*;
import com.ferra13671.cometrenderer.texture.GLTexture;
import com.ferra13671.cometrenderer.texture.loader.TextureLoader;
import lombok.experimental.UtilityClass;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL33;

import java.util.Arrays;

@UtilityClass
public class Hello3D {
    public GLTexture woodTexture;
    public GLTexture stoneTexture;

    public GLProgram positionProgram;
    public GLProgram defaultMaterialProgram;
    public GLProgram instancedMaterialProgram;
    public GLProgram defaultMaterialShadowProgram;
    public GLProgram instancedMaterialShadowProgram;

    public final float fov = 90;

    public final Camera camera = new Camera();
    public final MouseListener mouseListener = new MouseListener();
    public final TickTimer tickTimer = new TickTimer();

    private static final int WARMUP_FRAMES = 1200;
    private static final int SAMPLE_CAPACITY = 2048;
    private static final int QUERY_RING_SIZE = 4;

    private int totalFrames = 0;
    private int sampleCount = 0;
    private int windowFramesThisSecond = 0;
    private final long[] cpuSamplesNs = new long[SAMPLE_CAPACITY];
    private final long[] gpuSamplesNs = new long[SAMPLE_CAPACITY];
    private long lastReportTimeNs = System.nanoTime();

    private final int[] gpuQueryIds = new int[QUERY_RING_SIZE];
    private int queryWriteIndex = 0;
    private int queriesInFlight = 0;


    public void main(String[] args) {
        CometGLFW.init(
                WindowHints.DEFAULT,
                FullScreenSwitchCombination.F11
        );
        CometRenderer.init(Config.DEFAULT);

        createTextures();
        createPrograms();
        World.init();

        GL15.glGenQueries(gpuQueryIds);

        Window window = CometGLFW.getWindow();
        window.setTitle("Hello 3D Benchmark");
        window.setVisible(true);
        window.setCursorMode(CursorMode.Disabled);
        window.setSize(1200, 700);
        window.setMonitorCenterPosition();

        CometGLFW.setVSync(VsyncMode.Disabled);

        camera.setPosition(new Vector3f(0f, 100f, 0f));

        window.setMousePosCallback(mouseListener);
        window.setFramebufferSizeCallback((width, height) -> mouseListener.reset());

        System.out.println("Vendor: " + CometRenderer.getRegistry().get(CometTags.VENDOR));
        System.out.println("Warming up JIT & GPU (" + WARMUP_FRAMES + " frames)...");

        window.setLoopCallback(() -> {
            if (tickTimer.shouldTick()) {
                tickMovement(window);
                tickTimer.reset();
            }

            long completedGpuNs = 0;
            if (queriesInFlight == QUERY_RING_SIZE) {
                int oldestQuery = gpuQueryIds[queryWriteIndex];
                if (GL15.glGetQueryObjecti(oldestQuery, GL15.GL_QUERY_RESULT_AVAILABLE) == 1) {
                    completedGpuNs = GL33.glGetQueryObjectui64(oldestQuery, GL15.GL_QUERY_RESULT);
                    queriesInFlight--;
                }
            }

            boolean startedQuery = false;
            int currentQuery = gpuQueryIds[queryWriteIndex];
            if (queriesInFlight < QUERY_RING_SIZE) {
                GL15.glBeginQuery(GL33.GL_TIME_ELAPSED, currentQuery);
                startedQuery = true;
            }

            long cpuStartNs = System.nanoTime();
            World.render();
            long cpuElapsedNs = System.nanoTime() - cpuStartNs;

            if (startedQuery) {
                GL15.glEndQuery(GL33.GL_TIME_ELAPSED);
                queryWriteIndex = (queryWriteIndex + 1) % QUERY_RING_SIZE;
                queriesInFlight++;
            }

            totalFrames++;

            if (totalFrames == WARMUP_FRAMES) {
                System.gc();
                lastReportTimeNs = System.nanoTime();
                System.out.println("Benchmark started!");
                return;
            }

            if (totalFrames > WARMUP_FRAMES) {
                windowFramesThisSecond++;
                if (sampleCount < SAMPLE_CAPACITY) {
                    cpuSamplesNs[sampleCount] = cpuElapsedNs;
                    if (completedGpuNs > 0) {
                        gpuSamplesNs[sampleCount] = completedGpuNs;
                    }
                    sampleCount++;
                }

                long nowNs = System.nanoTime();
                long elapsedSinceReportNs = nowNs - lastReportTimeNs;
                if (elapsedSinceReportNs >= 1_000_000_000L && sampleCount > 0) {
                    printStats(elapsedSinceReportNs);
                    sampleCount = 0;
                    windowFramesThisSecond = 0;
                    lastReportTimeNs = nowNs;
                }
            }

        });

        window.loop();

        GL15.glDeleteQueries(gpuQueryIds);

    }

    private void printStats(long elapsedNs) {
        long[] cpuCopy = Arrays.copyOf(cpuSamplesNs, sampleCount);
        Arrays.sort(cpuCopy);
        double cpuMedianMs = cpuCopy[sampleCount / 2] / 1_000_000.0;
        double cpuP99Ms = cpuCopy[(int) (sampleCount * 0.99)] / 1_000_000.0;
        double libMaxFps = cpuMedianMs > 0 ? 1000.0 / cpuMedianMs : 0.0;

        long[] gpuValid = Arrays.stream(gpuSamplesNs, 0, sampleCount).filter(v -> v > 0).sorted().toArray();
        double gpuMedianMs = gpuValid.length > 0 ? gpuValid[gpuValid.length / 2] / 1_000_000.0 : 0.0;
        double gpuP99Ms = gpuValid.length > 0 ? gpuValid[(int) (gpuValid.length * 0.99)] / 1_000_000.0 : 0.0;
        double gpuMaxFps = gpuMedianMs > 0 ? 1000.0 / gpuMedianMs : 0.0;

        double actualWindowFps = windowFramesThisSecond / (elapsedNs / 1_000_000_000.0);

        System.out.printf(
                "Window FPS: %6.1f | Lib (CPU): %6.1f FPS (%.3f ms, P99: %.3f ms) | GPU: %6.1f FPS (%.3f ms, P99: %.3f ms)%n",
                actualWindowFps, libMaxFps, cpuMedianMs, cpuP99Ms, gpuMaxFps, gpuMedianMs, gpuP99Ms
        );
    }


    void tickMovement(Window window) {
        float xDelta = 0, yDelta = 0, zDelta = 0;

        xDelta += window.isPressedKey(GLFW.GLFW_KEY_W) ? 1 : 0;
        xDelta -= window.isPressedKey(GLFW.GLFW_KEY_S) ? 1 : 0;
        yDelta += window.isPressedKey(GLFW.GLFW_KEY_SPACE) ? 1 : 0;
        yDelta -= (window.isPressedKey(GLFW.GLFW_KEY_LEFT_SHIFT) || window.isPressedKey(GLFW.GLFW_KEY_RIGHT_SHIFT)) ? 1 : 0;
        zDelta += window.isPressedKey(GLFW.GLFW_KEY_D) ? 1 : 0;
        zDelta -= window.isPressedKey(GLFW.GLFW_KEY_A) ? 1 : 0;

        if (xDelta != 0 || yDelta != 0 || zDelta != 0) {
            Vector3f delta = camera.getLookVector(camera.getRotation().x(), 0).mul(xDelta).add(
                    camera.getLookVector(camera.getRotation().x() - 90f, 0).mul(zDelta)
            ).add(0, yDelta, 0).mul(1f / tickTimer.getTickDelay());
            camera.move(delta);
        }
    }

    public Matrix4f getProjectionMatrix(int width, int height) {
        return new Matrix4f().identity().setPerspective(
                (float) Math.toRadians(fov),
                (float) width / height,
                0.1f,
                1000.0f
        );
    }

    public Matrix4f getOrthoMatrix(int size) {
        return new Matrix4f().identity().setOrtho(-size, size, -size, size, 0.1f, 250);
    }

    void createTextures() {
        woodTexture = GLTexture.builder(TextureLoader.IN_JAR)
                .name("wood")
                .info("wood.png")
                .build();
        stoneTexture = GLTexture.builder(TextureLoader.IN_JAR)
                .name("stone")
                .info("stone.png")
                .build();
    }

    void createPrograms() {
        Shaders shaders = new Shaders();

        positionProgram = GLProgram.builder(CometRenderer.getColorSnippet())
                .name("position")
                .shader(shaders.positionVertex)
                .shader(shaders.positionFragment)
                .build();

        defaultMaterialProgram = GLProgram.builder(CometRenderer.getColorSnippet())
                .name("default_material")
                .shader(shaders.defaultMaterialVertex)
                .shader(shaders.defaultMaterialFragment)
                .build();

        instancedMaterialProgram = GLProgram.builder(CometRenderer.getColorSnippet())
                .name("instanced_material")
                .shader(shaders.instancedMaterialVertex)
                .shader(shaders.defaultMaterialFragment)
                .build();

        defaultMaterialShadowProgram = GLProgram.builder()
                .name("default_material_shadow")
                .shader(shaders.defaultMaterialShadowVertex)
                .shader(shaders.shadowTextureFragment)
                .build();

        instancedMaterialShadowProgram = GLProgram.builder()
                .name("instanced_material_shadow")
                .shader(shaders.instancedMaterialShadowVertex)
                .shader(shaders.shadowTextureFragment)
                .build();
    }
}
