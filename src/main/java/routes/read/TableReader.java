package routes.read;

import java.nio.file.Path;
import java.util.List;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import routes.addr.Ipv4Prefix;
import routes.addr.NextHop;
import routes.model.Answer;
import routes.model.ForwardingTable;

/**
 * Reads table.txt (docs/FORMAT.md section 3): first capacity N, then one entry a line, either PREFIX forward with
 * one or more via ADDRESS dev NAME clauses, PREFIX drop or PREFIX trap. An entry past the capacity is refused on its
 * own line, after the line's own checks. ForwardingTable itself never compares its size with its capacity.
 */
public final class TableReader {

    private static final long MAX_CAPACITY = 100_000;

    private TableReader() {
    }

    public static ForwardingTable read(Path path) {
        List<InputLine> lines = LineSource.read(path);
        InputLine first = lines.get(0);
        if (!first.take("capacity")) {
            throw first.refuse("the first line that is not a comment or blank must be capacity N, not "
                    + first.peek());
        }
        int capacity = (int) first.number("capacity", 1, MAX_CAPACITY);
        first.end();
        SortedMap<Ipv4Prefix, Answer> entries = new TreeMap<>();
        for (InputLine in : lines.subList(1, lines.size())) {
            if (in.peek().equals("capacity")) {
                throw in.refuse("a second capacity line");
            }
            Ipv4Prefix prefix = in.prefix();
            Answer answer = action(in);
            in.end();
            if (entries.containsKey(prefix)) {
                throw in.refuse("duplicate prefix " + prefix);
            }
            if (entries.size() == capacity) {
                throw in.refuse("more entries than the capacity of " + capacity);
            }
            entries.put(prefix, answer);
        }
        return new ForwardingTable(capacity, entries);
    }

    private static Answer action(InputLine in) {
        String word = in.next("action");
        return switch (word) {
            case "drop" -> new Answer.Drop();
            case "trap" -> new Answer.Trap();
            case "forward" -> forward(in);
            default -> throw in.refuse("unknown action " + word);
        };
    }

    private static Answer forward(InputLine in) {
        if (in.atEnd()) {
            throw in.refuse("forward needs at least one next hop");
        }
        SortedSet<NextHop> hops = new TreeSet<>();
        while (!in.atEnd()) {
            in.hopInto(hops);
        }
        return new Answer.Forward(hops);
    }
}
