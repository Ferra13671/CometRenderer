package com.ferra13671.cometrenderer.plugins.glfw;

import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferImpl;
import com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferInfo;
import com.ferra13671.cometrenderer.plugins.glfw.callback.*;
import com.ferra13671.cometrenderer.plugins.glfw.key.KeyHandler;
import com.ferra13671.cometrenderer.utils.GLVersion;
import lombok.Getter;
import lombok.Setter;
import org.lwjgl.glfw.GLFWDropCallback;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.glfw.GLFWVidMode;
import org.lwjgl.system.MemoryUtil;

import java.awt.*;
import java.util.Objects;

import static org.lwjgl.glfw.Callbacks.glfwFreeCallbacks;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;

final class WindowImpl implements Window {
    @Getter
    private final long id;

    @Getter
    private String title = "Window";
    @Getter
    private int x;
    @Getter
    private int y;
    private int windowedWidth = 800;
    private int windowedHeight = 600;
    private int fullScreenWidth = 0;
    private int fullScreenHeight = 0;
    @Getter
    private SizeLimits sizeLimits;
    @Getter
    private boolean fullScreen = false;
    @Getter
    private final WindowHints hints;
    @Getter
    private GLFWImage icon;
    private GLFWImage.Buffer iconBuffer;
    @Getter
    private CursorMode cursorMode;
    @Getter
    private CursorType cursorType;
    @Getter
    private float opacity;
    @Getter
    private boolean visible;

    private final KeyHandler keyboardHandler;
    private final KeyHandler mouseHandler;
    private final FullScreenSwitchCombination fullScreenSwitchCombination;
    private final boolean clearFramebuffer;

    //TODO maybe fix framebuffer=null before first loop?
    @Getter
    private Framebuffer framebuffer;

    @Setter
    private LoopCallback loopCallback;
    @Setter
    private CharCallback charCallback;
    @Setter
    private MousePosCallback mousePosCallback;
    @Setter
    private MouseScrollCallback mouseScrollCallback;
    @Setter
    private MouseEnterCallback mouseEnterCallback;
    @Setter
    private WindowPosCallback windowPosCallback;
    @Setter
    private WindowSizeCallback windowSizeCallback;
    @Setter
    private WindowFocusCallback windowFocusCallback;
    @Setter
    private WindowIconifyCallback windowIconifyCallback;
    @Setter
    private FramebufferSizeCallback framebufferSizeCallback;
    @Setter
    private FilesDropCallback filesDropCallback;

    @Getter
    private boolean looped = false;

    WindowImpl(WindowHints hints, KeyHandler keyboardHandler, KeyHandler mouseHandler, FullScreenSwitchCombination fullScreenSwitchCombination, boolean clearFramebuffer) {
        this.hints = hints;
        this.keyboardHandler = keyboardHandler;
        this.mouseHandler = mouseHandler;
        this.fullScreenSwitchCombination = fullScreenSwitchCombination;
        this.clearFramebuffer = clearFramebuffer;

        setupHints();
        this.id = glfwCreateWindow(getWidth(), getHeight(), this.title, MemoryUtil.NULL, MemoryUtil.NULL);

        int[] xa = new int[1], ya = new int[1];
        glfwGetWindowPos(getId(), xa, ya);
        this.x = xa[0];
        this.y = ya[0];

        this.opacity = glfwGetWindowOpacity(getId());

        setupCallbacks();
    }

    @Override
    public void focus() {
        glfwFocusWindow(getId());
    }

    @Override
    public void loop() {
        if (!isShouldCloseWindow()) {

            this.looped = true;

            int[] widtha = new int[1], heighta = new int[1];
            glfwGetFramebufferSize(getId(), widtha, heighta);
            this.framebuffer = new FramebufferImpl(
                    FramebufferInfo.builder()
                            .name("CometGLFW main framebuffer")
                            .width(1)
                            .height(1)
                            .clearColor(new Color(0f, 0f, 0f, 0f))
                            .build()
            );
            resizeFramebuffer(widtha[0], heighta[0]);

            try {
                while (!isShouldCloseWindow()) {
                    loopInternal();
                    glfwPollEvents();
                }
            } finally {
                // TODO synchronize with CometGLFW (now: CometGLFW.getWindow() -> destroyed window)
                closeWindow();
            }
        }
    }

    private void loopInternal() {
        Framebuffer framebuffer = getFramebuffer();
        if (framebuffer == null)
            return;

        if (this.clearFramebuffer) {
            glClear(GL_COLOR_BUFFER_BIT);
            framebuffer.clearAll();
        }

        if (this.loopCallback != null)
            this.loopCallback.onLoop();

        framebuffer.blit(0, framebuffer.getWidth(), framebuffer.getHeight(), false, false);

        glfwSwapBuffers(getId());
    }

    @Override
    public int getWidth() {
        return this.fullScreen ? this.fullScreenWidth : this.windowedWidth;
    }

    @Override
    public int getHeight() {
        return this.fullScreen ? this.fullScreenHeight : this.windowedHeight;
    }

    @Override
    public int getFramebufferWidth() {
        return getFramebuffer().getWidth();
    }

    @Override
    public int getFramebufferHeight() {
        return getFramebuffer().getHeight();
    }

    @Override
    public boolean isShouldCloseWindow() {
        return glfwWindowShouldClose(getId());
    }

    @Override
    public boolean isPressedKey(int key) {
        return this.keyboardHandler.isPressed(key);
    }

    @Override
    public boolean isPressedMouse(int button) {
        return this.mouseHandler.isPressed(button);
    }

    @Override
    public void setTitle(String title) {
        this.title = title;

        glfwSetWindowTitle(getId(), title);
    }

    @Override
    public void setPosition(int x, int y) {
        this.x = x;
        this.y = y;

        glfwSetWindowPos(getId(), x, y);
    }

    @Override
    public void setMonitorCenterPosition() {
        GLFWVidMode vidMode = glfwGetVideoMode(glfwGetPrimaryMonitor());

        setPosition(
                (vidMode.width() - getWidth()) / 2,
                (vidMode.height() - getHeight()) / 2
        );
    }

    @Override
    public void setSize(int width, int height) {
        if (this.fullScreen)
            return;

        this.windowedWidth = width;
        this.windowedHeight = height;

        glfwSetWindowSize(getId(), width, height);
    }

    @Override
    public void setSizeLimits(SizeLimits sizeLimits) {
        this.sizeLimits = sizeLimits;

        if (sizeLimits != null) {
            glfwSetWindowSizeLimits(
                    getId(),
                    sizeLimits.minWidth(),
                    sizeLimits.minHeight(),
                    sizeLimits.maxWidth(),
                    sizeLimits.maxHeight()
            );
        } else {
            glfwSetWindowSizeLimits(
                    getId(),
                    GLFW_DONT_CARE,
                    GLFW_DONT_CARE,
                    GLFW_DONT_CARE,
                    GLFW_DONT_CARE
            );
        }
    }

    @Override
    public void setFullScreen(boolean fullScreen) {
        this.fullScreen = fullScreen;

        if (fullScreen) {
            long monitor = glfwGetPrimaryMonitor();
            GLFWVidMode vidMode = glfwGetVideoMode(monitor);

            this.fullScreenWidth = vidMode.width();
            this.fullScreenHeight = vidMode.height();
            glfwSetWindowMonitor(getId(), monitor, 0, 0, vidMode.width(), vidMode.height(), GLFW_DONT_CARE);
        } else {
            glfwSetWindowMonitor(getId(), MemoryUtil.NULL, getX(), getY(), getWidth(), getHeight(), GLFW_DONT_CARE);
            setMonitorCenterPosition();
        }
    }

    @Override
    public void setIcon(GLFWImage icon) {
        if (!Objects.equals(this.icon, icon)) {
            this.icon = icon;

            if (this.iconBuffer != null)
                this.iconBuffer.close();

            if (icon != null) {
                this.iconBuffer = GLFWImage.malloc(1);
                this.iconBuffer.put(0, this.icon);

                glfwSetWindowIcon(getId(), this.iconBuffer);
            } else
                glfwSetWindowIcon(getId(), null);
        }
    }

    @Deprecated(forRemoval = true)
    @Override
    public void setCursorGrabbed(boolean grabbed) {
        setCursorMode(grabbed ? CursorMode.Disabled : CursorMode.Normal);
    }

    @Override
    public void setCursorMode(CursorMode cursorMode) {
        if (cursorMode != null) {
            this.cursorMode = cursorMode;
            glfwSetInputMode(getId(), GLFW_CURSOR, cursorMode.id);
        }
    }

    //TODO destroy prev cursor
    @Override
    public void setCursorType(CursorType cursorType) {
        if (cursorType != null) {
            this.cursorType = cursorType;

            long cursor = glfwCreateStandardCursor(cursorType.id);
            if (cursor == 0 && cursorType.alternative != 0)
                cursor = glfwCreateStandardCursor(cursorType.alternative);

            glfwSetCursor(getId(), cursor);
        }
    }

    @Override
    public void setKeyboardCallback(KeyCallback callback) {
        this.keyboardHandler.setCallback(callback);
    }

    @Override
    public void setMouseCallback(KeyCallback callback) {
        this.mouseHandler.setCallback(callback);
    }

    @Override
    public void setOpacity(float opacity) {
        this.opacity = opacity;

        glfwSetWindowOpacity(getId(), opacity);
    }

    @Override
    public void setVisible(boolean visible) {
        if (this.visible != visible) {
            this.visible = visible;

            if (visible)
                glfwShowWindow(getId());
            else
                glfwHideWindow(getId());
        }
    }

    @Override
    public void attentionRequest() {
        glfwRequestWindowAttention(getId());
    }

    @Override
    public void close() {
        glfwSetWindowShouldClose(getId(), true);
    }

    void closeWindow() {
        glfwFreeCallbacks(getId());
        glfwDestroyWindow(getId());
        this.looped = false;
    }

    void setupHints() {
        glfwDefaultWindowHints();

        GLVersion version = this.hints.getGlVersion();
        if (version == null)
            version = CometGLFW.getMaxSupportedOpenGL();

        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, (int) (version.id / 10f));
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, version.id % 10);

        glfwWindowHint(GLFW_OPENGL_DEBUG_CONTEXT, this.hints.isDebugContext() ? GLFW_TRUE : GLFW_FALSE);
        glfwWindowHint(GLFW_OPENGL_PROFILE, this.hints.getGlProfile().glfwId);
        glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);

        glfwWindowHint(GLFW_RESIZABLE, this.hints.isResizable() ? GLFW_TRUE : GLFW_FALSE);
        glfwWindowHint(GLFW_DECORATED, this.hints.isDecorated() ? GLFW_TRUE : GLFW_FALSE);
        glfwWindowHint(GLFW_AUTO_ICONIFY, this.hints.isAutoIconify() ? GLFW_TRUE : GLFW_FALSE);
        glfwWindowHint(GLFW_TRANSPARENT_FRAMEBUFFER, this.hints.isTransparent() ? GLFW_TRUE : GLFW_FALSE);
        glfwWindowHint(GLFW_FOCUS_ON_SHOW, this.hints.isFocusOnShow() ? GLFW_TRUE : GLFW_FALSE);
        glfwWindowHint(GLFW_DOUBLEBUFFER, GLFW_TRUE);

        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
    }

    void setupCallbacks() {
        glfwSetKeyCallback(getId(), (window, key, scancode, action, mods) -> {
            if (window == getId()) {
                this.keyboardHandler.onKey(key, action);

                if (action == GLFW_PRESS && this.fullScreenSwitchCombination.isCombinationPressed.apply(this.keyboardHandler))
                    setFullScreen(!isFullScreen());
            }
        });
        glfwSetMouseButtonCallback(getId(), (window, button, action, mods) -> {
            if (window == getId())
                this.mouseHandler.onKey(button, action);
        });
        glfwSetCharCallback(getId(), (window, codePoint) -> {
            if (window == getId() && this.charCallback != null)
                if (Character.charCount(codePoint) == 1) {
                    this.charCallback.onChar((char) codePoint);
                } else {
                    char[] chars = Character.toChars(codePoint);

                    for (char c : chars)
                        this.charCallback.onChar(c);
                }
        });
        glfwSetCursorPosCallback(getId(), (window, mouseX, mouseY) -> {
            if (window == getId() && this.mousePosCallback != null)
                this.mousePosCallback.onPos(mouseX, mouseY);
        });
        glfwSetScrollCallback(getId(), (window, xOffset, yOffset) -> {
            if (window == getId() && this.mouseScrollCallback != null)
                this.mouseScrollCallback.onMouseScroll(xOffset, yOffset);
        });
        glfwSetCursorEnterCallback(getId(), (window, entered) -> {
            if (window == getId() && this.mouseEnterCallback != null)
                this.mouseEnterCallback.onMouseEnter(entered);
        });
        glfwSetWindowPosCallback(getId(), (window, x, y) -> {
            if (window == getId()) {
                this.x = x;
                this.y = y;

                if (this.windowPosCallback != null)
                    this.windowPosCallback.onPos(x, y);
            }
        });
        glfwSetWindowFocusCallback(getId(), (window, focused) -> {
            if (window == getId() && this.windowFocusCallback != null)
                this.windowFocusCallback.onFocus(focused);
        });
        glfwSetWindowIconifyCallback(getId(), (window, iconified) -> {
            if (window == getId() && this.windowIconifyCallback != null)
                this.windowIconifyCallback.onIconify(iconified);
        });
        glfwSetWindowSizeCallback(getId(), (window, width, height) -> {
            if (window == getId()) {
                if (this.fullScreen) {
                    this.fullScreenWidth = width;
                    this.fullScreenHeight = height;
                } else {
                    this.windowedWidth = width;
                    this.windowedHeight = height;
                }

                if (this.windowSizeCallback != null)
                    this.windowSizeCallback.onSize(width, height);
            }
        });
        glfwSetFramebufferSizeCallback(getId(), (window, width, height) -> {
            if (window == getId()) {
                resizeFramebuffer(width, height);

                if (this.framebufferSizeCallback != null)
                    this.framebufferSizeCallback.onSize(width, height);
            }
        });
        glfwSetDropCallback(getId(), (window, count, names) -> {
            if (window == getId() && this.filesDropCallback != null) {
                String[] paths = new String[count];
                for (int i = 0; i < count; i++)
                    paths[i] = GLFWDropCallback.getName(names, i);

                this.filesDropCallback.onFilesDropCallback(paths);
            }
        });
        glfwSetWindowRefreshCallback(getId(), window -> {
            if (window == getId())
                loopInternal();
        });
    }

    private void resizeFramebuffer(int width, int height) {
        if (this.framebuffer != null)
            this.framebuffer.resize(
                    Math.max(1, width),
                    Math.max(1, height)
            );
    }
}
