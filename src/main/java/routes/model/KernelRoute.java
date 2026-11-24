package routes.model;

import java.util.SortedSet;
import routes.addr.Ipv4Prefix;
import routes.addr.NextHop;

/**
 * One kernel route and the line of kernel.txt it was read from. A unicast route has one or more next hops; blackhole
 * and unreachable routes have none. The reader makes those checks; this record holds what it read.
 */
public record KernelRoute(Ipv4Prefix prefix, RouteType type, SortedSet<NextHop> hops, long metric, int line) {
}
