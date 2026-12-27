package testing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static testing.EngineTestSupport.assertCountsEqual;
import static testing.EngineTestSupport.snapshotCounts;

public abstract class TestGroup {
    private final String name;
    private final List<Test> tests = new ArrayList<>();
    protected int[] baseline;

    protected TestGroup(String name) {
        this.name = name;
    }

    public final String getName() { return name; }

    public final List<Test> getTests() {
        return Collections.unmodifiableList(tests);
    }

    protected final TestGroup add(String testName, TestRunner.ThrowingRunnable body) {
        this.tests.add(new Test() {

            @Override
            public String getName() {
                return testName;
            }

            @Override
            public void run() throws Throwable {
                body.run();
            }
        });
        return this;
    }

    protected final void captureBaseline() {
        this.baseline = snapshotCounts();
    }

    protected final void addLeakCheck() {
        add(name + " leaves no resource leak",
                () -> assertCountsEqual(baseline, name));
    }

    /** Called by TestSystem before running this group's tests. */
    public void beforeGroup() throws Throwable {
        captureBaseline();
    }

    /** Called by TestSystem after running this group's tests. */
    public void afterGroup() throws Throwable {}
}