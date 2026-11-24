package routes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicContainer.dynamicContainer;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.SortedMap;
import org.junit.jupiter.api.DynamicContainer;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import routes.addr.Ipv4Prefix;
import routes.model.Answer;
import routes.plan.Op;
import routes.plan.OpKind;
import routes.plan.PlanResult;
import routes.reconcile.DisagreementRange;
import routes.reconcile.PrefixDiff;
import routes.reconcile.Reconciler;

/**
 * Every committed case against the tool (spec criterion 6). Per case, one dynamic test for each line of expected.txt
 * (range, prefix, step, peak and refused), which the tool must produce, and one test that the tool produces no other
 * line and keeps the file's order. Adding a case folder adds tests with no Java change.
 */
class CaseFactoryTest {

    @TestFactory
    List<DynamicContainer> everyExpectedLineIsProducedAndNothingElse() throws IOException {
        List<OracleCase> cases = OracleCase.all();
        assertTrue(cases.size() >= 13, "only " + cases.size() + " folders under cases/");
        List<DynamicContainer> containers = new ArrayList<>();
        for (OracleCase c : cases) {
            List<String> produced = produced(c);
            List<String> expected = c.lines(OracleCase.Kind.values());
            List<DynamicTest> tests = new ArrayList<>();
            for (String line : expected) {
                tests.add(dynamicTest(line, () -> assertTrue(produced.contains(line), "produced: " + produced)));
            }
            tests.add(dynamicTest("no other line, and the same order", () -> assertEquals(expected, produced)));
            containers.add(dynamicContainer(c.name(), tests));
        }
        return containers;
    }

    /** The tool's lines for the case, written as expected.txt writes them (docs/FORMAT.md section 6). */
    private static List<String> produced(OracleCase c) {
        SortedMap<Ipv4Prefix, Answer> desired = c.desired();
        List<String> lines = new ArrayList<>();
        for (DisagreementRange r : Reconciler.ranges(desired, c.table())) {
            lines.add("range " + r.first() + " " + r.last() + " kernel " + r.kernel().answer().describe() + " table "
                    + r.table().answer().describe());
        }
        for (PrefixDiff diff : Reconciler.prefixDiffs(desired, c.table())) {
            lines.add("prefix " + diff.prefix() + " " + diff.kind());
        }
        switch (c.plan()) {
            case PlanResult.Plan plan -> {
                for (int i = 0; i < plan.steps().size(); i++) {
                    Op op = plan.steps().get(i);
                    String answer = op.kind() == OpKind.DELETE ? "" : " " + op.answer().describe();
                    lines.add("step " + (i + 1) + " " + op.kind() + " " + op.prefix() + answer);
                }
                lines.add("peak " + plan.peak() + " capacity " + plan.capacity());
            }
            case PlanResult.Refused refused -> lines.add("refused peak " + refused.peak() + " capacity "
                    + refused.capacity());
        }
        return lines;
    }
}
