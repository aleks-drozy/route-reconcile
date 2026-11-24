package routes.read;

import java.util.List;
import java.util.SortedSet;
import java.util.function.Function;
import routes.addr.Ipv4Address;
import routes.addr.Ipv4Prefix;
import routes.addr.NextHop;

/**
 * One content line of an input file, read word by word from left to right. A method that reads a word refuses the
 * line, naming its file and line number, when the word is missing or malformed.
 */
final class InputLine {

    private final String file;
    private final int line;
    private final List<String> words;
    private int at;

    InputLine(String file, int line, List<String> words) {
        this.file = file;
        this.line = line;
        this.words = words;
    }

    int line() {
        return line;
    }

    boolean atEnd() {
        return at == words.size();
    }

    /** The next word without reading it, or an empty string at the end of the line. */
    String peek() {
        return atEnd() ? "" : words.get(at);
    }

    /** Reads the next word if it is the given one. */
    boolean take(String word) {
        if (!peek().equals(word)) {
            return false;
        }
        at++;
        return true;
    }

    String next(String what) {
        if (atEnd()) {
            throw refuse("missing " + what);
        }
        return words.get(at++);
    }

    /** Refuses the line if a word is left on it. */
    void end() {
        if (!atEnd()) {
            throw refuse("unexpected word " + peek());
        }
    }

    Ipv4Prefix prefix() {
        return parsed("prefix", Ipv4Prefix::parse);
    }

    /** Reads via ADDRESS dev NAME into the set, refusing a next hop the set already holds. */
    void hopInto(SortedSet<NextHop> hops) {
        expect("via");
        Ipv4Address via = parsed("gateway address", Ipv4Address::parse);
        expect("dev");
        String dev = next("device name");
        if (!dev.matches("[A-Za-z0-9._-]{1,15}")) {
            throw refuse("a device name is 1 to 15 letters, digits, '.', '-' or '_': " + dev);
        }
        if (!hops.add(new NextHop(via, dev))) {
            throw refuse("duplicate next hop via " + via + " dev " + dev);
        }
    }

    /** A number from min to max, written in decimal digits with no sign and no leading zero. */
    long number(String what, long min, long max) {
        String text = next(what);
        // Ten digits at most, so the value fits in a long before it is compared with the limits.
        if (!text.matches("0|[1-9][0-9]{0,9}") || Long.parseLong(text) < min || Long.parseLong(text) > max) {
            throw refuse(what + " must be a number from " + min + " to " + max + ": " + text);
        }
        return Long.parseLong(text);
    }

    InputException refuse(String message) {
        return new InputException(file, line, message);
    }

    private void expect(String word) {
        if (!take(word)) {
            throw refuse("expected " + word + " but found " + (atEnd() ? "the end of the line" : peek()));
        }
    }

    /** The next word read by the parser, whose IllegalArgumentException becomes a refusal of this line. */
    private <T> T parsed(String what, Function<String, T> parser) {
        String text = next(what);
        try {
            return parser.apply(text);
        } catch (IllegalArgumentException e) {
            throw refuse(e.getMessage());
        }
    }
}
