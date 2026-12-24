package com.ferra13671.cometrenderer.plugins.glfw;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.plugins.glfw.key.KeyHandlerImpl;
import com.ferra13671.cometrenderer.utils.GLVersion;
import lombok.Getter;
import lombok.experimental.UtilityClass;
import org.apiguardian.api.API;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryUtil;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import static org.lwjgl.glfw.GLFW.*;

@API(status = API.Status.STABLE, since = "3.0")
@UtilityClass
public class CometGLFW {
    @Getter
    private static GLVersion maxSupportedOpenGL = null;

    @Getter
    private Window window;

    public void init(WindowHints windowHints, FullScreenSwitchCombination fullScreenSwitchCombination) {
        //CometRenderer doesn't support context swap
        if (CometRenderer.getRegistry().contains(CometTags.INITIALIZED))
            throw new IllegalStateException("CometGLFW initialization must be called before CometRenderer initialization.");

        if (!glfwInit())
            throw new IllegalStateException("Failed to initialize GLFW.");

        maxSupportedOpenGL = findMaxSupportedOpenGLVersion();

        window = new WindowImpl(windowHints, new KeyHandlerImpl(), new KeyHandlerImpl(), fullScreenSwitchCombination, true);

        glfwMakeContextCurrent(getWindow().getId());
        GL.createCapabilities();
        setVSync(VsyncMode.Disabled);
    }

    public void setVSync(VsyncMode mode) {
        if (mode == VsyncMode.Adaptive && !isSupportedAdaptiveVsync())
            mode = VsyncMode.Enabled;

        glfwSwapInterval(mode.id);
    }

    //TODO glfwTerminate()
    public void close() {
        if (window == null)
            throw new IllegalStateException("CometGLFW is already closed.");

        window.close();
        window = null;
    }

    GLVersion findMaxSupportedOpenGLVersion() {
        GLFWErrorCallback prevCallback = glfwSetErrorCallback(null);

        try {
            glfwDefaultWindowHints();
            glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
            glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
            glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);

            List<GLVersion> versions = Arrays.stream(GLVersion.values()).sorted(Comparator.comparingInt((GLVersion v) -> v.id).reversed()).toList();
            for (GLVersion version : versions) {
                glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, version.id / 10);
                glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, version.id % 10);

                long testWindow = glfwCreateWindow(1, 1, "", MemoryUtil.NULL, MemoryUtil.NULL);
                if (testWindow != MemoryUtil.NULL) {
                    glfwDestroyWindow(testWindow);
                    return version;
                }
            }
        } finally {
            glfwDefaultWindowHints();
            glfwSetErrorCallback(prevCallback);
        }

        throw new IllegalStateException("OpenGL unsupported.");
    }

    boolean isSupportedAdaptiveVsync() {
        return glfwExtensionSupported("WGL_EXT_swap_control_tear")
                || glfwExtensionSupported("GLX_EXT_swap_control_tear");
    }
}
