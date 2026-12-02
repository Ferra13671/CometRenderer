package com.ferra13671.cometrenderer;

import com.ferra13671.cometrenderer.exceptions.CometException;
import com.ferra13671.cometrenderer.exceptions.impl.*;
import com.ferra13671.cometrenderer.exceptions.impl.compile.CompileProgramException;
import com.ferra13671.cometrenderer.exceptions.impl.compile.CompileShaderException;
import com.ferra13671.cometrenderer.exceptions.impl.vertex.*;
import com.ferra13671.cometrenderer.glsl.shader.ShaderType;
import com.ferra13671.cometrenderer.utils.GLVersion;
import com.ferra13671.cometrenderer.vertex.attribute.VertexAttributeType;
import com.ferra13671.cometrenderer.vertex.format.VertexFormatType;
import lombok.experimental.UtilityClass;
import org.apiguardian.api.API;

@UtilityClass
@API(status = API.Status.INTERNAL, since = "3.0")
public class Exceptions {

    public CometException wrongBufferTarget(int givenTarget, int requiredTaget) {
        return new WrongGpuBufferTargetException(givenTarget, requiredTaget);
    }

    public CometException unsupportedOpenGLVersion(GLVersion currentVersion, GLVersion minimumVersion) {
        return new UnsupportedOpenGLVersionException(currentVersion, minimumVersion);
    }

    public CometException setUnsupportedOpenGLVersion(GLVersion currentVersion, GLVersion minimumVersion) {
        return new UnsupportedOpenGLVersionException(String.format("It is not possible to set the minimum OpenGL version to '%s', because the minimum required version is '%s'.", currentVersion.glVersion, minimumVersion.glVersion));
    }

    public CometException compileProgramFailed(String programName, String reason) {
        return new CompileProgramException(programName, reason);
    }

    public CometException compileShaderFailed(String shaderName, String reason, String source) {
        return new CompileShaderException(shaderName, reason, source);
    }

    public CometException badMeshStructure(String message) {
        return new MeshStructureException(message);
    }

    public CometException wrongVertexFormatType(VertexFormatType givenType, VertexFormatType requiredType) {
        return new WrongVertexFormatTypeException(givenType.name(), requiredType.name());
    }

    public CometException illegalBuilderArgument(String message) {
        return new IllegalBuilderArgumentException(message);
    }

    public CometException badVertexStructure(String missingAttributes) {
        return new VertexStructureException(missingAttributes);
    }

    public CometException illegalVertexAttributeStructure(VertexAttributeType<?> type, String reason) {
        return new IllegalVertexAttributeStructureException(type, reason);
    }

    public CometException noSuchVertexAttribute(String name) {
        return new NoSuchVertexAttributeException(name);
    }

    public CometException vertexFormatOverflow(int maxAttributes) {
        return new VertexFormatOverflowException(maxAttributes);
    }

    public CometException allocatorOverflow(long needSize, long maxAllocatorSize, long freeSize) {
        return new AllocatorOverflowException(needSize, maxAllocatorSize, freeSize);
    }

    public CometException loadGLSLContentFailed(Exception e) {
        return new LoadGLSLContentException(e);
    }

    public CometException noSuchUniform(String uniformName, String programName) {
        return new NoSuchUniformException(uniformName, programName);
    }

    public CometException unsupportedShader(ShaderType shaderType) {
        return new UnsupportedShaderException(shaderType);
    }

    public CometException unsupportedFramebufferConfiguration(String framebufferName, String description) {
        return new UnsupportedFramebufferException(framebufferName, description);
    }
}
