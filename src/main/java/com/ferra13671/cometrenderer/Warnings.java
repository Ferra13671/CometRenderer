package com.ferra13671.cometrenderer;

import com.ferra13671.cometrenderer.glsl.shader.ShaderType;
import lombok.experimental.UtilityClass;
import org.apiguardian.api.API;

@UtilityClass
@API(status = API.Status.INTERNAL, since = "3.1")
public class Warnings {

    public void onDoubleShaderAddition(String newShader, ShaderType type, String oldShader) {
        CometRenderer.getLogger().error(String.format(
                "An attempt was made to add shader '%s' with type '%s', while shader '%s' with the same type had already been added. Overwriting prev shader.",
                newShader,
                type.name(),
                oldShader
        ));
    }

    public void onDoubleUniformAddition(String uniformName) {
        CometRenderer.getLogger().error(String.format(
                "An attempt was made to add a uniform named '%s' that already exists. Overwriting prev uniform.",
                uniformName
        ));
    }

    public void onDoubleCompilerExtensionAddition(String name) {
        CometRenderer.getLogger().error(String.format(
                "Found 2 compiler extensions named %s, overwriting prev compiler extension.",
                name
        ));
    }
}
