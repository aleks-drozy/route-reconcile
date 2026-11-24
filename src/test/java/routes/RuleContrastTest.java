package routes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import routes.addr.Ipv4Address;
import routes.addr.Ipv4Prefix;
import routes.model.Answer;
import routes.model.ForwardingTable;
import routes.model.KernelRoute;
import routes.plan.Op;
import routes.plan.OpKind;
import routes.plan.PlanResult;
import routes.plan.Planner;
import routes.reconcile.KernelRoutes;
import routes.reconcile.Reconciler;

/**
 * The six rule contrasts of spec section 11, each on its committed case: the model's rule gives one result, and a
 * plausible wrong rule, written here in a few lines of test code, gives another.
 */
class RuleContrastTest {

    @Test
    void aFirstMatchLookupGivesAnotherAnswerOnQuietMisroute() throws IOException {
        OracleCase c = OracleCase.named("quiet-misroute");
        Ipv4Address address = Reconciler.ranges(c.desired(), c.table()).get(0).first();
        // In prefix order a prefix comes before the longer prefixes inside it, so the first match is the shortest.
        Answer firstMatch = c.desired().entrySet().stream().filter(e -> e.getKey().contains(address)).findFirst()
                .orElseThrow().getValue();
        assertNotEquals(new ForwardingTable(1, c.desired()).lookup(address).answer(), firstMatch);
        assertEquals(c.table().lookup(address).answer(), firstMatch);
    }

    @Test
    void choosingTheHighestMetricHidesTheDisagreementOnLowestMetric() throws IOException {
        OracleCase c = OracleCase.named("lowest-metric");
        TreeMap<Ipv4Prefix, KernelRoute> highest = new TreeMap<>();
        for (KernelRoute route : c.routes()) {
            highest.merge(route.prefix(), route, (a, b) -> a.metric() > b.metric() ? a : b);
        }
        assertEquals(1, Reconciler.ranges(c.desired(), c.table()).size());
        assertEquals(List.of(), Reconciler.ranges(KernelRoutes.desired(List.copyOf(highest.values())), c.table()));
    }

    @Test
    void comparingNextHopsAsWrittenListsReportsADifferenceOnEqualCostOrder() throws IOException {
        OracleCase c = OracleCase.named("equal-cost-order");
        for (Ipv4Prefix prefix : c.desired().keySet()) {
            List<String> kernel = hopsAsWritten("kernel.txt", prefix);
            List<String> table = hopsAsWritten("table.txt", prefix);
            assertNotEquals(kernel, table);
            assertEquals(new TreeSet<>(kernel), new TreeSet<>(table));
        }
        assertEquals(List.of(), Reconciler.prefixDiffs(c.desired(), c.table()));
    }

    @Test
    void mappingUnreachableToDropAsWellHidesOneRangeOnBlackholeVsUnreachable() throws IOException {
        OracleCase c = OracleCase.named("blackhole-vs-unreachable");
        // Only an unreachable route gives trap, so turning trap into drop maps both route types to drop.
        SortedMap<Ipv4Prefix, Answer> bothDrop = new TreeMap<>();
        c.desired().forEach((prefix, answer) -> bothDrop.put(prefix, answer instanceof Answer.Trap
                ? new Answer.Drop() : answer));
        assertEquals(2, Reconciler.ranges(c.desired(), c.table()).size());
        assertEquals(1, Reconciler.ranges(bothDrop, c.table()).size());
    }

    @Test
    void aTrafficOnlyComparisonWouldPlanNothingOnHarmlessExtra() throws IOException {
        OracleCase c = OracleCase.named("harmless-extra");
        // No address goes a different way, so a plan built from the ranges alone would have no step.
        assertEquals(List.of(), Reconciler.ranges(c.desired(), c.table()));
        List<Op> steps = ((PlanResult.Plan) c.plan()).steps();
        assertEquals(List.of(OpKind.DELETE), steps.stream().map(Op::kind).toList());
    }

    @Test
    void raisingTheCapacityByOneLetsTableTooSmallPlan() throws IOException {
        OracleCase c = OracleCase.named("table-too-small");
        PlanResult.Refused refused = (PlanResult.Refused) c.plan();
        assertEquals(refused.capacity() + 1, refused.peak());
        ForwardingTable bigger = new ForwardingTable(refused.capacity() + 1, c.table().entries());
        PlanResult.Plan plan = (PlanResult.Plan) Planner.plan(c.desired(), bigger);
        assertEquals(List.of(refused.peak(), refused.peak()), List.of(plan.peak(), plan.capacity()));
        assertEquals(List.of(OpKind.ADD, OpKind.DELETE), plan.steps().stream().map(Op::kind).toList());
    }

    /** The next hops on the prefix's line of the equal-cost-order file, as "A D" each, in written order. */
    private static List<String> hopsAsWritten(String file, Ipv4Prefix prefix) throws IOException {
        for (String line : Files.readAllLines(Path.of("cases", "equal-cost-order", file), StandardCharsets.UTF_8)) {
            if (line.startsWith(prefix + " ")) {
                // "P nexthop via A dev D nexthop via ..." or "P forward via A dev D via ..." both become "A D", ...
                String hops = line.substring(line.indexOf(" via ") + 5).replace(" nexthop", "").replace(" dev", "");
                return List.of(hops.split(" via "));
            }
        }
        throw new AssertionError(prefix + " is not on a line of " + file);
    }
}
