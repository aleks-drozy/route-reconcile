package routes.trie;

import java.util.Map;
import java.util.Optional;
import routes.addr.Ipv4Address;
import routes.addr.Ipv4Prefix;

/**
 * Longest-prefix match over IPv4 prefixes. A binary trie: the root stands for 0.0.0.0/0, and each level below it
 * takes one more address bit, most significant first, so a prefix of length n sits n levels down and the trie has
 * at most 33 levels. Every walk is a loop of at most 32 steps; nothing recurses.
 *
 * <p>remove clears the entry and leaves the empty path in place; a later put on that path reuses it.
 */
public final class LpmTrie<V> {

    private static final class Node<V> {
        private Node<V> zero;
        private Node<V> one;
        /** The stored prefix and its value, when a stored prefix ends at this node; otherwise null. */
        private Map.Entry<Ipv4Prefix, V> entry;
    }

    private final Node<V> root = new Node<>();
    private int size;

    /** Stores the value for the prefix, replacing the value it had. A null value is refused by Map.entry. */
    public void put(Ipv4Prefix prefix, V value) {
        Map.Entry<Ipv4Prefix, V> entry = Map.entry(prefix, value);
        Node<V> node = root;
        for (int depth = 0; depth < prefix.length(); depth++) {
            // Make the child on the side of the next bit when it is missing, then step down to it.
            boolean one = bitIsOne(prefix.first(), depth);
            if (one && node.one == null) {
                node.one = new Node<>();
            } else if (!one && node.zero == null) {
                node.zero = new Node<>();
            }
            node = one ? node.one : node.zero;
        }
        if (node.entry == null) {
            size++;
        }
        node.entry = entry;
    }

    /** Removes the prefix and its value. Returns false when the prefix was not stored. */
    public boolean remove(Ipv4Prefix prefix) {
        Node<V> node = root;
        for (int depth = 0; depth < prefix.length() && node != null; depth++) {
            node = bitIsOne(prefix.first(), depth) ? node.one : node.zero;
        }
        if (node == null || node.entry == null) {
            return false;
        }
        node.entry = null;
        size--;
        return true;
    }

    /** The longest stored prefix that contains the address, with its value, or empty when none does. */
    public Optional<Map.Entry<Ipv4Prefix, V>> longestMatch(Ipv4Address address) {
        Map.Entry<Ipv4Prefix, V> best = root.entry;
        Node<V> node = root;
        for (int depth = 0; depth < 32 && node != null; depth++) {
            node = bitIsOne(address, depth) ? node.one : node.zero;
            if (node != null && node.entry != null) {
                best = node.entry;
            }
        }
        return Optional.ofNullable(best);
    }

    public int size() {
        return size;
    }

    /** Bit number depth of the address, counting from 0 at the most significant of its 32 bits. */
    private static boolean bitIsOne(Ipv4Address address, int depth) {
        return ((address.value() >>> (31 - depth)) & 1) == 1;
    }
}
