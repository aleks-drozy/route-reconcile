package routes.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import routes.addr.Ipv4Address;
import routes.addr.Ipv4Prefix;
import routes.addr.NextHop;

/** The four answers and their two written forms (docs/MODEL.md section 3), and the rule of a Match. */
class AnswerTest {

    static NextHop hop(String via, String dev) {
        return new NextHop(Ipv4Address.parse(via), dev);
    }

    static Answer.Forward forward(NextHop... hops) {
        return new Answer.Forward(new TreeSet<>(List.of(hops)));
    }

    @Test
    void eachAnswerHasItsDescribedFormAndItsShownForm() {
        Answer two = forward(hop("192.0.2.2", "eth2"), hop("192.0.2.1", "eth1"));
        assertEquals("forward via 192.0.2.1 dev eth1 via 192.0.2.2 dev eth2", two.describe());
        assertEquals("via 192.0.2.1 eth1, 192.0.2.2 eth2", two.show());
        Answer one = forward(hop("192.0.2.4", "eth4"));
        assertEquals("forward via 192.0.2.4 dev eth4", one.describe());
        assertEquals("via 192.0.2.4 eth4", one.show());
        List<Answer> others = List.of(new Answer.Drop(), new Answer.Trap(), new Answer.NoRoute());
        assertEquals(List.of("drop", "trap", "none"), others.stream().map(Answer::describe).toList());
        assertEquals(List.of("drop", "trap", "no route"), others.stream().map(Answer::show).toList());
    }

    @Test
    void nextHopsSortByUnsignedAddressThenDeviceWhateverOrderTheyCameIn() {
        SortedSet<NextHop> reversed = new TreeSet<>(Comparator.reverseOrder());
        reversed.addAll(List.of(hop("10.0.0.1", "eth9"), hop("203.0.113.1", "eth2"), hop("203.0.113.1", "eth10")));
        Answer.Forward answer = new Answer.Forward(reversed);
        assertEquals("forward via 10.0.0.1 dev eth9 via 203.0.113.1 dev eth10 via 203.0.113.1 dev eth2",
                answer.describe());
        assertEquals("via 10.0.0.1 eth9, 203.0.113.1 eth10, 203.0.113.1 eth2", answer.show());
        assertEquals(forward(hop("203.0.113.1", "eth2"), hop("203.0.113.1", "eth10"), hop("10.0.0.1", "eth9")), answer);
    }

    @Test
    void setsAreEqualInAnyOrderAndANextHopNeedsBothPartsEqual() {
        Answer a = forward(hop("192.0.2.1", "eth1"), hop("192.0.2.2", "eth2"));
        Answer b = forward(hop("192.0.2.2", "eth2"), hop("192.0.2.1", "eth1"));
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, forward(hop("192.0.2.1", "eth1")), "a strict subset is a different set");
        assertNotEquals(forward(hop("192.0.2.5", "eth1")), forward(hop("192.0.2.5", "eth2")));
        assertEquals(new Answer.Drop(), new Answer.Drop());
        assertNotEquals(new Answer.Drop(), new Answer.Trap());
    }

    @Test
    void aForwardNeedsAHopAndItsSetCannotBeChanged() {
        assertThrows(IllegalArgumentException.class, () -> new Answer.Forward(new TreeSet<>()));
        TreeSet<NextHop> given = new TreeSet<>(List.of(hop("192.0.2.1", "eth1")));
        Answer.Forward answer = new Answer.Forward(given);
        given.add(hop("192.0.2.2", "eth2"));
        assertEquals("forward via 192.0.2.1 dev eth1", answer.describe(), "a later change to the given set");
        assertThrows(UnsupportedOperationException.class, () -> answer.hops().add(hop("192.0.2.3", "eth3")));
    }

    @Test
    void aMatchAnswersNoneWhenAndOnlyWhenNoPrefixMatched() {
        assertThrows(IllegalArgumentException.class, () -> new Match(Optional.empty(), new Answer.Drop()));
        assertThrows(IllegalArgumentException.class, () -> new Match(Optional.of(Ipv4Prefix.parse("10.0.0.0/8")),
                new Answer.NoRoute()));
    }
}
