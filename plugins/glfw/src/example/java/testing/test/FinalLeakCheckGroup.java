package testing.test;

import testing.TestGroup;

import static testing.EngineTestSupport.assertCountsEqual;

public final class FinalLeakCheckGroup extends TestGroup {

    public FinalLeakCheckGroup(int[] globalBaseline) {
        super("Final resource leak check");
        add("final resource counts match baseline",
                () -> assertCountsEqual(globalBaseline, "final"));
    }

    @Override
    public void beforeGroup() {
        // Uses the global baseline captured at startup, not a fresh snapshot
    }
}