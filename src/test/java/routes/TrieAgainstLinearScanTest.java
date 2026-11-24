package routes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import routes.addr.Ipv4Address;
import routes.addr.Ipv4Prefix;
import routes.model.Answer;
import routes.reconcile.Probes;
import routes.trie.LpmTrie;

/**
 * The trie against LinearScan (spec criterion 7): on every probe of both sides of every committed case, and in
 * seeded runs of puts and removes, checked after every operation on the probes of every prefix stored or touched.
 */
class TrieAgainstLinearScanTest {

    @Test
    void theTrieAndTheScanAgreeOnEveryProbeOfEveryCase() throws IOException {
        for (OracleCase c : OracleCase.all()) {
            for (SortedMap<Ipv4Prefix, Answer> side : List.of(c.desired(), c.table().entries())) {
                LpmTrie<Answer> trie = new LpmTrie<>();
                side.forEach(trie::put);
                for (Ipv4Address probe : Probes.of(c.desired().keySet(), c.table().entries().keySet())) {
                    assertEquals(LinearScan.longestMatch(side.entrySet(), probe), trie.longestMatch(probe),
                            c.name() + " " + probe);
                }
            }
        }
    }

    /**
     * Each run puts and removes 24 prefixes cut from four addresses (two drawn at random, 127.255.255.255 and
     * 255.255.255.255), so prefixes nest, repeat and are removed when absent; one length in four is /0 or /32.
     */
    @Test
    void theTrieAndTheScanAgreeAfterEveryPutAndRemoveInSeededRuns() {
        java.util.Random random = new java.util.Random(7);
        for (int run = 1; run <= 200; run++) {
            LpmTrie<Integer> trie = new LpmTrie<>();
            // The scan's entries: the same entries as the trie, in a map that LinearScan reads one entry at a time.
            TreeMap<Ipv4Prefix, Integer> scan = new TreeMap<>();
            long[] bases = {random.nextLong(1L << 32), random.nextLong(1L << 32), 0x7FFFFFFFL, Ipv4Address.MAX};
            for (int op = 0; op < 24; op++) {
                int length = random.nextInt(4) == 0 ? 32 * random.nextInt(2) : random.nextInt(33);
                long first = bases[random.nextInt(4)] & ~((1L << (32 - length)) - 1);
                Ipv4Prefix prefix = new Ipv4Prefix(new Ipv4Address(first), length);
                if (random.nextInt(3) == 0) {
                    assertEquals(scan.remove(prefix) != null, trie.remove(prefix), "run " + run + " remove " + prefix);
                } else {
                    scan.put(prefix, op);
                    trie.put(prefix, op);
                }
                assertEquals(scan.size(), trie.size(), "run " + run);
                for (Ipv4Address probe : Probes.of(scan.keySet(), List.of(prefix))) {
                    var expected = LinearScan.longestMatch(scan.entrySet(), probe).orElse(null);
                    assertEquals(expected, trie.longestMatch(probe).orElse(null), "run " + run + " " + probe);
                }
            }
        }
        System.out.println("TrieAgainstLinearScanTest: no disagreement found in 200 seeded runs, all 200 of them used"
                + " randomness; the committed cases are checked apart from these");
    }
}
