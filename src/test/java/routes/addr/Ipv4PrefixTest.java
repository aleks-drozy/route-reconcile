package routes.addr;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Prefixes (docs/MODEL.md section 1): every length, both ends of each range, and host bits set. */
class Ipv4PrefixTest {

    /** Every length 0 to 32, for the prefix holding each address: at both ends of the space and in between. */
    @Test
    void everyLengthHasBothEndsInsideAndTheNeighboursOutside() {
        for (String text : List.of("0.0.0.0", "10.1.2.3", "203.0.113.77", "255.255.255.254", "255.255.255.255")) {
            long address = Ipv4Address.parse(text).value();
            for (int length = 0; length <= 32; length++) {
                long size = 1L << (32 - length);
                long first = address - address % size;
                Ipv4Prefix prefix = Ipv4Prefix.parse(new Ipv4Address(first) + "/" + length);
                String name = prefix.toString();
                assertEquals(first + size - 1, prefix.last().value(), name);
                assertTrue(prefix.contains(prefix.first()) && prefix.contains(prefix.last()), name);
                // the neighbour on each side, when the address space has one, is outside
                assertFalse(first > 0 && prefix.contains(new Ipv4Address(first - 1)), name);
                Optional<Ipv4Address> after = first + size > Ipv4Address.MAX ? Optional.empty()
                        : Optional.of(new Ipv4Address(first + size));
                assertEquals(after, prefix.afterLast(), name);
                assertFalse(after.isPresent() && prefix.contains(after.get()), name);
            }
        }
    }

    @Test
    void hostBitsSetAreRefusedNamingTheNearestValidPrefix() {
        Exception e = assertThrows(IllegalArgumentException.class, () -> Ipv4Prefix.parse("192.0.2.1/24"));
        assertEquals("host bits set in 192.0.2.1/24; the nearest valid prefix is 192.0.2.0/24", e.getMessage());
    }
}
