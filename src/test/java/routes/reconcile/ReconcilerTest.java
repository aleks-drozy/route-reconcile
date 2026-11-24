package routes.reconcile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static routes.reconcile.PrefixDiff.Kind.DIFFERENT;
import static routes.reconcile.PrefixDiff.Kind.EXTRA;
import static routes.reconcile.PrefixDiff.Kind.MISSING;

import java.util.ArrayList;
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

/** Prefix differences, ranges that split where a matched prefix changes, the seven why rules, and the probe set. */
class ReconcilerTest {

    private static final Answer NONE = new Answer.NoRoute();

    /** drop, trap, or forward with a next hop via 192.0.2.n dev ethn for each n in the text, such as "1 2". */
    private static Answer answer(String text) {
        if (text.equals("drop") || text.equals("trap")) {
            return text.equals("drop") ? new Answer.Drop() : new Answer.Trap();
        }
        TreeSet<NextHop> hops = new TreeSet<>();
        for (String n : text.split(" ")) {
            hops.add(new NextHop(Ipv4Address.parse("192.0.2." + n), "eth" + n));
        }
        return new Answer.Forward(hops);
    }

    /** Entries written as a prefix, a space and an answer(), such as "10.0.0.0/24 1 2". */
    private static SortedMap<Ipv4Prefix, Answer> map(String... entries) {
        SortedMap<Ipv4Prefix, Answer> map = new TreeMap<>();
        for (String entry : entries) {
            String[] parts = entry.split(" ", 2);
            map.put(Ipv4Prefix.parse(parts[0]), answer(parts[1]));
        }
        return map;
    }

    private static ForwardingTable table(String... entries) {
        return new ForwardingTable(100, map(entries));
    }

    /** Each range as FIRST LAST, then the kernel's matched prefix and the table's. */
    private static List<String> runs(SortedMap<Ipv4Prefix, Answer> desired, ForwardingTable table) {
        List<String> runs = new ArrayList<>();
        for (DisagreementRange r : Reconciler.ranges(desired, table)) {
            runs.add(r.first() + " " + r.last() + " " + r.kernel().prefix().orElseThrow() + " "
                    + r.table().prefix().orElseThrow());
        }
        return runs;
    }

    @Test
    void eachPrefixWhoseAnswersDifferIsListedWithBothAnswers() {
        SortedMap<Ipv4Prefix, Answer> desired = map("10.0.0.0/24 1", "10.0.1.0/24 1", "10.0.3.0/24 1 2");
        ForwardingTable table = table("10.0.1.0/24 2", "10.0.2.0/24 drop", "10.0.3.0/24 2 1");
        assertEquals(List.of(new PrefixDiff(Ipv4Prefix.parse("10.0.0.0/24"), MISSING, answer("1"), NONE),
                new PrefixDiff(Ipv4Prefix.parse("10.0.1.0/24"), DIFFERENT, answer("1"), answer("2")),
                new PrefixDiff(Ipv4Prefix.parse("10.0.2.0/24"), EXTRA, NONE, answer("drop"))),
                Reconciler.prefixDiffs(desired, table));
        assertEquals(List.of(), Reconciler.prefixDiffs(map(), table()));
        assertEquals(List.of(), Reconciler.ranges(map(), table()));
    }

    @Test
    void aRunSplitsWhereTheKernelsMatchedPrefixChangesThoughBothAnswersStayTheSame() {
        SortedMap<Ipv4Prefix, Answer> desired = map("0.0.0.0/0 1", "10.0.0.0/8 2", "10.8.0.0/16 2");
        assertEquals(List.of("10.0.0.0 10.7.255.255 10.0.0.0/8 0.0.0.0/0",
                "10.8.0.0 10.8.255.255 10.8.0.0/16 0.0.0.0/0", "10.9.0.0 10.255.255.255 10.0.0.0/8 0.0.0.0/0"),
                runs(desired, table("0.0.0.0/0 1")));
    }

    @Test
    void aRunSplitsWhereTheTablesMatchedPrefixChangesThoughBothAnswersStayTheSame() {
        ForwardingTable table = table("10.0.0.0/24 1", "10.0.1.0/24 1");
        assertEquals(List.of("10.0.0.0 10.0.0.255 10.0.0.0/23 10.0.0.0/24",
                "10.0.1.0 10.0.1.255 10.0.0.0/23 10.0.1.0/24"), runs(map("10.0.0.0/23 2"), table));
    }

    @Test
    void theWhyTextComesFromTheFirstOfTheSevenRulesThatApplies() {
        SortedMap<Ipv4Prefix, Answer> desired = map("10.1.0.0/24 1", "10.3.0.0/24 1", "10.3.0.128/25 2",
                "10.4.0.0/24 1", "10.5.0.0/24 1 2", "10.5.1.0/24 1 2 3", "10.6.0.0/24 1", "10.6.1.0/24 1",
                "10.7.0.0/24 trap", "10.7.1.0/24 1", "10.7.2.0/24 drop");
        ForwardingTable table = table("10.2.0.0/24 1", "10.3.0.0/24 1", "10.4.0.0/24 1", "10.4.0.0/25 2",
                "10.5.0.0/24 1", "10.5.1.0/24 2", "10.6.0.0/24 2", "10.6.1.0/24 1 2", "10.7.0.0/24 drop",
                "10.7.1.0/24 trap", "10.7.2.0/24 1");
        assertEquals(List.of("10.1.0.0 not in the table", "10.2.0.0 not in the kernel",
                "10.3.0.128 /25 missing from the table, the /24 carries it",
                "10.4.0.0 /25 in the table is not in the kernel",
                "10.5.0.0 equal-cost set is missing 1 next hop", "10.5.1.0 equal-cost set is missing 2 next hops",
                "10.6.0.0 next hops differ", "10.6.1.0 next hops differ", "10.7.0.0 unreachable programmed as drop",
                "10.7.1.0 unicast programmed as trap", "10.7.2.0 blackhole programmed as forward"),
                Reconciler.ranges(desired, table).stream().map(r -> r.first() + " " + r.why()).toList());
    }

    @Test
    void theProbeSetHoldsZeroAndNoAddressAfter255255255255() {
        assertEquals(List.of("0.0.0.0", "10.0.0.0", "10.255.255.255", "11.0.0.0"), Probes.of(List.of(),
                List.of(Ipv4Prefix.parse("10.0.0.0/8"))).stream().map(Ipv4Address::toString).toList());
        List<Ipv4Prefix> both = List.of(Ipv4Prefix.parse("0.0.0.0/0"), Ipv4Prefix.parse("0.0.0.0/1"));
        assertEquals(List.of("0.0.0.0", "127.255.255.255", "128.0.0.0", "255.255.255.255"), Probes.of(both,
                List.of(Ipv4Prefix.parse("255.255.255.255/32"))).stream().map(Ipv4Address::toString).toList());
    }
}
