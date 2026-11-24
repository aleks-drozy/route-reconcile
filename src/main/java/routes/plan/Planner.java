package routes.plan;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;
import routes.addr.Ipv4Address;
import routes.addr.Ipv4Prefix;
import routes.model.Answer;
import routes.model.ForwardingTable;
import routes.reconcile.PrefixDiff;
import routes.reconcile.Probes;
import routes.reconcile.Reconciler;
import routes.trie.LpmTrie;

/**
 * The plan of docs/MODEL.md section 7: one operation per prefix difference, in the order of docs/ASSUMPTIONS.md
 * entry 8; the step check of section 7.4; and apply, one operation at a time.
 */
public final class Planner {

    private static final Comparator<Op> BY_LENGTH = Comparator.comparingInt(op -> op.prefix().length());
    private static final Comparator<Op> BY_FIRST_ADDRESS = Comparator.comparing(op -> op.prefix().first());

    private Planner() {
    }

    /**
     * ADD for each MISSING prefix and CHANGE for each DIFFERENT one, longest prefix first; then DELETE for each EXTRA
     * prefix, shortest first; ties by first address in unsigned order. The peak table use is the number of distinct
     * prefixes in either table. This is the only place that compares it with the capacity: a peak greater than the
     * capacity is refused, and a peak equal to it fits.
     */
    public static PlanResult plan(SortedMap<Ipv4Prefix, Answer> desired, ForwardingTable actual) {
        TreeSet<Ipv4Prefix> either = new TreeSet<>(desired.keySet());
        either.addAll(actual.entries().keySet());
        int peak = either.size();
        if (peak > actual.capacity()) {
            return new PlanResult.Refused(peak, actual.capacity());
        }
        List<Op> addsAndChanges = new ArrayList<>();
        List<Op> deletes = new ArrayList<>();
        for (PrefixDiff diff : Reconciler.prefixDiffs(desired, actual)) {
            OpKind kind = switch (diff.kind()) {
                case MISSING -> OpKind.ADD;
                case DIFFERENT -> OpKind.CHANGE;
                case EXTRA -> OpKind.DELETE;
            };
            // The diff's two answers are already the op's: the side without the prefix has none.
            Op op = new Op(kind, diff.prefix(), diff.kernel(), diff.table());
            if (kind == OpKind.DELETE) {
                deletes.add(op);
            } else {
                addsAndChanges.add(op);
            }
        }
        addsAndChanges.sort(BY_LENGTH.reversed().thenComparing(BY_FIRST_ADDRESS));
        deletes.sort(BY_LENGTH.thenComparing(BY_FIRST_ADDRESS));
        List<Op> steps = new ArrayList<>(addsAndChanges);
        steps.addAll(deletes);
        return new PlanResult.Plan(steps, peak, actual.capacity());
    }

    /**
     * Applies the steps one at a time to the starting table, and after each step knows every probe's answer. A probe
     * whose answer is then neither its old answer (in the starting table) nor its new one (in the desired table) is a
     * violation naming the step and the address, and it is named again after every later step until its answer is
     * allowed again. Any order of steps can be checked; an empty list means none found.
     *
     * <p>A step changes the match only of addresses inside its own prefix. So after each step only the probes inside
     * that prefix are looked up again, and every other probe keeps the answer it had. The old and new answers of each
     * probe are looked up once, before the first step.
     */
    public static List<StepViolation> check(List<Op> steps, ForwardingTable actual,
            SortedMap<Ipv4Prefix, Answer> desired) {
        ForwardingTable desiredTable = new ForwardingTable(desired.size(), desired);
        // The steps' own prefixes join the probe set, so a step with a prefix from neither table is covered too.
        TreeSet<Ipv4Prefix> probePrefixes = new TreeSet<>(desired.keySet());
        steps.forEach(op -> probePrefixes.add(op.prefix()));
        // Each probe with its two allowed answers: the old one, then the new one.
        TreeMap<Ipv4Address, List<Answer>> allowed = new TreeMap<>();
        for (Ipv4Address probe : Probes.of(probePrefixes, actual.entries().keySet())) {
            allowed.put(probe, List.of(actual.lookup(probe).answer(), desiredTable.lookup(probe).answer()));
        }
        LpmTrie<Answer> table = new LpmTrie<>();
        actual.entries().forEach(table::put);
        // The probes on a third path after the latest step, each with the answer it got there.
        TreeMap<Ipv4Address, Answer> thirdPath = new TreeMap<>();
        List<StepViolation> violations = new ArrayList<>();
        for (int i = 0; i < steps.size(); i++) {
            Op op = steps.get(i);
            if (op.kind() == OpKind.DELETE) {
                table.remove(op.prefix());
            } else {
                table.put(op.prefix(), op.answer());
            }
            for (Ipv4Address probe : allowed.subMap(op.prefix().first(), true, op.prefix().last(), true).keySet()) {
                Answer seen = table.longestMatch(probe).map(found -> found.getValue()).orElse(new Answer.NoRoute());
                // compute takes the probe off the map when the function gives null: its answer is allowed again
                thirdPath.compute(probe, (address, earlier) -> allowed.get(address).contains(seen) ? null : seen);
            }
            int step = i + 1;
            thirdPath.forEach((probe, seen) -> violations.add(new StepViolation(step, probe, allowed.get(probe).get(0),
                    allowed.get(probe).get(1), seen)));
        }
        return violations;
    }

    /**
     * The table after every step, applied in order to one copy of the entries: ADD and CHANGE put the prefix with the
     * op's answer, DELETE removes the prefix. ForwardingTable.with is this for one op. Capacity is never checked here.
     */
    public static ForwardingTable apply(ForwardingTable table, List<Op> steps) {
        TreeMap<Ipv4Prefix, Answer> entries = new TreeMap<>(table.entries());
        // compute removes the prefix when the function gives null, which is what a delete does
        steps.forEach(op -> entries.compute(op.prefix(), (p, was) -> op.kind() == OpKind.DELETE ? null : op.answer()));
        return new ForwardingTable(table.capacity(), entries);
    }
}
