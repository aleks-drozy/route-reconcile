package routes.reconcile;

import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;
import routes.addr.Ipv4Prefix;
import routes.model.Answer;
import routes.model.KernelRoute;

/**
 * The desired table (docs/MODEL.md section 4): for each prefix, the kernel route with the lowest metric, mapped to
 * the answer the switch table should give. unicast becomes forward to its next-hop set, blackhole becomes drop and
 * unreachable becomes trap.
 */
public final class KernelRoutes {

    private KernelRoutes() {
    }

    /**
     * One answer per prefix, sorted by prefix. The kernel reader refuses two routes with the same prefix and the same
     * metric, so this method expects none, and throws IllegalArgumentException if it meets one.
     */
    public static SortedMap<Ipv4Prefix, Answer> desired(List<KernelRoute> routes) {
        // For each prefix, its routes by metric. The first entry holds the lowest metric.
        TreeMap<Ipv4Prefix, TreeMap<Long, KernelRoute>> byMetric = new TreeMap<>();
        for (KernelRoute route : routes) {
            TreeMap<Long, KernelRoute> metrics = byMetric.computeIfAbsent(route.prefix(), prefix -> new TreeMap<>());
            KernelRoute earlier = metrics.putIfAbsent(route.metric(), route);
            if (earlier != null) {
                throw new IllegalArgumentException("lines " + earlier.line() + " and " + route.line()
                        + " have the same prefix and metric: " + route.prefix() + " metric " + route.metric());
            }
        }
        SortedMap<Ipv4Prefix, Answer> desired = new TreeMap<>();
        byMetric.forEach((prefix, metrics) -> desired.put(prefix, answer(metrics.firstEntry().getValue())));
        return desired;
    }

    private static Answer answer(KernelRoute route) {
        return switch (route.type()) {
            case UNICAST -> new Answer.Forward(route.hops());
            case BLACKHOLE -> new Answer.Drop();
            case UNREACHABLE -> new Answer.Trap();
        };
    }
}
