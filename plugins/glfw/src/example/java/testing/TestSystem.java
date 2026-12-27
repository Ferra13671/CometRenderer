package testing;

import java.util.ArrayList;
import java.util.List;

public final class TestSystem {
    private final TestRunner runner;
    private final List<TestGroup> groups = new ArrayList<>();

    public TestSystem(String suiteName) {
        this.runner = new TestRunner(suiteName);
    }

    public TestSystem register(TestGroup group) {
        groups.add(group);
        return this;
    }

    public int runAll() {
        for (TestGroup group : groups) {
            runGroup(group);
        }
        return runner.finish();
    }

    private void runGroup(TestGroup group) {
        runner.section(group.getName());

        try {
            group.beforeGroup();
        } catch (Throwable t) {
            runner.test("[" + group.getName() + "] beforeGroup", () -> { throw t; });
            return;
        }

        for (Test test : group.getTests()) {
            runner.test(test.getName(), test::run);
        }

        try {
            group.afterGroup();
        } catch (Throwable t) {
            runner.test("[" + group.getName() + "] afterGroup", () -> { throw t; });
        }
    }
}