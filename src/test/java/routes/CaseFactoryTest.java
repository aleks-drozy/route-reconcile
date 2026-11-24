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
import routes.reconcile.DisagreementRange;
import routes.reconcile.PrefixDiff;
import routes.reconcile.Reconciler;

/**
 * Every committed case against the tool (spec criterion 6). Per case, one dynamic test for each range and prefix line
 * of expected.txt, which the tool must produce, and one test that the tool produces no other such line and keeps
 * the file's order. Adding a case folder adds tests with no Java change.
 */
class CaseFactoryTest {

    @TestFactory
    List<DynamicContainer> everyRangeAndPrefixLineIsProducedAndNothingElse() throws IOException {
        List<OracleCase> cases = OracleCase.all();
        assertTrue(cases.size() >= 13, "only " + cases.size() + " folders under cases/");
        List<DynamicContainer> containers = new ArrayList<>();
        for (OracleCase c : cases) {
            List<String> produced = produced(c);
            List<String> expected = c.lines(OracleCase.Kind.RANGE, OracleCase.Kind.PREFIX);
            List<DynamicTest> tests = new ArrayList<>();
            for (String line : expected) {
                tests.add(dynamicTest(line, () -> assertTrue(produced.contains(line), "produced: " + produced)));
            }
            tests.add(dynamicTest("no other range or prefix line, and the same order",
                    () -> assertEquals(expected, produced)));
            containers.add(dynamicContainer(c.name(), tests));
        }
        return containers;
    }

    /** The tool's range and prefix lines for the case, written as expected.txt writes them. */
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
        return lines;
    }
}
