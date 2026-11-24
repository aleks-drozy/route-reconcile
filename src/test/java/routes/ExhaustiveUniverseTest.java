package routes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import routes.addr.Ipv4Address;
import routes.addr.Ipv4Prefix;
import routes.model.Answer;
import routes.model.ForwardingTable;
import routes.plan.Op;
import routes.plan.OpKind;
import routes.plan.PlanResult;
import routes.plan.Planner;
import routes.reconcile.Reconciler;

/**
 * Spec criterion 8, by brute force rather than through the probes. In a /20 below 128.0.0.0 and one above it, each
 * seeded pair from TablePairs has all 4,096 addresses looked up three ways: the addresses whose two answers differ
 * are the union of the reported ranges; at every plan step every address has its old or its new answer; after the
 * plan every address agrees. The same operations in the two naive orders must take a third path at the steps the
 * probe-based step check names, no more and no fewer. Outside the universe only a default route can match, so every
 * address there has the answers of 0.0.0.0, and no address there can take a third path.
 */
class ExhaustiveUniverseTest {

    private static final int SIZE = 4096;
    private final Answer[] oldAnswer = new Answer[SIZE];
    private final Answer[] newAnswer = new Answer[SIZE];
    private long base;

    @ParameterizedTest
    @CsvSource({"10.20.0.0/20, 21", "192.0.0.0/20, 22"})
    void everyAddressInTheUniverseIsCheckedThreeWays(String universe, long seed) {
        base = Ipv4Prefix.parse(universe).first().value();
        java.util.Random random = new java.util.Random(seed);
        int[] seen = new int[4];
        for (int run = 1; run <= 100; run++) {
            TablePairs pair = TablePairs.next(Ipv4Prefix.parse(universe), random);
            ForwardingTable kernel = new ForwardingTable(1, pair.desired());
            for (int i = 0; i < SIZE; i++) {
                oldAnswer[i] = pair.table().lookup(at(i)).answer();
                newAnswer[i] = kernel.lookup(at(i)).answer();
            }
            var ranges = Reconciler.ranges(pair.desired(), pair.table());
            assertTrue(IntStream.range(1, ranges.size()).allMatch(r -> ranges.get(r - 1).last().value()
                    < ranges.get(r).first().value()), "ranges overlap or are out of order in run " + run);
            long outside = ranges.stream().mapToLong(r -> r.last().value() - r.first().value() + 1).sum();
            for (int i = 0; i < SIZE; i++) {
                long a = base + i;
                boolean inRange = ranges.stream().anyMatch(r -> r.first().value() <= a && a <= r.last().value());
                assertEquals(!oldAnswer[i].equals(newAnswer[i]), inRange, "run " + run + " " + at(i));
                outside -= inRange ? 1 : 0;
            }
            Ipv4Address zero = new Ipv4Address(0);
            boolean differsOutside = !kernel.lookup(zero).answer().equals(pair.table().lookup(zero).answer());
            assertEquals(differsOutside ? Ipv4Address.MAX + 1 - SIZE : 0, outside, "run " + run);
            List<Op> steps = ((PlanResult.Plan) Planner.plan(pair.desired(), pair.table())).steps();
            assertEquals(List.of(), thirdPathSteps(pair.table(), steps), "run " + run);
            ForwardingTable after = Planner.apply(pair.table(), steps);
            assertTrue(IntStream.range(0, SIZE).allMatch(i -> after.lookup(at(i)).answer().equals(newAnswer[i])));
            List<List<Op>> naive = List.of(DeletesFirstPlanner.order(steps), ShortestFirstPlanner.order(steps));
            for (int n = 0; n < 2; n++) {
                List<Integer> found = thirdPathSteps(pair.table(), naive.get(n));
                assertEquals(found, Planner.check(naive.get(n), pair.table(), pair.desired()).stream()
                        .map(v -> v.step()).distinct().toList(), "run " + run + ", naive order " + n);
                seen[n] += found.isEmpty() ? 0 : 1;
            }
            seen[2] += ranges.isEmpty() ? 0 : 1;
            seen[3] += steps.stream().filter(op -> op.kind() == OpKind.DELETE).map(op -> op.prefix().length())
                    .distinct().count() > 1 ? 1 : 0;
        }
        assertTrue(seen[0] > 0 && seen[1] > 0 && seen[2] > 50 && seen[3] > 0, java.util.Arrays.toString(seen));
        System.out.println("ExhaustiveUniverseTest " + universe + ": no violation found in 100 seeded runs, all 100"
                + " of them used randomness, " + SIZE + " addresses each; " + seen[2] + " runs had a disagreement and "
                + seen[3] + " deleted prefixes of two or more lengths; the deletes-first and shortest-first orders"
                + " took a third path in " + seen[0] + " and " + seen[1] + " runs, at the steps the step check named");
    }

    private Ipv4Address at(int i) {
        return new Ipv4Address(base + i);
    }

    /** The steps after which some address of the universe has neither its old nor its new answer, one by one. */
    private List<Integer> thirdPathSteps(ForwardingTable table, List<Op> steps) {
        return IntStream.rangeClosed(1, steps.size()).filter(s -> {
            ForwardingTable now = Planner.apply(table, steps.subList(0, s));
            return IntStream.range(0, SIZE).anyMatch(i -> !List.of(oldAnswer[i], newAnswer[i])
                    .contains(now.lookup(at(i)).answer()));
        }).boxed().toList();
    }
}
