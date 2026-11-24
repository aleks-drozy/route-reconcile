package routes.reconcile;

import java.util.ArrayList;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeSet;
import routes.addr.Ipv4Address;
import routes.addr.Ipv4Prefix;
import routes.model.Answer;
import routes.model.ForwardingTable;
import routes.model.Match;

/**
 * The two comparisons of docs/MODEL.md section 6: prefix by prefix (6.1), and address by address as disagreement
 * ranges with their why text (6.3 and 6.4).
 */
public final class Reconciler {

    private static final Answer NONE = new Answer.NoRoute();

    private Reconciler() {
    }

    /** Every prefix in either table whose two answers differ, sorted by first address and then length. */
    public static List<PrefixDiff> prefixDiffs(SortedMap<Ipv4Prefix, Answer> desired, ForwardingTable actual) {
        TreeSet<Ipv4Prefix> prefixes = new TreeSet<>(desired.keySet());
        prefixes.addAll(actual.entries().keySet());
        List<PrefixDiff> diffs = new ArrayList<>();
        for (Ipv4Prefix prefix : prefixes) {
            Answer kernel = desired.getOrDefault(prefix, NONE);
            Answer table = actual.entries().getOrDefault(prefix, NONE);
            if (!desired.containsKey(prefix)) {
                diffs.add(new PrefixDiff(prefix, PrefixDiff.Kind.EXTRA, kernel, table));
            } else if (!actual.entries().containsKey(prefix)) {
                diffs.add(new PrefixDiff(prefix, PrefixDiff.Kind.MISSING, kernel, table));
            } else if (!kernel.equals(table)) {
                diffs.add(new PrefixDiff(prefix, PrefixDiff.Kind.DIFFERENT, kernel, table));
            }
        }
        return diffs;
    }

    /**
     * The disagreement ranges, in address order. Each probe starts a stretch of addresses that ends just before the
     * next probe, and every address of one stretch has the same match on each side (docs/MODEL.md 6.2). Neighbouring
     * stretches with the same two matches join into one run, so a run ends where either matched prefix changes, even
     * when both answers stay the same. A run whose two answers differ is a range.
     */
    public static List<DisagreementRange> ranges(SortedMap<Ipv4Prefix, Answer> desired, ForwardingTable actual) {
        // The desired table is looked up the same way as the switch table; its capacity is never used.
        ForwardingTable desiredTable = new ForwardingTable(desired.size(), desired);
        List<Ipv4Address> probes = new ArrayList<>(Probes.of(desired.keySet(), actual.entries().keySet()));
        List<DisagreementRange> ranges = new ArrayList<>();
        int start = 0;
        while (start < probes.size()) {
            Match k = desiredTable.lookup(probes.get(start));
            Match t = actual.lookup(probes.get(start));
            int next = start + 1;
            while (next < probes.size() && k.equals(desiredTable.lookup(probes.get(next)))
                    && t.equals(actual.lookup(probes.get(next)))) {
                next++;
            }
            if (!k.answer().equals(t.answer())) {
                long last = next < probes.size() ? probes.get(next).value() - 1 : Ipv4Address.MAX;
                ranges.add(new DisagreementRange(probes.get(start), new Ipv4Address(last), k, t, why(k, t)));
            }
            start = next;
        }
        return ranges;
    }

    /** The first of the seven rules of docs/MODEL.md section 6.4 that applies, K the kernel's match, T the table's. */
    private static String why(Match kernel, Match table) {
        // The second half of rule 1 mirrors docs/MODEL.md 6.4 and always holds here: when both answers are none they
        // are equal, so the run is not a range and this method is never called for it.
        if (table.prefix().isEmpty() && !kernel.answer().equals(NONE)) {
            return "not in the table";
        }
        if (kernel.prefix().isEmpty()) {
            return "not in the kernel";
        }
        int k = kernel.prefix().get().length();
        int t = table.prefix().get().length();
        if (k > t) {
            return "/" + k + " missing from the table, the /" + t + " carries it";
        }
        if (t > k) {
            return "/" + t + " in the table is not in the kernel";
        }
        // Both prefixes contain the same address and have the same length, so they are the same prefix.
        if (kernel.answer() instanceof Answer.Forward want && table.answer() instanceof Answer.Forward got) {
            int missing = want.hops().size() - got.hops().size();
            if (missing > 0 && want.hops().containsAll(got.hops())) {
                return "equal-cost set is missing " + missing + (missing == 1 ? " next hop" : " next hops");
            }
            return "next hops differ";
        }
        return kernelWord(kernel.answer()) + " programmed as " + action(table.answer());
    }

    /** The type of the kernel route an answer came from: unicast for forward, blackhole for drop, else unreachable. */
    private static String kernelWord(Answer answer) {
        if (answer instanceof Answer.Forward) {
            return "unicast";
        }
        return answer instanceof Answer.Drop ? "blackhole" : "unreachable";
    }

    /** The table action: forward, drop or trap. */
    private static String action(Answer answer) {
        return answer instanceof Answer.Forward ? "forward" : answer.describe();
    }
}
