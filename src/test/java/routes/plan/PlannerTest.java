package routes.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import routes.addr.Ipv4Address;
import routes.addr.Ipv4Prefix;
import routes.addr.NextHop;
import routes.model.Answer;
import routes.model.ForwardingTable;

/** The plan order and tie rule, the peak against the capacity, apply with no capacity check, and the step check. */
class PlannerTest {

    private static final Answer NONE = new Answer.NoRoute();

    /** Forward via 192.0.2.n dev ethn. */
    private static Answer via(int n) {
        return new Answer.Forward(new TreeSet<>(List.of(new NextHop(Ipv4Address.parse("192.0.2." + n), "eth" + n))));
    }

    /** Entries written as a prefix and the n of via(n), such as "10.0.0.0/8 2". */
    private static SortedMap<Ipv4Prefix, Answer> map(String... entries) {
        SortedMap<Ipv4Prefix, Answer> map = new TreeMap<>();
        for (String entry : entries) {
            String[] parts = entry.split(" ");
            map.put(Ipv4Prefix.parse(parts[0]), via(Integer.parseInt(parts[1])));
        }
        return map;
    }

    /** Two adds, two adds or changes tied at /24, one /8 add, and three deletes, two of them tied at /24. */
    private static PlanResult mixed(int capacity) {
        SortedMap<Ipv4Prefix, Answer> desired = map("0.0.0.0/0 1", "10.0.0.0/8 2", "203.0.113.0/24 1",
                "10.1.0.0/24 2", "10.2.0.0/25 1");
        ForwardingTable table = new ForwardingTable(capacity, map("0.0.0.0/0 1", "10.1.0.0/24 1",
                "198.51.100.0/24 1", "10.3.0.0/24 1", "10.4.0.0/16 1"));
        return Planner.plan(desired, table);
    }

    @Test
    void addsAndChangesGoLongestFirstThenDeletesShortestFirstWithTiesByUnsignedFirstAddress() {
        PlanResult.Plan plan = (PlanResult.Plan) mixed(8);
        assertEquals(List.of("ADD 10.2.0.0/25", "CHANGE 10.1.0.0/24", "ADD 203.0.113.0/24", "ADD 10.0.0.0/8",
                "DELETE 10.4.0.0/16", "DELETE 10.3.0.0/24", "DELETE 198.51.100.0/24"),
                plan.steps().stream().map(op -> op.kind() + " " + op.prefix()).toList());
        assertEquals(new Op(OpKind.CHANGE, Ipv4Prefix.parse("10.1.0.0/24"), via(2), via(1)), plan.steps().get(1));
        assertEquals(new Op(OpKind.DELETE, Ipv4Prefix.parse("10.4.0.0/16"), NONE, via(1)), plan.steps().get(4));
    }

    @Test
    void aPeakEqualToTheCapacityFitsAndOneMoreIsRefusedWithBothNumbers() {
        assertEquals(8, ((PlanResult.Plan) mixed(8)).peak());
        assertEquals(8, ((PlanResult.Plan) mixed(8)).capacity());
        assertEquals(new PlanResult.Refused(8, 7), mixed(7));
    }

    @Test
    void applyNeverChecksTheCapacity() {
        ForwardingTable full = new ForwardingTable(1, map("0.0.0.0/0 1"));
        Op add = new Op(OpKind.ADD, Ipv4Prefix.parse("10.0.0.0/8"), via(2), NONE);
        ForwardingTable after = Planner.apply(full, List.of(add));
        assertEquals(List.of(2, 1), List.of(after.size(), after.capacity()));
        assertEquals(via(2), after.lookup(Ipv4Address.parse("10.0.0.1")).answer());
    }

    @Test
    void theStepCheckNamesEachStepAndAddressThatTookAThirdPath() {
        SortedMap<Ipv4Prefix, Answer> desired = map("0.0.0.0/0 1", "10.7.0.0/25 2", "10.7.0.128/25 2");
        ForwardingTable table = new ForwardingTable(4, map("0.0.0.0/0 1", "10.7.0.0/24 2"));
        List<Op> deletesFirst = List.of(new Op(OpKind.DELETE, Ipv4Prefix.parse("10.7.0.0/24"), NONE, via(2)),
                new Op(OpKind.ADD, Ipv4Prefix.parse("10.7.0.0/25"), via(2), NONE),
                new Op(OpKind.ADD, Ipv4Prefix.parse("10.7.0.128/25"), via(2), NONE));
        List<StepViolation> violations = Planner.check(deletesFirst, table, desired);
        assertEquals(List.of("1 10.7.0.0", "1 10.7.0.127", "1 10.7.0.128", "1 10.7.0.255", "2 10.7.0.128",
                "2 10.7.0.255"), violations.stream().map(v -> v.step() + " " + v.address()).toList());
        assertEquals(new StepViolation(1, Ipv4Address.parse("10.7.0.0"), via(2), via(2), via(1)), violations.get(0));
        PlanResult.Plan plan = (PlanResult.Plan) Planner.plan(desired, table);
        assertEquals(3, plan.steps().size());
        assertEquals(List.of(), Planner.check(plan.steps(), table, desired));
    }
}
