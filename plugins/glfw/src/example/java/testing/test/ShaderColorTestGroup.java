package testing.test;

import com.ferra13671.cometrenderer.shadercolor.ShaderColor;
import com.ferra13671.cometrenderer.shadercolor.ShaderColorScope;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import testing.TestGroup;

import static testing.TestRunner.*;

public class ShaderColorTestGroup extends TestGroup {

    public ShaderColorTestGroup() {
        super("ShaderColor");

        add("default color is white", () -> {
            ShaderColor c = new ShaderColor();
            Vector4fc col = c.getColorRef();
            assertEquals(1f, col.x(), 0.0001f, "x");
            assertEquals(1f, col.y(), 0.0001f, "y");
            assertEquals(1f, col.z(), 0.0001f, "z");
            assertEquals(1f, col.w(), 0.0001f, "w");
        });

        add("push/pop and resetColor", () -> {
            ShaderColor c = new ShaderColor();
            c.setColor(0.25f, 0.5f, 0.75f, 1f);
            c.push();
            c.setColor(1f, 0f, 0f, 1f);
            assertEquals(1f, c.getColorRef().x(), 0.0001f, "inside push red");
            c.pop();
            assertEquals(0.25f, c.getColorRef().x(), 0.0001f, "restored x");
            assertEquals(0.5f, c.getColorRef().y(), 0.0001f, "restored y");
            assertEquals(0.75f, c.getColorRef().z(), 0.0001f, "restored z");

            c.resetColor();
            assertEquals(1f, c.getColorRef().x(), 0.0001f, "reset x");
        });

        add("pop on empty stack throws", () -> {
            ShaderColor c = new ShaderColor();
            assertThrows(IllegalStateException.class, c::pop, "pop empty");
        });

        add("masks multiply and popMask restores", () -> {
            ShaderColor c = new ShaderColor();
            c.resetColor();
            c.pushMask(0.5f, 0.5f, 0.5f, 0.5f);
            assertEquals(0.5f, c.getColorRef().x(), 0.0001f, "mask 1");
            c.pushMask(0.5f, 0.5f, 0.5f, 0.5f);
            assertEquals(0.25f, c.getColorRef().x(), 0.0001f, "mask nested");
            c.popMask();
            assertEquals(0.5f, c.getColorRef().x(), 0.0001f, "mask after pop");
            c.popMask();
            assertEquals(1f, c.getColorRef().x(), 0.0001f, "no mask");
        });

        add("popMask on empty stack throws", () -> {
            ShaderColor c = new ShaderColor();
            assertThrows(IllegalStateException.class, c::popMask, "popMask empty");
        });

        add("setColor(getColorRef()) is no-op with active mask", () -> {
            ShaderColor c = new ShaderColor();
            c.setColor(1f, 0f, 0f, 1f);
            c.pushMask(0.5f, 0.5f, 0.5f, 0.5f);
            Vector4fc beforeCol = new Vector4f(c.getColorRef());
            c.setColor(c.getColorRef());
            Vector4fc afterCol = c.getColorRef();
            assertEquals(beforeCol.x(), afterCol.x(), 0.0001f, "x unchanged");
            assertEquals(beforeCol.y(), afterCol.y(), 0.0001f, "y unchanged");
        });

        add("setColor(copy) with active mask applies mask twice (documented warning)", () -> {
            ShaderColor c = new ShaderColor();
            c.setColor(1f, 1f, 1f, 1f);
            c.pushMask(0.5f, 0.5f, 0.5f, 0.5f);
            Vector4f copy = c.getColor(new Vector4f()); // 0.5,0.5,0.5,0.5
            c.setColor(copy); // base becomes 0.5; mask applied again -> 0.25
            assertEquals(0.25f, c.getColorRef().x(), 0.0001f, "double mask x");
        });

        add("scoped() restores color after block", () -> {
            ShaderColor c = new ShaderColor();
            c.setColor(0.2f, 0.3f, 0.4f, 0.5f);
            Vector4fc orig = new Vector4f(c.getColorRef());
            try (ShaderColorScope scope = c.scoped()) {
                c.setColor(1f, 0f, 0f, 1f);
                assertEquals(1f, c.getColorRef().x(), 0.0001f, "inside scope red");
            }
            assertEquals(orig.x(), c.getColorRef().x(), 0.0001f, "restored x");
            assertEquals(orig.y(), c.getColorRef().y(), 0.0001f, "restored y");
        });

        add("scoped(color) and scopedMask()", () -> {
            ShaderColor c = new ShaderColor();
            c.resetColor();
            try (ShaderColorScope scope = c.scoped(0f, 1f, 0f, 1f)) {
                assertEquals(0f, c.getColorRef().x(), 0.0001f, "scoped red 0");
                assertEquals(1f, c.getColorRef().y(), 0.0001f, "scoped green 1");
            }
            assertEquals(1f, c.getColorRef().x(), 0.0001f, "restored white x");
            try (ShaderColorScope mask = c.scopedMask(0.5f, 0.5f, 0.5f, 1f)) {
                assertEquals(0.5f, c.getColorRef().x(), 0.0001f, "masked x");
            }
            assertEquals(1f, c.getColorRef().x(), 0.0001f, "mask restored");
        });

        add("null checks and failed scoped leave stack balanced", () -> {
            ShaderColor c = new ShaderColor();
            assertThrows(NullPointerException.class, () -> c.setColor(null), "setColor(null)");
            assertThrows(NullPointerException.class, () -> c.getColor(null), "getColor(null)");
            assertThrows(NullPointerException.class, () -> c.pushMask(null), "pushMask(null)");
            assertThrows(IllegalStateException.class, c::popMask, "popMask after failed pushMask");

            assertThrows(NullPointerException.class, () -> c.scoped(null), "scoped(null)");
            assertThrows(IllegalStateException.class, c::pop, "pop after failed scoped");
        });

        addLeakCheck();
    }
}
