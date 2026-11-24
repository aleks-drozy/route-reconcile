package routes.addr;

import java.util.Optional;

/**
 * An IPv4 prefix: a first address and a length from 0 to 32, with its host bits clear (every bit after the first
 * length bits is zero). It covers every address from first() to last(). Prefixes sort by first address, then by
 * length, shorter first.
 */
public record Ipv4Prefix(Ipv4Address first, int length) implements Comparable<Ipv4Prefix> {

    public Ipv4Prefix {
        if (length < 0 || length > 32) {
            throw new IllegalArgumentException("prefix length must be 0 to 32, not " + length);
        }
        long hostBits = (1L << (32 - length)) - 1;
        if ((first.value() & hostBits) != 0) {
            Ipv4Address cleared = new Ipv4Address(first.value() & ~hostBits);
            throw new IllegalArgumentException("host bits set in " + first + "/" + length
                    + "; the nearest valid prefix is " + cleared + "/" + length);
        }
    }

    /** Reads a.b.c.d/n, or the word default for 0.0.0.0/0. The length is required. */
    public static Ipv4Prefix parse(String text) {
        if (text.equals("default")) {
            return new Ipv4Prefix(new Ipv4Address(0), 0);
        }
        int slash = text.indexOf('/');
        int length = slash < 0 ? -1 : Ipv4Address.number(text.substring(slash + 1), 32);
        if (length < 0) {
            throw new IllegalArgumentException("prefix needs a length from /0 to /32: " + text);
        }
        return new Ipv4Prefix(Ipv4Address.parse(text.substring(0, slash)), length);
    }

    /** The first address plus 2 to the power (32 - length), minus 1. */
    public Ipv4Address last() {
        return new Ipv4Address(first.value() + (1L << (32 - length)) - 1);
    }

    /** The address after last(), or empty when last() is 255.255.255.255, as for 0.0.0.0/0. */
    public Optional<Ipv4Address> afterLast() {
        long after = last().value() + 1;
        return after > Ipv4Address.MAX ? Optional.empty() : Optional.of(new Ipv4Address(after));
    }

    public boolean contains(Ipv4Address address) {
        return address.value() >= first.value() && address.value() <= last().value();
    }

    @Override
    public int compareTo(Ipv4Prefix other) {
        int byFirst = first.compareTo(other.first);
        return byFirst != 0 ? byFirst : Integer.compare(length, other.length);
    }

    @Override
    public String toString() {
        return first + "/" + length;
    }
}
