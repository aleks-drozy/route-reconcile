package routes.reconcile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static routes.model.RouteType.BLACKHOLE;
import static routes.model.RouteType.UNICAST;
import static routes.model.RouteType.UNREACHABLE;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import routes.addr.Ipv4Address;
import routes.addr.Ipv4Prefix;
import routes.addr.NextHop;
import routes.model.KernelRoute;
import routes.model.RouteType;

/** The desired table (docs/MODEL.md section 4): lowest metric per prefix, the type mapping, and a tie refused. */
class KernelRoutesTest {

    /** A route on the given line, with a next hop via 192.0.2.n dev ethn for each n. */
    private static KernelRoute route(String prefix, RouteType type, long metric, int line, int... routers) {
        TreeSet<NextHop> hops = new TreeSet<>();
        for (int n : routers) {
            hops.add(new NextHop(Ipv4Address.parse("192.0.2." + n), "eth" + n));
        }
        return new KernelRoute(Ipv4Prefix.parse(prefix), type, hops, metric, line);
    }

    /** Each desired prefix and its described answer, in prefix order. */
    private static List<String> desired(KernelRoute... routes) {
        List<String> shown = new ArrayList<>();
        KernelRoutes.desired(List.of(routes)).forEach((prefix, answer) -> shown.add(prefix + " " + answer.describe()));
        return shown;
    }

    /** Unicast maps to forward with its whole set, blackhole to drop and unreachable to trap. */
    @Test
    void theLowestMetricWinsWhateverTheTypesAndWhereverItIsListedAndEachTypeMapsToItsAction() {
        assertEquals(List.of("10.0.0.0/24 forward via 192.0.2.1 dev eth1 via 192.0.2.2 dev eth2", "10.0.1.0/24 drop",
                "10.0.2.0/24 trap"), desired(route("10.0.0.0/24", BLACKHOLE, 20, 1),
                        route("10.0.0.0/24", UNICAST, 5, 2, 2, 1), route("10.0.0.0/24", UNREACHABLE, 100, 3),
                        route("10.0.1.0/24", UNICAST, 4294967295L, 4, 2), route("10.0.1.0/24", BLACKHOLE, 0, 5),
                        route("10.0.2.0/24", UNICAST, 8, 6, 3), route("10.0.2.0/24", UNREACHABLE, 7, 7)));
    }

    @Test
    void anyTieTheReaderShouldHaveRefusedThrowsNamingBothLines() {
        IllegalArgumentException tie = assertThrows(IllegalArgumentException.class, () -> desired(
                route("10.0.0.0/24", UNICAST, 5, 2, 1), route("10.0.0.0/24", BLACKHOLE, 9, 3),
                route("10.0.0.0/24", UNREACHABLE, 9, 7)));
        assertEquals("lines 3 and 7 have the same prefix and metric: 10.0.0.0/24 metric 9", tie.getMessage());
    }
}
