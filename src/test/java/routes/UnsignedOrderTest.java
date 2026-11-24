package routes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import routes.addr.Ipv4Address;
import routes.addr.Ipv4Prefix;
import routes.addr.NextHop;
import routes.model.Answer;
import routes.model.ForwardingTable;
import routes.reconcile.Probes;
import routes.reconcile.Reconciler;

/**
 * Addresses are unsigned 32-bit values (spec criterion 11): 128.0.0.0 and above sort after 10.0.0.0, the address
 * space ends at 255.255.255.255 with no address after it, and the split at 127.255.255.255 and 128.0.0.0 is probed.
 */
class UnsignedOrderTest {

    private static final Answer DROP = new Answer.Drop();
    private static final Answer TRAP = new Answer.Trap();

    @Test
    void addressesPrefixesAndNextHopsSortAsUnsignedValues() {
        assertEquals("[10.0.0.0, 127.255.255.255, 128.0.0.0, 198.51.100.0, 203.0.113.0]", Stream.of("203.0.113.0",
                "198.51.100.0", "128.0.0.0", "127.255.255.255", "10.0.0.0").map(Ipv4Address::parse).sorted().toList()
                .toString());
        assertEquals("[10.0.0.0/8, 10.0.0.0/24, 198.51.100.0/24, 203.0.113.7/32]", Stream.of("203.0.113.7/32",
                "198.51.100.0/24", "10.0.0.0/24", "10.0.0.0/8").map(Ipv4Prefix::parse).sorted().toList().toString());
        // An equal-cost set handed over in reverse order is the same answer. Its next hops are written by unsigned
        // address, then by device name in ASCII order, so eth10 comes before eth2.
        List<NextHop> hops = List.of(new NextHop(Ipv4Address.parse("203.0.113.1"), "eth2"),
                new NextHop(Ipv4Address.parse("10.0.0.1"), "eth9"),
                new NextHop(Ipv4Address.parse("203.0.113.1"), "eth10"));
        TreeSet<NextHop> reversed = new TreeSet<>(Comparator.reverseOrder());
        reversed.addAll(hops);
        assertEquals(new Answer.Forward(new TreeSet<>(hops)), new Answer.Forward(reversed));
        assertEquals("forward via 10.0.0.1 dev eth9 via 203.0.113.1 dev eth10 via 203.0.113.1 dev eth2",
                new Answer.Forward(reversed).describe());
    }

    @Test
    void prefixesEndingAtTheLastAddressHaveNoAddressAfterThemAndHostRoutesWorkAtBothEnds() {
        assertEquals(List.of(Optional.empty()), Stream.of("default", "128.0.0.0/1", "255.255.255.0/24",
                "255.255.255.255/32").map(p -> Ipv4Prefix.parse(p).afterLast()).distinct().toList());
        ForwardingTable hosts = new ForwardingTable(2, new TreeMap<>(Map.of(Ipv4Prefix.parse("0.0.0.0/32"), DROP,
                Ipv4Prefix.parse("255.255.255.255/32"), TRAP)));
        assertEquals("[0.0.0.0, 0.0.0.1, 255.255.255.255]", Probes.of(hosts.entries().keySet(), List.of()).toString());
        assertEquals(List.of(DROP, new Answer.NoRoute(), new Answer.NoRoute(), TRAP), Stream.of("0.0.0.0", "0.0.0.1",
                "255.255.255.254", "255.255.255.255").map(a -> hosts.lookup(Ipv4Address.parse(a)).answer()).toList());
    }

    /** Kernel 10.1.0.0/24 and 203.0.113.0/24, both drop, against a table of 0.0.0.0/1 and 128.0.0.0/1, both trap. */
    @Test
    void theHalvesOfTheSpaceSplitAt128AndTheProbesAndRangesComeOutInUnsignedOrder() {
        SortedMap<Ipv4Prefix, Answer> desired = new TreeMap<>(Map.of(Ipv4Prefix.parse("203.0.113.0/24"), DROP,
                Ipv4Prefix.parse("10.1.0.0/24"), DROP));
        ForwardingTable table = new ForwardingTable(4, new TreeMap<>(Map.of(Ipv4Prefix.parse("128.0.0.0/1"), TRAP,
                Ipv4Prefix.parse("0.0.0.0/1"), TRAP)));
        assertEquals("[0.0.0.0, 10.1.0.0, 10.1.0.255, 10.1.1.0, 127.255.255.255, 128.0.0.0, 203.0.113.0,"
                + " 203.0.113.255, 203.0.114.0, 255.255.255.255]", Probes.of(desired.keySet(),
                table.entries().keySet()).toString());
        assertEquals(List.of("0.0.0.0-10.0.255.255", "10.1.0.0-10.1.0.255", "10.1.1.0-127.255.255.255",
                "128.0.0.0-203.0.112.255", "203.0.113.0-203.0.113.255", "203.0.114.0-255.255.255.255"),
                Reconciler.ranges(desired, table).stream().map(r -> r.first() + "-" + r.last()).toList());
    }
}
