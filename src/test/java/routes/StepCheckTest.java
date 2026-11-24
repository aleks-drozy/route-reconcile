package routes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import routes.model.ForwardingTable;
import routes.plan.PlanResult;
import routes.plan.Planner;

/**
 * The step check (spec criterion 9, docs/MODEL.md section 7.4): on every committed case, every probe keeps its old
 * or its new answer after every step of the real plan.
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
}
