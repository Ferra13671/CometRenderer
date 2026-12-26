package testing;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class TestRunner {
    @FunctionalInterface
    public interface ThrowingRunnable {
        void run() throws Throwable;
    }

    private int passed;
    private int failed;
    private final List<String> failures = new ArrayList<>();
    private final String suiteName;

    public TestRunner(String suiteName) {
        this.suiteName = suiteName;
    }

    public void section(String title) {
        System.out.println();
        System.out.println("===== " + title + " =====");
    }

    public void test(String name, ThrowingRunnable body) {
        try {
            body.run();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (Throwable t) {
            failed++;
            String msg = name + ": " + t;
            failures.add(msg);
            System.out.println("[FAIL] " + msg);
            if (EngineTestMain.VERBOSE)
                t.printStackTrace(System.out);
        }
    }

    public int finish() {
        System.out.println();
        System.out.println("===== " + suiteName + " summary =====");
        System.out.println("Passed: " + passed + ", Failed: " + failed);
        if (!failures.isEmpty()) {
            System.out.println("Failures:");
            for (String f : failures)
                System.out.println("  - " + f);
        }
        return failed;
    }

    public static void assertTrue(boolean cond, String message) {
        if (!cond) throw new AssertionError(message);
    }

    public static void assertFalse(boolean cond, String message) {
        assertTrue(!cond, message);
    }

    public static void assertNull(Object v, String message) {
        assertTrue(v == null, message + " (was " + v + ")");
    }

    public static void assertNotNull(Object v, String message) {
        assertTrue(v != null, message);
    }

    public static void assertSame(Object expected, Object actual, String message) {
        if (expected != actual)
            throw new AssertionError(message + ": expected same instance, expected=" + expected + ", actual=" + actual);
    }

    public static void assertNotSame(Object unexpected, Object actual, String message) {
        if (unexpected == actual)
            throw new AssertionError(message + ": expected different instances");
    }

    public static void assertEquals(Object expected, Object actual, String message) {
        if (!Objects.equals(expected, actual))
            throw new AssertionError(message + ": expected=" + expected + ", actual=" + actual);
    }

    public static void assertEquals(int expected, int actual, String message) {
        if (expected != actual)
            throw new AssertionError(message + ": expected=" + expected + ", actual=" + actual);
    }

    public static void assertNotEquals(int unexpected, int actual, String message) {
        if (unexpected == actual)
            throw new AssertionError(message + ": did not expect " + actual);
    }

    public static void assertEquals(float expected, float actual, float eps, String message) {
        if (Math.abs(expected - actual) > eps)
            throw new AssertionError(message + ": expected=" + expected + ", actual=" + actual + ", eps=" + eps);
    }

    public static <T extends Throwable> T assertThrows(Class<T> type, ThrowingRunnable body, String message) {
        try {
            body.run();
        } catch (Throwable t) {
            if (type.isInstance(t))
                return type.cast(t);
            throw new AssertionError(message + ": expected " + type.getSimpleName()
                    + " but got " + t.getClass().getSimpleName() + " (" + t.getMessage() + ")", t);
        }
        throw new AssertionError(message + ": expected " + type.getSimpleName() + " but nothing was thrown");
    }
}