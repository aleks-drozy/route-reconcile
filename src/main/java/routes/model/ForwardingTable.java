package routes.model;

import java.util.Collections;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import routes.addr.Ipv4Address;
import routes.addr.Ipv4Prefix;
import routes.plan.Op;
import routes.plan.OpKind;
import routes.trie.LpmTrie;

/**
 * The switch's forwarding table: a capacity and one answer (forward, drop or trap) per prefix, looked up by longest
 * match through an LpmTrie. A table never changes once made; with(op) returns a new one. Neither the constructor
 * nor with() compares the number of entries with the capacity: only planning does (docs/MODEL.md section 7.3).
 */
public final class ForwardingTable {

    private final int capacity;
    private final SortedMap<Ipv4Prefix, Answer> entries;
    private final LpmTrie<Answer> trie = new LpmTrie<>();

    public ForwardingTable(int capacity, SortedMap<Ipv4Prefix, Answer> entries) {
        // A new plain TreeMap uses Ipv4Prefix's own order, whatever order the given map was sorted in.
        TreeMap<Ipv4Prefix, Answer> copy = new TreeMap<>();
        copy.putAll(entries);
        copy.forEach(trie::put);
        this.capacity = capacity;
        this.entries = Collections.unmodifiableSortedMap(copy);
    }

    public int capacity() {
        return capacity;
    }

    public int size() {
        return entries.size();
    }

    /** Every entry, sorted by first address and then length. The map cannot be changed. */
    public SortedMap<Ipv4Prefix, Answer> entries() {
        return entries;
    }

    /**
     * The longest prefix in the table that contains the address, with its answer; or no prefix and none. An entry
     * whose answer is none is refused here by Match, since a table holds only forward, drop and trap.
     */
    public Match lookup(Ipv4Address address) {
        return trie.longestMatch(address).map(found -> new Match(Optional.of(found.getKey()), found.getValue()))
                .orElse(new Match(Optional.empty(), new Answer.NoRoute()));
    }

    /**
     * A new table with the same capacity and the operation applied: ADD and CHANGE put the prefix with the op's
     * answer, DELETE removes the prefix. This table stays as it was.
     */
    public ForwardingTable with(Op op) {
        TreeMap<Ipv4Prefix, Answer> next = new TreeMap<>(entries);
        if (op.kind() == OpKind.DELETE) {
            next.remove(op.prefix());
        } else {
            next.put(op.prefix(), op.answer());
        }
        return new ForwardingTable(capacity, next);
    }
}
