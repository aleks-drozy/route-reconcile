package routes.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import routes.OracleCase;
import routes.addr.Ipv4Address;
import routes.addr.Ipv4Prefix;
import routes.addr.NextHop;
import routes.model.Answer;
import routes.model.ForwardingTable;
import routes.reconcile.Reconciler;

/**
 * The grid layout of spec section 10.1: an entry for each why rule of docs/MODEL.md 6.4, the fallback line, and every
 * committed case within 100 characters a line. Each range is made by Reconciler.ranges from small tables.
 */
class GridPrinterTest {

    private static final String TITLE = ": where the kernel and the switch table send traffic differently";

    /** Per why rule: its name, the kernel's entries, the table's entries, then the grid lines after the header. */
    private static final String[][] RULES = {
        {"rule 1", "10.1.0.0/22 1", "10.1.0.0/24 1",
            "10.1.1.0-10.1.3.255  via 192.0.2.1 eth1 (/22)  no route",
            "                     not in the table"},
        {"rule 2", "10.2.0.0/24 1", "10.2.0.0/23 1",
            "10.2.1.0/24  no route         via 192.0.2.1 eth1 (/23)",
            "             not in the kernel"},
        {"rule 3", "10.3.0.0/24 1, 10.3.0.128/25 2", "10.3.0.0/24 1",
            "10.3.0.128/25  via 192.0.2.2 eth2 (/25)  via 192.0.2.1 eth1 (/24)",
            "               /25 missing from the table, the /24 carries it"},
        {"rule 4", "10.4.0.0/24 1", "10.4.0.0/24 1, 10.4.0.0/25 2",
            "10.4.0.0/25  via 192.0.2.1 eth1 (/24)  via 192.0.2.2 eth2 (/25)",
            "             /25 in the table is not in the kernel"},
        {"rule 5, one hop", "10.5.0.0/24 1 2", "10.5.0.0/24 1",
            "10.5.0.0/24  via 192.0.2.1 eth1, 192.0.2.2 eth2 (/24)  via 192.0.2.1 eth1 (/24)",
            "             equal-cost set is missing 1 next hop"},
        {"rule 5, two hops", "10.5.1.0/24 1 2 3", "10.5.1.0/24 2",
            "10.5.1.0/24  via 192.0.2.1 eth1, 192.0.2.2 eth2, 192.0.2.3 eth3 (/24)  via 192.0.2.2 eth2 (/24)",
            "             equal-cost set is missing 2 next hops"},
        {"rule 6", "10.6.0.0/24 1 2", "10.6.0.0/24 3",
            "10.6.0.0/24  via 192.0.2.1 eth1, 192.0.2.2 eth2 (/24)  via 192.0.2.3 eth3 (/24)",
            "             next hops differ"},
        {"rule 7", "10.7.0.0/24 trap", "10.7.0.0/24 drop",
            "10.7.0.0/24  trap (/24)       drop (/24)",
            "             unreachable programmed as drop"},
    };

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

    /** Entries separated by a comma and a space, each a prefix, a space and an answer(), such as "10.0.0.0/8 1 2". */
    private static SortedMap<Ipv4Prefix, Answer> map(String entries) {
        SortedMap<Ipv4Prefix, Answer> map = new TreeMap<>();
        for (String entry : entries.split(", ")) {
            String[] parts = entry.split(" ", 2);
            map.put(Ipv4Prefix.parse(parts[0]), answer(parts[1]));
        }
        return map;
    }

    /** The lines of the grid of case t, for the kernel's entries and the table's entries. */
    private static List<String> grid(String kernel, String table) {
        String text = GridPrinter.grid("t", Reconciler.ranges(map(kernel), new ForwardingTable(100, map(table))));
        return text.lines().toList();
    }

    @TestFactory
    List<DynamicTest> eachWhyRuleGivesItsEntryWithTheWhyUnderTheKernelColumn() {
        List<DynamicTest> tests = new ArrayList<>();
        for (String[] rule : RULES) {
            List<String> entries = List.of(rule).subList(3, rule.length);
            tests.add(dynamicTest(rule[0], () -> assertEquals(entries, grid(rule[1], rule[2]).stream().skip(2)
                    .toList())));
        }
        return tests;
    }

    @Test
    void anEntryLineOver100CharactersPutsItsTableCellOnALineOfItsOwn() {
        // Entry line 1 would be 13 + 44 + 44 = 101 characters, so the table cell moves under the kernel column.
        assertEquals(List.of("t" + TITLE, "addresses    kernel sends it                             table sends it",
                "10.0.0.0/24  via 192.0.2.1 eth1, 192.0.2.10 eth10 (/24)",
                "             via 192.0.2.11 eth11, 192.0.2.12 eth12 (/24)",
                "             next hops differ"), grid("10.0.0.0/24 1 10", "10.0.0.0/24 11 12"));
    }

    @Test
    void everyCommittedCasePrintsAtMost100CharactersALineAndNoTrailingSpace() throws IOException {
        for (OracleCase c : OracleCase.all()) {
            String grid = GridPrinter.grid(c.name(), Reconciler.ranges(c.desired(), c.table()));
            for (String line : (grid + PlanPrinter.plan(c.plan())).split("\n")) {
                assertTrue(line.length() <= 100 && !line.endsWith(" "), c.name() + ": [" + line + "]");
            }
        }
    }
}
