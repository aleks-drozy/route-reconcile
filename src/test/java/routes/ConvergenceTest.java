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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import routes.addr.Ipv4Prefix;
import routes.model.Answer;
import routes.model.ForwardingTable;
import routes.plan.PlanResult;
import routes.plan.Planner;
import routes.reconcile.Reconciler;

/**
 * Convergence (spec criterion 10, docs/MODEL.md section 7.7) on every committed case whose plan is not refused, and
 * on seeded pairs from the two /20 universes of ExhaustiveUniverseTest (cut item 2 keeps no pairs outside them).
 */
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

    @ParameterizedTest
    @CsvSource({"10.20.0.0/20, 31", "192.0.0.0/20, 32"})
    void applyingThePlanLeavesNothingToChangeInSeededUniversePairs(String universe, long seed) {
        java.util.Random random = new java.util.Random(seed);
        for (int run = 1; run <= 100; run++) {
            TablePairs pair = TablePairs.next(Ipv4Prefix.parse(universe), random);
            assertConverges(pair.desired(), pair.table());
        }
        System.out.println("ConvergenceTest " + universe + ": no violation found in 100 seeded runs, all 100 of"
                + " them used randomness");
    }

    /** Applying the plan leaves no prefix difference and no range, and planning again gives an empty plan. */
    static void assertConverges(SortedMap<Ipv4Prefix, Answer> desired, ForwardingTable table) {
        ForwardingTable after = Planner.apply(table, ((PlanResult.Plan) Planner.plan(desired, table)).steps());
        assertEquals(List.of(), Reconciler.prefixDiffs(desired, after));
        assertEquals(List.of(), Reconciler.ranges(desired, after));
        // Criterion 10 names this check, but it follows from the first one: the planner makes one op per prefix
        // difference, and the desired prefixes fitted the same capacity before, so it is not a separate finding.
        assertEquals(List.of(), ((PlanResult.Plan) Planner.plan(desired, after)).steps());
    }
}
