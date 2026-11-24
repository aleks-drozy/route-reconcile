package routes;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;
import routes.addr.Ipv4Address;
import routes.addr.Ipv4Prefix;
import routes.addr.NextHop;
import routes.model.Answer;
import routes.model.ForwardingTable;

/**
 * A seeded generator of kernel and table pairs inside one universe prefix (spec criterion 8; the tests use two /20s).
 * Each side takes 1 to 12 prefixes from one pool of 16 inside the universe, of its length to /32, so the sides share
 * prefixes and nest, and sometimes a default route. Each prefix gets one of five answers; a prefix on both sides
 * keeps the kernel's answer half the time.
 */
record TablePairs(SortedMap<Ipv4Prefix, Answer> desired, ForwardingTable table) {

    private static final NextHop ONE = new NextHop(Ipv4Address.parse("192.0.2.1"), "eth1");
    private static final NextHop TWO = new NextHop(Ipv4Address.parse("192.0.2.2"), "eth2");
    private static final List<Answer> ANSWERS = List.of(new Answer.Drop(), new Answer.Trap(),
            new Answer.Forward(new TreeSet<>(List.of(ONE))), new Answer.Forward(new TreeSet<>(List.of(TWO))),
            new Answer.Forward(new TreeSet<>(List.of(ONE, TWO))));

    /**
     * The next pair drawn from the random source. The table's capacity, 100, always fits the plan's peak. The size of
     * the universe must fit an int, so toIntExact refuses a /0 or a /1; for a /20 the draws are 20 + nextInt(13) and
     * nextInt(4096).
     */
    static TablePairs next(Ipv4Prefix universe, Random random) {
        List<Ipv4Prefix> pool = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            int length = universe.length() + random.nextInt(33 - universe.length());
            long address = universe.first().value() + random.nextInt(Math.toIntExact(1L << (32 - universe.length())));
            pool.add(new Ipv4Prefix(new Ipv4Address(address & ~((1L << (32 - length)) - 1)), length));
        }
        SortedMap<Ipv4Prefix, Answer> kernel = side(pool, random);
        SortedMap<Ipv4Prefix, Answer> table = side(pool, random);
        kernel.forEach((prefix, answer) -> table.computeIfPresent(prefix, (p, own) -> random.nextBoolean() ? answer
                : own));
        return new TablePairs(kernel, new ForwardingTable(100, table));
    }

    private static SortedMap<Ipv4Prefix, Answer> side(List<Ipv4Prefix> pool, Random random) {
        Collections.shuffle(pool, random);
        SortedMap<Ipv4Prefix, Answer> side = new TreeMap<>();
        for (Ipv4Prefix prefix : pool.subList(0, 1 + random.nextInt(12))) {
            side.put(prefix, ANSWERS.get(random.nextInt(ANSWERS.size())));
        }
        if (random.nextInt(4) == 0) {
            side.put(Ipv4Prefix.parse("default"), ANSWERS.get(random.nextInt(ANSWERS.size())));
        }
        return side;
    }
}
