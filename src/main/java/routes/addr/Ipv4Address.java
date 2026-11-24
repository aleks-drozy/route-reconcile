package routes.addr;

import java.util.Arrays;

/**
 * An IPv4 address as an unsigned 32-bit number, held in a long from 0 (0.0.0.0) to 4294967295 (255.255.255.255).
 * A signed int would sort 128.0.0.0 and above before 10.0.0.0; a long compares in address order.
 */
public record Ipv4Address(long value) implements Comparable<Ipv4Address> {

    /** The largest address, 255.255.255.255. */
    public static final long MAX = 4294967295L;

    public Ipv4Address {
        if (value < 0 || value > MAX) {
            throw new IllegalArgumentException("address value must be 0 to " + MAX + ", not " + value);
        }
    }

    /**
     * Reads a.b.c.d: four numbers from 0 to 255, decimal digits only, with no sign and no leading zero. The text is
     * checked whole first, then the four numbers are added up, most significant first.
     */
    public static Ipv4Address parse(String text) {
        String[] parts = text.split("\\.", -1);
        if (parts.length != 4 || Arrays.stream(parts).anyMatch(part -> number(part, 255) < 0)) {
            throw new IllegalArgumentException("not an IPv4 address a.b.c.d: " + text);
        }
        long value = 0;
        for (String part : parts) {
            value = value * 256 + number(part, 255);
        }
        return new Ipv4Address(value);
    }

    /**
     * The value of a number of at most three decimal digits with no sign and no leading zero (a single 0 is
     * allowed), or -1 when the text is not such a number or its value is over max. [0-9] matches ASCII digits only.
     */
    static int number(String text, int max) {
        if (!text.matches("0|[1-9][0-9]{0,2}")) {
            return -1;
        }
        int value = Integer.parseInt(text);
        return value <= max ? value : -1;
    }

    @Override
    public int compareTo(Ipv4Address other) {
        return Long.compare(value, other.value);
    }

    @Override
    public String toString() {
        return (value >>> 24) + "." + ((value >>> 16) & 255) + "." + ((value >>> 8) & 255) + "." + (value & 255);
    }
}
