package routes.reconcile;

import static org.junit.jupiter.api.Assertions.assertEquals;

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

/** Ranges that split where a matched prefix changes although both answers stay the same (docs/MODEL.md 6.3). */
class ReconcilerTest {

    /** Entries written as a prefix and n, such as "10.0.0.0/24 1": forward via 192.0.2.n dev ethn. */
    private static SortedMap<Ipv4Prefix, Answer> map(String... entries) {
        SortedMap<Ipv4Prefix, Answer> map = new TreeMap<>();
        for (String entry : entries) {
            String[] parts = entry.split(" ");
            NextHop hop = new NextHop(Ipv4Address.parse("192.0.2." + parts[1]), "eth" + parts[1]);
            map.put(Ipv4Prefix.parse(parts[0]), new Answer.Forward(new TreeSet<>(List.of(hop))));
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
}
