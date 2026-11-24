package routes.addr;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Unsigned IPv4 addresses: the range, the ADDRESS token of docs/FORMAT.md section 1, and the sort orders. */
class Ipv4AddressTest {

    @Test
    void bothEndsOfTheRangeAndNothingOutsideIt() {
        assertEquals("0.0.0.0", new Ipv4Address(0).toString());
        assertEquals(4294967295L, Ipv4Address.parse("255.255.255.255").value());
        assertThrows(IllegalArgumentException.class, () -> new Ipv4Address(-1));
        assertThrows(IllegalArgumentException.class, () -> new Ipv4Address(4294967296L));
    }

    @Test
    void aLeadingZeroAndOtherMalformedTextAreRefused() {
        for (String bad : List.of("10.0.0.01", "010.0.0.0", "00.0.0.0", "256.0.0.0", "1.2.3", "1.2.3.4.5", "1..2.3",
                "+1.2.3.4", "1.2.3.-0", "1.2.3.4 ", "", "a.b.c.d", "::1", "1.2.3.4/32")) {
            assertThrows(IllegalArgumentException.class, () -> Ipv4Address.parse(bad), bad);
        }
    }

    @Test
    void addressesSortAsUnsignedValuesAndNextHopsByAddressThenDevice() {
        Stream<String> texts = Stream.of("203.0.113.0", "198.51.100.0", "128.0.0.0", "127.255.255.255", "10.0.0.0");
        assertEquals("[10.0.0.0, 127.255.255.255, 128.0.0.0, 198.51.100.0, 203.0.113.0]",
                texts.map(Ipv4Address::parse).sorted().toList().toString());
        NextHop eth2 = new NextHop(Ipv4Address.parse("203.0.113.1"), "eth2");
        NextHop eth10 = new NextHop(Ipv4Address.parse("203.0.113.1"), "eth10");
        NextHop low = new NextHop(Ipv4Address.parse("10.0.0.1"), "eth9");
        assertEquals(List.of(low, eth10, eth2), Stream.of(eth2, low, eth10).sorted().toList());
    }
}
