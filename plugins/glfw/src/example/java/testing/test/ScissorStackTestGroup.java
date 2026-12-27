package testing.test;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.scissor.ScissorRect;
import com.ferra13671.cometrenderer.scissor.ScissorScope;
import com.ferra13671.cometrenderer.scissor.ScissorStack;
import org.lwjgl.opengl.GL11;
import testing.TestGroup;

import java.util.NoSuchElementException;

import static testing.EngineTestSupport.*;
import static testing.TestRunner.*;

public final class ScissorStackTestGroup extends TestGroup {

    public ScissorStackTestGroup() {
        super("ScissorStack");

        add("push/pop toggles scissor and restores top", () -> {
            ScissorStack ss = CometRenderer.getScissorStack();
            assertTrue(ss.isEmpty(), "initially empty");
            assertFalse(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), "scissor disabled initially");

            ScissorRect a = new ScissorRect(0, 0, 16, 32);
            ScissorRect b = new ScissorRect(8, 0, 16, 32);

            ss.push(a);
            assertEquals(1, ss.size(), "size after a");
            assertSame(a, ss.peek(), "top is a");
            assertTrue(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), "scissor enabled after push a");

            ss.push(b);
            assertEquals(2, ss.size(), "size after b");
            assertNotNull(ss.peek(), "intersection rect");
            assertNotSame(b, ss.peek(), "intersection should be new rect");

            ss.pop();
            assertEquals(1, ss.size(), "size after pop top");
            assertSame(a, ss.peek(), "top restored to a");
            assertTrue(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), "scissor still enabled");

            ScissorRect poppedA = ss.pop();
            assertSame(a, poppedA, "pop returns a");
            assertTrue(ss.isEmpty(), "empty after pop a");
            assertFalse(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), "scissor disabled when empty");
            assertNoGlError("scissor push/pop");
        });

        add("scoped restores stack and scissor state", () -> {
            ScissorStack ss = CometRenderer.getScissorStack();
            ScissorRect rect = new ScissorRect(0, 0, 10, 10);
            try (ScissorScope scope = ss.scoped(rect)) {
                assertEquals(1, ss.size(), "inside scope size");
                assertTrue(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), "inside scope enabled");
            }
            assertTrue(ss.isEmpty(), "after scope empty");
            assertFalse(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), "after scope disabled");
            assertNoGlError("scissor scoped");
        });

        add("pop on empty throws NoSuchElementException", () -> {
            ScissorStack ss = CometRenderer.getScissorStack();
            assertTrue(ss.isEmpty(), "stack empty before pop");
            assertThrows(NoSuchElementException.class, ss::pop, "pop empty");
        });

        add("ScissorStack.push(null) throws NPE", () -> {
            ScissorStack ss = CometRenderer.getScissorStack();
            try {
                assertThrows(NullPointerException.class, () -> ss.push(null), "push(null)");
            } finally {
                closeScissorStack(ss);
            }
        });

        add("ScissorStack.clear disables scissor test", () -> {
            ScissorStack ss = CometRenderer.getScissorStack();
            try {
                ss.push(new ScissorRect(0, 0, 4, 4));
                assertTrue(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), "scissor enabled after push");
                ss.clear();
                assertFalse(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), "scissor disabled after clear");
                assertTrue(ss.isEmpty(), "stack empty after clear");
                assertNoGlError("ScissorStack clear");
            } finally {
                closeScissorStack(ss);
            }
        });

        addLeakCheck();
    }

    @Override
    public void beforeGroup() {
        resetRendererState();
        captureBaseline();
    }
}