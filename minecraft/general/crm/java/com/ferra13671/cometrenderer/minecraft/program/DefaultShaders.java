package com.ferra13671.cometrenderer.minecraft.program;

import com.ferra13671.cometrenderer.glsl.GLSLLoader;
import com.ferra13671.cometrenderer.glsl.shader.GLShader;
import com.ferra13671.cometrenderer.glsl.shader.ShaderType;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import lombok.experimental.UtilityClass;
import org.apiguardian.api.API;

@API(status = API.Status.MAINTAINED, since = "2.7")
@UtilityClass
public class DefaultShaders {
    public final GLShader POSITION_VERTEX = GLShader.builder()
            .info(
                    "shader.position.vertex",
                    GLSLLoader.IN_JAR,
                    "assets/crm/shaders/position.vert",
                    ShaderType.Vertex
            )
            .build();

    public final GLShader POSITION_FRAGMENT = GLShader.builder()
            .info(
                    "shader.position.fragment",
                    GLSLLoader.IN_JAR,
                    "assets/crm/shaders/position.frag",
                    ShaderType.Fragment
            )
            .build();

    public final GLShader POSITION_COLOR_VERTEX = GLShader.builder()
            .info(
                    "shader.position-color.vertex",
                    GLSLLoader.IN_JAR,
                    "assets/crm/shaders/position-color.vert",
                    ShaderType.Vertex
            )
            .build();

    public final GLShader POSITION_COLOR_FRAGMENT = GLShader.builder()
            .info(
                    "shader.position-color.fragment",
                    GLSLLoader.IN_JAR,
                    "assets/crm/shaders/position-color.frag",
                    ShaderType.Fragment
            )
            .build();

    public final GLShader POSITION_TEXTURE_VERTEX = GLShader.builder()
            .info(
                    "shader.position-texture.vertex",
                    GLSLLoader.IN_JAR,
                    "assets/crm/shaders/position-texture.vert",
                    ShaderType.Vertex
            )
            .build();

    public final GLShader POSITION_TEXTURE_FRAGMENT = GLShader.builder()
            .info(
                    "shader.position-texture.fragment",
                    GLSLLoader.IN_JAR,
                    "assets/crm/shaders/position-texture.frag",
                    ShaderType.Fragment
            )
            .sampler("u_Texture")
            .build();

    public final GLShader POSITION_TEXTURE_COLOR_VERTEX = GLShader.builder()
            .info(
                    "shader.position-texture-color.vertex",
                    GLSLLoader.IN_JAR,
                    "assets/crm/shaders/position-texture-color.vert",
                    ShaderType.Vertex
            )
            .build();

    public final GLShader POSITION_TEXTURE_COLOR_FRAGMENT = GLShader.builder()
            .info(
                    "shader.position-texture-color.fragment",
                    GLSLLoader.IN_JAR,
                    "assets/crm/shaders/position-texture-color.frag",
                    ShaderType.Fragment
            )
            .sampler("u_Texture")
            .build();

    public final GLShader ROUNDED_RECT_VERTEX = GLShader.builder()
            .info(
                    "shader.rounded-rect.vertex",
                    GLSLLoader.IN_JAR,
                    "assets/crm/shaders/rounded-rect.vert",
                    ShaderType.Vertex
            )
            .build();

    public final GLShader ROUNDED_RECT_FRAGMENT = GLShader.builder()
            .info(
                    "shader.rounded-rect.fragment",
                    GLSLLoader.IN_JAR,
                    "assets/crm/shaders/rounded-rect.frag",
                    ShaderType.Fragment
            )
            .build();

    public final GLShader ROUNDED_TEXTURE_VERTEX = GLShader.builder()
            .info(
                    "shader.rounded-texture.vertex",
                    GLSLLoader.IN_JAR,
                    "assets/crm/shaders/rounded-texture.vert",
                    ShaderType.Vertex
            )
            .build();

    public final GLShader ROUNDED_TEXTURE_FRAGMENT = GLShader.builder()
            .info(
                    "shader.rounded-texture.fragment",
                    GLSLLoader.IN_JAR,
                    "assets/crm/shaders/rounded-texture.frag",
                    ShaderType.Fragment
            )
            .sampler("u_Texture")
            .build();

    public final GLShader BLUR_FRAME_FRAGMENT = GLShader.builder()
            .info(
                    "shader.blur-frame.fragment",
                    GLSLLoader.IN_JAR,
                    "assets/crm/shaders/blur-frame.frag",
                    ShaderType.Fragment
            )
            .sampler("u_Texture")
            .uniform("weights", UniformType.FLOAT_ARRAY)
            .uniform("offsets", UniformType.VEC2)
            .uniform("radius", UniformType.INT)
            .uniform("texelSize", UniformType.VEC2)
            .build();

    public final GLShader ROUNDED_BLUR_VERTEX = GLShader.builder()
            .info(
                    "shader.rounded-blur.vertex",
                    GLSLLoader.IN_JAR,
                    "assets/crm/shaders/rounded-blur.vert",
                    ShaderType.Vertex
            )
            .build();

    public final GLShader ROUNDED_BLUR_FRAGMENT = GLShader.builder()
            .info(
                    "shader.rounded-blur.fragment",
                    GLSLLoader.IN_JAR,
                    "assets/crm/shaders/rounded-blur.frag",
                    ShaderType.Fragment
            )
            .sampler("u_Texture")
            .build();

    public final GLShader BLIT_FRAGMENT = GLShader.builder()
            .info(
                    "shader.blit.fragment",
                    GLSLLoader.IN_JAR,
                    "assets/crm/shaders/blit.frag",
                    ShaderType.Fragment
            )
            .sampler("u_Texture")
            .build();

    public final GLShader LIQUID_GLASS_FRAGMENT = GLShader.builder()
            .info(
                    "shader.liquid-glass.fragment",
                    GLSLLoader.IN_JAR,
                    "assets/crm/shaders/liquid-glass.frag",
                    ShaderType.Fragment
            )
            .sampler("u_Texture")
            .uniform("texelFetch", UniformType.VEC2)
            .build();
}
