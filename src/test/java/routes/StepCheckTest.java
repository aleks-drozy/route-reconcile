package routes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import routes.model.ForwardingTable;
import routes.plan.Op;
import routes.plan.PlanResult;
import routes.plan.Planner;

/**
 * The step check (spec criterion 9, docs/MODEL.md section 7.4): on every committed case, every probe keeps its old
 * or its new answer after every step of the real plan. Its two contrasts run the same operations in the naive
 * orders of section 7.6, and the check names each step and address that took a third path, and the path it took.
 */
class StepCheckTest {

    @TestFactory
    List<DynamicTest> theRealPlanSendsNoAddressDownAThirdPathInAnyCase() throws IOException {
        List<DynamicTest> tests = new ArrayList<>();
        for (OracleCase c : OracleCase.all()) {
            tests.add(dynamicTest(c.name(), () -> {
                // Capacity only decides refusal, so this copy gives the same plan, and table-too-small a plan too.
                ForwardingTable roomy = new ForwardingTable(Integer.MAX_VALUE, c.table().entries());
                PlanResult.Plan plan = (PlanResult.Plan) Planner.plan(c.desired(), roomy);
                assertEquals(List.of(), Planner.check(plan.steps(), c.table(), c.desired()));
            }));
        }
        return tests;
    }

    /** Once the /24 is deleted, its addresses follow the default route until each /25 is added. */
    @Test
    void deletesFirstSendsTheSplitSlash24DownTheDefaultRoute() throws IOException {
        String toDefault = " via 192.0.2.1 eth1";
        assertEquals(List.of("1 10.7.0.0" + toDefault, "1 10.7.0.127" + toDefault, "1 10.7.0.128" + toDefault,
                "1 10.7.0.255" + toDefault, "2 10.7.0.128" + toDefault, "2 10.7.0.255" + toDefault),
                violations("split-into-halves", DeletesFirstPlanner::order));
    }

    /** Once the /8 is added and before the /16 is, the /16's addresses go to the /8's router. */
    @Test
    void shortestFirstSendsTheNestedSlash16ToTheSlash8sRouter() throws IOException {
        assertEquals(List.of("1 10.8.0.0 via 192.0.2.2 eth2", "1 10.8.255.255 via 192.0.2.2 eth2"),
                violations("nested-adds", ShortestFirstPlanner::order));
    }

    /** Each violation the check finds when the case's planned operations run in a naive order: step, address, path. */
    private static List<String> violations(String name, UnaryOperator<List<Op>> naive) throws IOException {
        OracleCase c = OracleCase.named(name);
        List<Op> steps = naive.apply(((PlanResult.Plan) c.plan()).steps());
        return Planner.check(steps, c.table(), c.desired()).stream()
                .map(v -> v.step() + " " + v.address() + " " + v.seen().show()).toList();
    }
}
