package _3d;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferImpl;
import com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferInfo;
import com.ferra13671.cometrenderer.glsl.GLProgram;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.plugins.glfw.CometGLFW;
import com.ferra13671.cometrenderer.texture.GLTexture;
import com.ferra13671.cometrenderer.texture.TextureFiltering;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.attribute.VertexAttributeType;
import com.ferra13671.cometrenderer.vertex.format.VertexFormat;
import com.ferra13671.cometrenderer.vertex.format.VertexFormatType;
import com.ferra13671.cometrenderer.vertex.format.instanced.InstancedVertexFormat;
import com.ferra13671.cometrenderer.vertex.mesh.InstancedMesh;
import lombok.experimental.UtilityClass;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL40;

@UtilityClass
public class World {

    private final VertexFormat POSITION_COLOR_TEXTURE_NORMAL = VertexFormat.POSITION_COLOR_TEXTURE.toBuilder()
            .attribute("Normal", VertexAttributeType.VECTOR_3_FLOAT, 1)
            .build();

    public FramebufferImpl shadowFramebuffer;

    public final float ambientLight = 0.2f;
    public final Vector3f sunVector = new Vector3f(-0.5f, -1f, -0.5f);
    public final float shadowOrthoSize = 80f;
    public final float compress = 10f;

    private static final int GRID_HALF_SIZE = 100;
    private static final int STEP = 2;
    private static final Matrix4f[] STONE_TRANSFORMS;
    private static final Matrix4f[] WOOD_TRANSFORMS;

    static {
        int perAxis = (GRID_HALF_SIZE * 2) / STEP;
        int total = perAxis * perAxis;
        STONE_TRANSFORMS = new Matrix4f[total / 2];
        WOOD_TRANSFORMS = new Matrix4f[total - STONE_TRANSFORMS.length];

        int sIdx = 0;
        int wIdx = 0;
        int counter = 0;
        for (int x = -GRID_HALF_SIZE; x < GRID_HALF_SIZE; x += STEP) {
            for (int z = -GRID_HALF_SIZE; z < GRID_HALF_SIZE; z += STEP) {
                float y = 0.3f + (float) Math.sin(x * 0.1) * (float) Math.cos(z * 0.1) * 2.0f;
                Matrix4f mat = new Matrix4f().translate(x, y, z);
                if ((counter++ & 1) == 0) {
                    STONE_TRANSFORMS[sIdx++] = mat;
                } else {
                    WOOD_TRANSFORMS[wIdx++] = mat;
                }
            }
        }
    }

    private final Vector3f[] cubeVertices = new Vector3f[]{
            new Vector3f(1f, 1f, 1f), new Vector3f(1f, 1f, -1f), new Vector3f(-1f, 1f, -1f), new Vector3f(-1f, 1f, 1f),
            new Vector3f(1f, 1f, -1f), new Vector3f(1f, -1f, -1f), new Vector3f(-1f, -1f, -1f), new Vector3f(-1f, 1f, -1f),
            new Vector3f(-1f, 1f, -1f), new Vector3f(-1f, -1f, -1f), new Vector3f(-1f, -1f, 1f), new Vector3f(-1f, 1f, 1f),
            new Vector3f(-1f, 1f, 1f), new Vector3f(-1f, -1f, 1f), new Vector3f(1f, -1f, 1f), new Vector3f(1f, 1f, 1f),
            new Vector3f(1f, 1f, 1f), new Vector3f(1f, -1f, 1f), new Vector3f(1f, -1f, -1f), new Vector3f(1f, 1f, -1f),
            new Vector3f(-1f, -1f, 1f), new Vector3f(-1f, -1f, -1f), new Vector3f(1f, -1f, -1f), new Vector3f(1f, -1f, 1f),
    };

    private final Vector3f[] cubeNormals = new Vector3f[]{
            new Vector3f(0.1f, 1f, 0.1f), new Vector3f(0.1f, 1f, -0.1f), new Vector3f(-0.1f, 1f, -0.1f), new Vector3f(-0.1f, 1f, 0.1f),
            new Vector3f(0.1f, 0.1f, -1f), new Vector3f(0.1f, -0.1f, -1f), new Vector3f(-0.1f, -0.1f, -1f), new Vector3f(-0.1f, 0.1f, -1f),
            new Vector3f(-1f, 0.1f, -0.1f), new Vector3f(-1f, -0.1f, -0.1f), new Vector3f(-1f, -0.1f, 0.1f), new Vector3f(-1f, 0.1f, 0.1f),
            new Vector3f(-0.1f, 0.1f, 1f), new Vector3f(-0.1f, -0.1f, 1f), new Vector3f(0.1f, -0.1f, 1f), new Vector3f(0.1f, 0.1f, 1f),
            new Vector3f(1f, 0.1f, 0.1f), new Vector3f(1f, -0.1f, 0.1f), new Vector3f(1f, -0.1f, -0.1f), new Vector3f(1f, 0.1f, 0.1f),
            new Vector3f(-0.1f, -1f, 0.1f), new Vector3f(-0.1f, -1f, -0.1f), new Vector3f(0.1f, -1f, -0.1f), new Vector3f(0.1f, -1f, 0.1f),
    };

    private final Vector2f[] quadUV = new Vector2f[]{
            new Vector2f(1, 0), new Vector2f(0, 0), new Vector2f(0, 1), new Vector2f(1, 1)
    };

    private final VertexFormat perInstanceFormat = VertexFormat.builder(VertexFormatType.PerInstance)
            .attribute("Model Transform", VertexAttributeType.MATRIX_4_FLOAT, 1)
            .build();

    private final InstancedVertexFormat instancedFormat = new InstancedVertexFormat(
            POSITION_COLOR_TEXTURE_NORMAL,
            perInstanceFormat
    );

    public void init() {
        shadowFramebuffer = new FramebufferImpl(FramebufferInfo.builder()
                .name("Shadow Map")
                .width(4096)
                .height(4096)
                .useColor(false)
                .useStencil(false)
                .build()
        );
        GLTexture texture = shadowFramebuffer.getDepthAndStencilTexture();
        texture.setFiltering(TextureFiltering.SMOOTH);
        CometRenderer.getDevice().getDirectStateManager().textureParameterInt(texture, GL40.GL_TEXTURE_COMPARE_MODE, GL40.GL_COMPARE_REF_TO_TEXTURE);
        CometRenderer.getDevice().getDirectStateManager().textureParameterInt(texture, GL40.GL_TEXTURE_COMPARE_FUNC, GL40.GL_LEQUAL);
    }

    public void render() {
        shadowFramebuffer.clearAll();
        CometRenderer.enableDepthTest();

        Matrix4f projectionMatrix = Hello3D.getProjectionMatrix(
                CometGLFW.getWindow().getFramebufferWidth(),
                CometGLFW.getWindow().getFramebufferHeight()
        );
        Matrix4f orthoMatrix = Hello3D.getOrthoMatrix((int) shadowOrthoSize);
        Matrix4f cameraViewMatrix = Hello3D.camera.getViewMatrix();
        Matrix4f sunViewMatrix = new Matrix4f().setLookAt(
                new Vector3f(Hello3D.camera.getPosition()).add(new Vector3f(sunVector).negate().mul(100)),
                new Vector3f(Hello3D.camera.getPosition()),
                new Vector3f(0f, 1f, 0f)
        );
        Matrix4f lightSpaceMatrix = new Matrix4f(orthoMatrix).mul(sunViewMatrix);

        shadowFramebuffer.bind(true);
        drawCubesBatch(Hello3D.instancedMaterialShadowProgram, Hello3D.stoneTexture, STONE_TRANSFORMS, projectionMatrix, cameraViewMatrix, lightSpaceMatrix);
        drawCubesBatch(Hello3D.instancedMaterialShadowProgram, Hello3D.woodTexture, WOOD_TRANSFORMS, projectionMatrix, cameraViewMatrix, lightSpaceMatrix);

        CometGLFW.getWindow().getFramebuffer().bind(true);
        CometRenderer.enableCullFace();

        drawSun(projectionMatrix, cameraViewMatrix);
        drawFloor(Hello3D.defaultMaterialProgram, projectionMatrix, cameraViewMatrix, lightSpaceMatrix);
        drawCubesBatch(Hello3D.instancedMaterialProgram, Hello3D.stoneTexture, STONE_TRANSFORMS, projectionMatrix, cameraViewMatrix, lightSpaceMatrix);
        drawCubesBatch(Hello3D.instancedMaterialProgram, Hello3D.woodTexture, WOOD_TRANSFORMS, projectionMatrix, cameraViewMatrix, lightSpaceMatrix);
    }

    void drawSun(Matrix4f projectionMatrix, Matrix4f viewMatrix) {
        Vector3f sunPosition = new Vector3f(sunVector).negate().mul(100);

        CometRenderer.setCurrentProgram(Hello3D.positionProgram);
        CometRenderer.applyShaderColorUniform();
        CometRenderer.getCurrentProgram().getUniform("projection", UniformType.MATRIX4).set(projectionMatrix);
        CometRenderer.getCurrentProgram().getUniform("view", UniformType.MATRIX4).set(viewMatrix);

        CometRenderer.draw(CometRenderer.createMesh(DrawMode.QUADS, VertexFormat.POSITION, builder -> {
            for (Vector3f cubeVertex : cubeVertices) {
                builder.vertex(
                        sunPosition.x() + cubeVertex.x() * 5f,
                        sunPosition.y() + cubeVertex.y() * 5f,
                        sunPosition.z() + cubeVertex.z() * 5f
                );
            }
        }));
    }

    void drawFloor(GLProgram program, Matrix4f projectionMatrix, Matrix4f viewMatrix, Matrix4f lightSpaceMatrix) {
        CometRenderer.setCurrentProgram(program);
        CometRenderer.applyShaderColorUniform();
        program.consumeIfUniformPresent("u_Texture", UniformType.SAMPLER, u -> u.setTexture(Hello3D.woodTexture));
        program.consumeIfUniformPresent("projection", UniformType.MATRIX4, u -> u.set(projectionMatrix));
        program.consumeIfUniformPresent("view", UniformType.MATRIX4, u -> u.set(viewMatrix));
        program.consumeIfUniformPresent("ambientLight", UniformType.FLOAT, u -> u.set(ambientLight));
        program.consumeIfUniformPresent("sunVector", UniformType.VEC3, u -> u.set(sunVector));
        program.consumeIfUniformPresent("lightSpaceMatrix", UniformType.MATRIX4, u -> u.set(lightSpaceMatrix));
        program.consumeIfUniformPresent("shadowMap", UniformType.SAMPLER, u -> u.setTexture(shadowFramebuffer.getDepthAndStencilTextureId()));
        program.consumeIfUniformPresent("compression", UniformType.FLOAT, u -> u.set(compress));

        CometRenderer.draw(CometRenderer.createMesh(DrawMode.QUADS, POSITION_COLOR_TEXTURE_NORMAL, builder ->
                builder
                        .vertex(150, 0, -150)
                        .attribute("Color", VertexAttributeType.FLOAT, 1f, 1f, 1f, 1f)
                        .attribute("Texture", VertexAttributeType.FLOAT, 150f, 0f)
                        .attribute("Normal", VertexAttributeType.FLOAT, 0f, 1f, 0f)
                        .vertex(-150, 0, -150)
                        .attribute("Color", VertexAttributeType.FLOAT, 1f, 1f, 1f, 1f)
                        .attribute("Texture", VertexAttributeType.FLOAT, 0f, 0f)
                        .attribute("Normal", VertexAttributeType.FLOAT, 0f, 1f, 0f)
                        .vertex(-150, 0, 150)
                        .attribute("Color", VertexAttributeType.FLOAT, 1f, 1f, 1f, 1f)
                        .attribute("Texture", VertexAttributeType.FLOAT, 0f, 150f)
                        .attribute("Normal", VertexAttributeType.FLOAT, 0f, 1f, 0f)
                        .vertex(150, 0, 150)
                        .attribute("Color", VertexAttributeType.FLOAT, 1f, 1f, 1f, 1f)
                        .attribute("Texture", VertexAttributeType.FLOAT, 150f, 150f)
                        .attribute("Normal", VertexAttributeType.FLOAT, 0f, 1f, 0f)
        ));
    }

    void drawCubesBatch(GLProgram program, GLTexture texture, Matrix4f[] transforms, Matrix4f projectionMatrix, Matrix4f viewMatrix, Matrix4f lightSpaceMatrix) {
        CometRenderer.setCurrentProgram(program);
        CometRenderer.applyShaderColorUniform();
        program.consumeIfUniformPresent("projection", UniformType.MATRIX4, u -> u.set(projectionMatrix));
        program.consumeIfUniformPresent("view", UniformType.MATRIX4, u -> u.set(viewMatrix));
        program.consumeIfUniformPresent("ambientLight", UniformType.FLOAT, u -> u.set(ambientLight));
        program.consumeIfUniformPresent("sunVector", UniformType.VEC3, u -> u.set(sunVector));
        program.consumeIfUniformPresent("lightSpaceMatrix", UniformType.MATRIX4, u -> u.set(lightSpaceMatrix));
        program.consumeIfUniformPresent("shadowMap", UniformType.SAMPLER, u -> u.setTexture(shadowFramebuffer.getDepthAndStencilTextureId()));
        program.consumeIfUniformPresent("u_Texture", UniformType.SAMPLER, u -> u.setTexture(texture));
        program.consumeIfUniformPresent("compression", UniformType.FLOAT, u -> u.set(compress));

        CometRenderer.drawInstanced(new InstancedMesh(
                CometRenderer.createMesh(DrawMode.QUADS, POSITION_COLOR_TEXTURE_NORMAL, builder -> {
                    for (int i = 0; i < cubeVertices.length; i++) {
                        Vector3f v = cubeVertices[i];
                        builder
                                .vertex(v.x() * 0.3f, v.y() * 0.3f, v.z() * 0.3f)
                                .attribute("Color", VertexAttributeType.FLOAT, 1f, 1f, 1f, 1f)
                                .attribute("Texture", VertexAttributeType.VECTOR_2_FLOAT, quadUV[i % 4])
                                .attribute("Normal", VertexAttributeType.VECTOR_3_FLOAT, cubeNormals[i]);
                    }
                }),
                CometRenderer.createMesh(DrawMode.QUADS, perInstanceFormat, builder -> {
                    for (Matrix4f transform : transforms) {
                        builder
                                .beginInstance()
                                .attribute("Model Transform", VertexAttributeType.MATRIX_4_FLOAT, transform);
                    }
                }),
                instancedFormat,
                transforms.length
        ));
    }
}
