package routes.trie;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import routes.addr.Ipv4Address;
import routes.addr.Ipv4Prefix;

/** The longest-prefix trie. Each stored value is its prefix's own text, so a match can check its key and value. */
class LpmTrieTest {

    private static LpmTrie<String> trieOf(String... prefixes) {
        LpmTrie<String> trie = new LpmTrie<>();
        for (String text : prefixes) {
            trie.put(Ipv4Prefix.parse(text), text);
        }
        return trie;
    }

    /** Each pair is "address=expected", where expected is the matched prefix as text, or none. */
    private static void assertMatches(LpmTrie<String> trie, String... pairs) {
        for (String pair : pairs) {
            String[] parts = pair.split("=");
            var found = trie.longestMatch(Ipv4Address.parse(parts[0]));
            found.ifPresent(e -> assertEquals(e.getKey().toString(), e.getValue(), pair));
            assertEquals(parts[1], found.isPresent() ? found.get().getValue() : "none", pair);
        }
    }

    @Test
    void theLongestOfTheNestedPrefixesWinsWhateverThePutOrder() {
        LpmTrie<String> trie = trieOf("10.1.2.3/32", "10.1.0.0/16", "0.0.0.0/0", "10.0.0.0/8", "10.1.2.0/24");
        assertEquals(5, trie.size());
        assertMatches(trie, "10.1.2.3=10.1.2.3/32", "10.1.2.4=10.1.2.0/24", "10.1.2.2=10.1.2.0/24",
                "10.1.255.255=10.1.0.0/16", "10.0.0.0=10.0.0.0/8", "10.255.255.255=10.0.0.0/8",
                "11.0.0.0=0.0.0.0/0", "0.0.0.0=0.0.0.0/0", "255.255.255.255=0.0.0.0/0");
    }

    @Test
    void bothEndsOfAPrefixMatchAndTheNeighboursDoNot() {
        LpmTrie<String> trie = trieOf("203.0.113.0/24", "0.0.0.0/32", "255.255.255.255/32");
        assertMatches(trie, "203.0.113.0=203.0.113.0/24", "203.0.113.255=203.0.113.0/24", "203.0.112.255=none",
                "203.0.114.0=none", "0.0.0.0=0.0.0.0/32", "0.0.0.1=none", "255.255.255.255=255.255.255.255/32",
                "255.255.255.254=none");
        assertMatches(new LpmTrie<>(), "0.0.0.0=none", "255.255.255.255=none");
    }

    @Test
    void removeThenLookUpAgainAndPutAgainReplaces() {
        LpmTrie<String> trie = trieOf("0.0.0.0/0", "198.51.100.0/24", "198.51.100.128/25");
        assertTrue(trie.remove(Ipv4Prefix.parse("198.51.100.128/25")));
        assertFalse(trie.remove(Ipv4Prefix.parse("198.51.100.128/25")), "already removed");
        assertFalse(trie.remove(Ipv4Prefix.parse("198.51.0.0/16")), "on the path of a stored prefix, never stored");
        assertFalse(trie.remove(Ipv4Prefix.parse("10.0.0.0/8")), "off every stored path");
        assertTrue(trie.remove(Ipv4Prefix.parse("0.0.0.0/0")));
        assertEquals(1, trie.size());
        assertMatches(trie, "198.51.100.200=198.51.100.0/24", "10.0.0.1=none");
        trie.put(Ipv4Prefix.parse("198.51.100.0/24"), "new value");
        assertEquals(1, trie.size());
        assertEquals("new value", trie.longestMatch(Ipv4Address.parse("198.51.100.1")).orElseThrow().getValue());
    }
}
