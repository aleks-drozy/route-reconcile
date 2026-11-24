package routes.model;

import java.util.Collections;
import java.util.SortedSet;
import java.util.StringJoiner;
import java.util.TreeSet;
import routes.addr.NextHop;

/**
 * What a lookup returns (docs/MODEL.md section 3): forward to a set of next hops, drop, trap, or none when no prefix
 * matches. Two answers are equal when they are the same action and, for forward, the same set of next hops.
 * describe() is the form written in expected.txt and the per-prefix list; show() is the form in the printed grid and
 * plan.
 */
public sealed interface Answer {

    String describe();

    /** The printed form. For drop and trap it is the same word as the described form. */
    default String show() {
        return describe();
    }

    /** Forward to one or more next hops, held in an unmodifiable set sorted by address, then device. */
    record Forward(SortedSet<NextHop> hops) implements Answer {

        public Forward {
            // A new plain TreeSet uses NextHop's own order, whatever order the given set was sorted in.
            TreeSet<NextHop> sorted = new TreeSet<>();
            sorted.addAll(hops);
            if (sorted.isEmpty()) {
                throw new IllegalArgumentException("forward needs at least one next hop");
            }
            hops = Collections.unmodifiableSortedSet(sorted);
        }

        /** forward via A dev D, then via A dev D for each further next hop. */
        @Override
        public String describe() {
            StringBuilder text = new StringBuilder("forward");
            for (NextHop hop : hops) {
                text.append(" via ").append(hop.via()).append(" dev ").append(hop.dev());
            }
            return text.toString();
        }

        /** via A D, then , A D for each further next hop. */
        @Override
        public String show() {
            StringJoiner text = new StringJoiner(", ", "via ", "");
            for (NextHop hop : hops) {
                text.add(hop.via() + " " + hop.dev());
            }
            return text.toString();
        }
    }

    /** The table discards the packet. A kernel blackhole route maps to it. */
    record Drop() implements Answer {
        @Override
        public String describe() {
            return "drop";
        }
    }

    /** The table hands the packet to the CPU. A kernel unreachable route maps to it. */
    record Trap() implements Answer {
        @Override
        public String describe() {
            return "trap";
        }
    }

    /** No prefix matches the address. */
    record NoRoute() implements Answer {
        @Override
        public String describe() {
            return "none";
        }

        @Override
        public String show() {
            return "no route";
        }
    }
}
