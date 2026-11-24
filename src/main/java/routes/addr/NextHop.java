package routes.addr;

/**
 * A next hop: a gateway address and a device name. Two next hops are equal only when both parts are. They sort by
 * address, as unsigned values, then by device name, character by character in ASCII order.
 */
public record NextHop(Ipv4Address via, String dev) implements Comparable<NextHop> {

    @Override
    public int compareTo(NextHop other) {
        int byAddress = via.compareTo(other.via);
        return byAddress != 0 ? byAddress : dev.compareTo(other.dev);
    }
}
