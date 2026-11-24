package routes.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static routes.model.AnswerTest.forward;
import static routes.model.AnswerTest.hop;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import routes.addr.Ipv4Address;
import routes.addr.Ipv4Prefix;
import routes.plan.Op;
import routes.plan.OpKind;

/** The forwarding table: longest-match lookup, with(op) for each kind, no capacity check, and the Op field rules. */
class ForwardingTableTest {

    private static final Answer DROP = new Answer.Drop();
    private static final Answer TRAP = new Answer.Trap();
    private static final Answer NONE = new Answer.NoRoute();
    private static final Answer ETH1 = forward(hop("192.0.2.1", "eth1"));

    private static Ipv4Prefix p(String text) {
        return Ipv4Prefix.parse(text);
    }

    /** Four entries: the default to eth1, 10.0.0.0/23 to eth3, 10.0.1.0/24 dropped and 203.0.113.7/32 trapped. */
    private static ForwardingTable sample(int capacity) {
        SortedMap<Ipv4Prefix, Answer> entries = new TreeMap<>();
        entries.put(p("0.0.0.0/0"), ETH1);
        entries.put(p("10.0.0.0/23"), forward(hop("192.0.2.3", "eth3")));
        entries.put(p("10.0.1.0/24"), DROP);
        entries.put(p("203.0.113.7/32"), TRAP);
        return new ForwardingTable(capacity, entries);
    }

    /** The matched prefix, or "no prefix", then the described answer. */
    private static String lookup(ForwardingTable table, String address) {
        Match match = table.lookup(Ipv4Address.parse(address));
        return match.prefix().map(Ipv4Prefix::toString).orElse("no prefix") + " " + match.answer().describe();
    }

    @Test
    void aLookupFindsTheLongestPrefixThatContainsTheAddress() {
        ForwardingTable table = sample(8);
        assertEquals("10.0.1.0/24 drop", lookup(table, "10.0.1.0"));
        assertEquals("10.0.1.0/24 drop", lookup(table, "10.0.1.255"));
        assertEquals("10.0.0.0/23 forward via 192.0.2.3 dev eth3", lookup(table, "10.0.0.255"));
        assertEquals("0.0.0.0/0 forward via 192.0.2.1 dev eth1", lookup(table, "10.0.2.0"));
        assertEquals("203.0.113.7/32 trap", lookup(table, "203.0.113.7"));
        assertEquals("0.0.0.0/0 forward via 192.0.2.1 dev eth1", lookup(table, "203.0.113.8"));
    }

    @Test
    void withNoMatchingPrefixTheAnswerIsNone() {
        ForwardingTable table = sample(8).with(new Op(OpKind.DELETE, p("0.0.0.0/0"), NONE, ETH1));
        assertEquals(new Match(Optional.empty(), NONE), table.lookup(Ipv4Address.parse("10.0.2.0")));
        assertEquals("no prefix none", lookup(table, "255.255.255.255"));
        assertEquals("no prefix none", lookup(new ForwardingTable(1, new TreeMap<>()), "0.0.0.0"));
    }

    @Test
    void withAppliesEachKindToANewTableAndLeavesTheOldOneAsItWas() {
        ForwardingTable old = sample(4);
        ForwardingTable added = old.with(new Op(OpKind.ADD, p("10.0.1.128/25"), TRAP, NONE));
        ForwardingTable changed = old.with(new Op(OpKind.CHANGE, p("10.0.1.0/24"), forward(hop("192.0.2.4", "eth4")),
                DROP));
        ForwardingTable deleted = old.with(new Op(OpKind.DELETE, p("10.0.1.0/24"), NONE, DROP));
        assertEquals("10.0.1.128/25 trap", lookup(added, "10.0.1.200"));
        assertEquals("10.0.1.0/24 forward via 192.0.2.4 dev eth4", lookup(changed, "10.0.1.200"));
        assertEquals("10.0.0.0/23 forward via 192.0.2.3 dev eth3", lookup(deleted, "10.0.1.200"));
        assertEquals(List.of(5, 4, 3), List.of(added.size(), changed.size(), deleted.size()));
        assertEquals(List.of(4, 4, 4), List.of(added.capacity(), changed.capacity(), deleted.capacity()));
        assertEquals(sample(4).entries(), old.entries());
    }

    @Test
    void neitherTheConstructorNorWithChecksTheCapacity() {
        ForwardingTable full = sample(1);
        assertEquals(List.of(1, 4), List.of(full.capacity(), full.size()));
        ForwardingTable over = full.with(new Op(OpKind.ADD, p("198.51.100.0/24"), DROP, NONE));
        assertEquals(List.of(1, 5), List.of(over.capacity(), over.size()));
    }

    @Test
    void entriesAreACopyInPrefixOrderThatCannotBeChanged() {
        SortedMap<Ipv4Prefix, Answer> given = new TreeMap<>(Comparator.reverseOrder());
        given.put(p("203.0.113.0/24"), DROP);
        given.put(p("10.0.0.0/8"), TRAP);
        given.put(p("198.51.100.0/24"), ETH1);
        ForwardingTable table = new ForwardingTable(3, given);
        given.clear();
        assertEquals("[10.0.0.0/8, 198.51.100.0/24, 203.0.113.0/24]", table.entries().keySet().toString());
        assertThrows(UnsupportedOperationException.class, () -> table.entries().put(p("10.0.0.0/16"), DROP));
        assertThrows(UnsupportedOperationException.class, () -> table.entries().remove(p("10.0.0.0/8")));
    }

    @Test
    void anOpCarriesNoneOnlyWhereItsKindSays() {
        Ipv4Prefix slash8 = p("10.0.0.0/8");
        assertThrows(IllegalArgumentException.class, () -> new Op(OpKind.ADD, slash8, DROP, TRAP));
        assertThrows(IllegalArgumentException.class, () -> new Op(OpKind.ADD, slash8, NONE, NONE));
        assertThrows(IllegalArgumentException.class, () -> new Op(OpKind.CHANGE, slash8, DROP, NONE));
        assertThrows(IllegalArgumentException.class, () -> new Op(OpKind.CHANGE, slash8, NONE, DROP));
        assertThrows(IllegalArgumentException.class, () -> new Op(OpKind.DELETE, slash8, DROP, DROP));
        assertThrows(IllegalArgumentException.class, () -> new Op(OpKind.DELETE, slash8, NONE, NONE));
    }
}
