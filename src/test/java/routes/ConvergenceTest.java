package routes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.SortedMap;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import routes.addr.Ipv4Prefix;
import routes.model.Answer;
import routes.model.ForwardingTable;
import routes.plan.PlanResult;
import routes.plan.Planner;
import routes.reconcile.Reconciler;

/** Convergence (spec criterion 10, docs/MODEL.md section 7.7) on every committed case whose plan is not refused. */
class ConvergenceTest {

    @TestFactory
    List<DynamicTest> applyingThePlanLeavesNothingToChangeInEveryCaseThatFits() throws IOException {
        List<DynamicTest> tests = new ArrayList<>();
        for (OracleCase c : OracleCase.all()) {
            if (c.plan() instanceof PlanResult.Plan) {
                tests.add(dynamicTest(c.name(), () -> assertConverges(c.desired(), c.table())));
            }
        }
        assertTrue(tests.size() >= 12, "only " + tests.size() + " cases have a plan");
        return tests;
    }

    /** Applying the plan leaves no prefix difference and no range, and planning again gives an empty plan. */
    static void assertConverges(SortedMap<Ipv4Prefix, Answer> desired, ForwardingTable table) {
        ForwardingTable after = Planner.apply(table, ((PlanResult.Plan) Planner.plan(desired, table)).steps());
        assertEquals(List.of(), Reconciler.prefixDiffs(desired, after));
        assertEquals(List.of(), Reconciler.ranges(desired, after));
        assertEquals(List.of(), ((PlanResult.Plan) Planner.plan(desired, after)).steps());
    }
}
