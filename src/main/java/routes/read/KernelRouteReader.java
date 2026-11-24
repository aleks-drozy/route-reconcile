package routes.read;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import routes.addr.Ipv4Prefix;
import routes.addr.NextHop;
import routes.model.KernelRoute;
import routes.model.RouteType;

/**
 * Reads kernel.txt (docs/FORMAT.md section 2) into its routes, in file order, each with its line number. A route is
 * a blackhole or unreachable prefix with no next hop, a prefix with one via ADDRESS dev NAME, or a prefix with two or
 * more nexthop clauses, and may end with metric N. This reader alone refuses two routes with the same prefix and the
 * same metric: the refusal is on the later line and names the earlier one.
 */
public final class KernelRouteReader {

    /** Route types the model leaves out (docs/MODEL.md section 2). prohibit is left to be written by hand. */
    private static final List<String> NOT_READ = List.of("local", "broadcast", "multicast", "throw", "nat",
            "prohibit");
    private static final long MAX_METRIC = 4294967295L;

    private KernelRouteReader() {
    }

    public static List<KernelRoute> read(Path path) {
        List<KernelRoute> routes = new ArrayList<>();
        // For each prefix, the line of the route read at each metric.
        TreeMap<Ipv4Prefix, TreeMap<Long, Integer>> seen = new TreeMap<>();
        for (InputLine in : LineSource.read(path)) {
            KernelRoute route = route(in);
            TreeMap<Long, Integer> metrics = seen.computeIfAbsent(route.prefix(), prefix -> new TreeMap<>());
            Integer earlier = metrics.putIfAbsent(route.metric(), route.line());
            if (earlier != null) {
                throw in.refuse("same prefix and metric as line " + earlier + ": " + route.prefix() + " metric "
                        + route.metric());
            }
            routes.add(route);
        }
        return routes;
    }

    private static KernelRoute route(InputLine in) {
        RouteType type = type(in);
        Ipv4Prefix prefix = in.prefix();
        SortedSet<NextHop> hops = new TreeSet<>();
        boolean unicast = type == RouteType.UNICAST;
        boolean multipath = unicast && in.peek().equals("nexthop");
        if (unicast && in.peek().equals("dev")) {
            throw in.refuse("a connected route, with dev and no via, is not read");
        } else if (multipath) {
            while (in.take("nexthop")) {
                in.hopInto(hops);
            }
        } else if (unicast) {
            in.hopInto(hops);
        }
        long metric = in.take("metric") ? in.number("metric", 0, MAX_METRIC) : 0;
        in.end();
        if (multipath && hops.size() < 2) {
            throw in.refuse("a multipath route needs two or more nexthop clauses");
        }
        return new KernelRoute(prefix, type, hops, metric, in.line());
    }

    /**
     * The type word before the prefix, if any. A first word of lower-case letters only, other than default, is read
     * as a type word; any other first word is the prefix of a unicast route.
     */
    private static RouteType type(InputLine in) {
        String word = in.peek();
        if (word.equals("default") || !word.matches("[a-z]+")) {
            return RouteType.UNICAST;
        }
        in.next("route type");
        return switch (word) {
            case "blackhole" -> RouteType.BLACKHOLE;
            case "unreachable" -> RouteType.UNREACHABLE;
            default -> throw in.refuse(NOT_READ.contains(word) ? "route type " + word + " is not read"
                    : "unexpected word " + word);
        };
    }
}
