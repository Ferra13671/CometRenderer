package com.ferra13671.cometrenderer.glsl.shader;

import com.ferra13671.cometrenderer.glsl.GLSLLoader;
import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.glsl.compiler.CometCompiler;
import com.ferra13671.cometrenderer.glsl.GLProgram;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import lombok.Getter;
import org.apiguardian.api.API;

import java.io.Closeable;

/**
 * Часть программы, исполняемая на GPU, которая отвечает за часть графической обработки программой: обработка вершин, растеризация, вычисление цвета пикселя и другие этапы рендеринга.
 *
 * @see <a href="https://wikis.khronos.org/opengl/Shader">OpenGL shader wiki</a>
 * @see GLProgram
 * @see ShaderType
 * @see CometCompiler
 */
@API(status = API.Status.MAINTAINED, since = "2.7")
@Getter
public final class GLShader implements Closeable {
    private final String name;
    private final int id;
    private final ShaderType shaderType;
    private final Registry registry;

    private boolean closed = false;

    public GLShader(String name, int id, ShaderType shaderType, Registry registry) {
        this.name = name;
        this.id = id;
        this.shaderType = shaderType;
        this.registry = registry;
    }

    public int getId() {
        if (this.closed)
            throw new IllegalStateException(String.format("Shader[%s] is closed.", this.name));

        return id;
    }

    @API(status = API.Status.MAINTAINED, since = "3.0")
    @Override
    public void close() {
        if (!this.closed) {
            this.closed = true;

            CometRenderer.getDevice().deleteShader(this.id);
        }
    }

    @API(status = API.Status.DEPRECATED, since = "3.1")
    @Deprecated(forRemoval = true)
    public static <T> GLShaderBuilder builder(GLSLLoader<T> loader) {
        return new GLShaderBuilder(loader);
    }

    @API(status = API.Status.MAINTAINED, since = "3.1")
    public static GLShaderBuilder builder() {
        return new GLShaderBuilder(null);
    }
}
