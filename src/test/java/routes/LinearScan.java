package routes;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import routes.addr.Ipv4Address;
import routes.addr.Ipv4Prefix;

/**
 * The reference the trie is checked against: RFC 1812 s5.2.4.3 rules 1 (Basic Match) and 2 (Longest Match) applied
 * literally to a list of entries, one entry at a time, with no tree.
 */
final class LinearScan {

    static <V> Optional<Map.Entry<Ipv4Prefix, V>> longestMatch(Collection<Map.Entry<Ipv4Prefix, V>> entries,
            Ipv4Address address) {
        // Rule 1 keeps the entries whose first length bits equal the address's. A shift by 32 leaves 0 on both
        // sides, so a /0 matches every address.
        List<Map.Entry<Ipv4Prefix, V>> basic = entries.stream().filter(e -> (e.getKey().first().value()
                >>> (32 - e.getKey().length())) == (address.value() >>> (32 - e.getKey().length()))).toList();
        // Rule 2 keeps the longest of those.
        int longest = basic.stream().mapToInt(e -> e.getKey().length()).max().orElse(-1);
        return basic.stream().filter(e -> e.getKey().length() == longest).findFirst();
    }
}
