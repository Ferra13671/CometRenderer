package testing.test;

import com.ferra13671.cometrenderer.Exceptions;
import com.ferra13671.cometrenderer.exceptions.CometException;
import com.ferra13671.cometrenderer.glsl.shader.ShaderType;
import com.ferra13671.cometrenderer.utils.GLVersion;
import com.ferra13671.cometrenderer.vertex.attribute.VertexAttributeType;
import com.ferra13671.cometrenderer.vertex.format.VertexFormatType;
import org.lwjgl.opengl.GL15;
import testing.TestGroup;

import static testing.TestRunner.assertFalse;
import static testing.TestRunner.assertNotNull;

public class ExceptionsTestGroup extends TestGroup {

    public ExceptionsTestGroup() {
        super("Exceptions factory");

        add("factory methods return CometException with non-empty message", () -> {
            assertException(Exceptions.wrongBufferTarget(GL15.GL_ARRAY_BUFFER, GL15.GL_ELEMENT_ARRAY_BUFFER), "wrongBufferTarget");
            assertException(Exceptions.unsupportedOpenGLVersion(GLVersion.GL33, GLVersion.GL33), "unsupportedOpenGLVersion");
            assertException(Exceptions.setUnsupportedOpenGLVersion(GLVersion.GL33, GLVersion.GL33), "setUnsupportedOpenGLVersion");
            assertException(Exceptions.compileProgramFailed("p", "reason"), "compileProgramFailed");
            assertException(Exceptions.compileShaderFailed("s", "reason", "src"), "compileShaderFailed");
            assertException(Exceptions.badMeshStructure("msg"), "badMeshStructure");
            assertException(Exceptions.wrongVertexFormatType(VertexFormatType.PerVertex, VertexFormatType.PerInstance), "wrongVertexFormatType");
            assertException(Exceptions.illegalBuilderArgument("msg"), "illegalBuilderArgument");
            assertException(Exceptions.badVertexStructure("Color"), "badVertexStructure");
            assertException(Exceptions.illegalVertexAttributeStructure(VertexAttributeType.FLOAT, "reason"), "illegalVertexAttributeStructure");
            assertException(Exceptions.noSuchVertexAttribute("attr"), "noSuchVertexAttribute");
            assertException(Exceptions.vertexFormatOverflow(16), "vertexFormatOverflow");
            assertException(Exceptions.allocatorOverflow(10L, 5L, 1L), "allocatorOverflow");
            assertException(Exceptions.loadGLSLContentFailed(new RuntimeException("cause")), "loadGLSLContentFailed");
            assertException(Exceptions.noSuchUniform("u", "p"), "noSuchUniform");
            assertException(Exceptions.unsupportedShader(ShaderType.Vertex), "unsupportedShader");
            assertException(Exceptions.unsupportedFramebufferConfiguration("fb", "desc"), "unsupportedFramebufferConfiguration");
        });

        addLeakCheck();
    }

    private static void assertException(CometException e, String label) {
        assertNotNull(e, label + " exception");
        assertNotNull(e.getMessage(), label + " message");
        assertFalse(e.getMessage().isEmpty(), label + " message non-empty");
    }
}
