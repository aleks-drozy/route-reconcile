package routes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.function.UnaryOperator;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import routes.addr.Ipv4Address;
import routes.addr.Ipv4Prefix;
import routes.model.Answer;
import routes.model.ForwardingTable;
import routes.plan.Op;
import routes.plan.OpKind;
import routes.plan.PlanResult;
import routes.plan.Planner;

/**
 * The step check (spec criterion 9, docs/MODEL.md section 7.4): on every committed case, every probe keeps its old
 * or its new answer after every step of the real plan. Its two contrasts run the same operations in the naive
 * orders of section 7.6, and the check names each step and address that took a third path, and the path it took.
 * A step on a prefix in neither table is checked at that prefix's own probes, and a plan of 32,000 steps is checked
 * and applied inside the wide margin of ground rule 31.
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

    /**
     * A step on a prefix in neither table: a /27 to drop, added before the real plan of split-into-halves and deleted
     * after it. Its first and last addresses are drop from step 1 to step 4, and only the /27's own probes show it.
     */
    @Test
    void aStepOnAPrefixInNeitherTableIsCheckedAtItsOwnAddresses() throws IOException {
        Op add = new Op(OpKind.ADD, Ipv4Prefix.parse("10.7.0.32/27"), new Answer.Drop(), new Answer.NoRoute());
        assertEquals(List.of("1 10.7.0.32 drop", "1 10.7.0.63 drop", "2 10.7.0.32 drop", "2 10.7.0.63 drop",
                "3 10.7.0.32 drop", "3 10.7.0.63 drop", "4 10.7.0.32 drop", "4 10.7.0.63 drop"),
                violations("split-into-halves", plan -> Stream.of(List.of(add), plan, List.of(new Op(OpKind.DELETE,
                        add.prefix(), add.before(), add.answer()))).flatMap(List::stream).toList()));
    }

    /**
     * Ground rule 31's wide margin: 32,000 /32 adds to an empty table are checked, then applied, each inside 30
     * seconds. A check or an apply that copies the table at every step, or a check that looks up every probe after
     * every step, takes longer than that here (DECISIONS.md, review findings).
     */
    @Test
    void thirtyTwoThousandHostRouteAddsAreCheckedAndAppliedInsideTheWideMargin() {
        TreeMap<Ipv4Prefix, Answer> desired = new TreeMap<>();
        LongStream.range(0, 32000).forEach(a -> desired.put(new Ipv4Prefix(new Ipv4Address(a), 32), new Answer.Drop()));
        ForwardingTable empty = new ForwardingTable(32000, new TreeMap<>());
        List<Op> steps = ((PlanResult.Plan) Planner.plan(desired, empty)).steps();
        assertTimeout(Duration.ofSeconds(30), () -> assertEquals(List.of(), Planner.check(steps, empty, desired)));
        assertTimeout(Duration.ofSeconds(30), () -> assertEquals(desired, Planner.apply(empty, steps).entries()));
    }

    /** Each violation the check finds when the case's planned operations are reordered: step, address, path. */
    private static List<String> violations(String name, UnaryOperator<List<Op>> naive) throws IOException {
        OracleCase c = OracleCase.named(name);
        List<Op> steps = naive.apply(((PlanResult.Plan) c.plan()).steps());
        return Planner.check(steps, c.table(), c.desired()).stream()
                .map(v -> v.step() + " " + v.address() + " " + v.seen().show()).toList();
    }
}
