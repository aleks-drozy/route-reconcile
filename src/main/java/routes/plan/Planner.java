package routes.plan;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeSet;
import routes.addr.Ipv4Address;
import routes.addr.Ipv4Prefix;
import routes.model.Answer;
import routes.model.ForwardingTable;
import routes.reconcile.PrefixDiff;
import routes.reconcile.Probes;
import routes.reconcile.Reconciler;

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
     * Applies the steps one at a time to the starting table and, after each step, looks up every probe. A probe whose
     * answer is then neither its old answer (in the starting table) nor its new one (in the desired table) is a
     * violation naming the step and the address. Any order of steps can be checked; an empty list means none found.
     */
    public static List<StepViolation> check(List<Op> steps, ForwardingTable actual,
            SortedMap<Ipv4Prefix, Answer> desired) {
        ForwardingTable kernel = new ForwardingTable(desired.size(), desired);
        // The steps' own prefixes join the probe set, so a step with a prefix from neither table is covered too.
        TreeSet<Ipv4Prefix> wanted = new TreeSet<>(desired.keySet());
        steps.forEach(op -> wanted.add(op.prefix()));
        SortedSet<Ipv4Address> probes = Probes.of(wanted, actual.entries().keySet());
        List<StepViolation> violations = new ArrayList<>();
        ForwardingTable table = actual;
        for (int i = 0; i < steps.size(); i++) {
            table = table.with(steps.get(i));
            for (Ipv4Address probe : probes) {
                Answer oldAnswer = actual.lookup(probe).answer();
                Answer newAnswer = kernel.lookup(probe).answer();
                Answer seen = table.lookup(probe).answer();
                if (!seen.equals(oldAnswer) && !seen.equals(newAnswer)) {
                    violations.add(new StepViolation(i + 1, probe, oldAnswer, newAnswer, seen));
                }
            }
        }
        return violations;
    }

    /** The table after every step, applied in order with ForwardingTable.with. Capacity is never checked here. */
    public static ForwardingTable apply(ForwardingTable table, List<Op> steps) {
        ForwardingTable result = table;
        for (Op op : steps) {
            result = result.with(op);
        }
        return result;
    }
}
