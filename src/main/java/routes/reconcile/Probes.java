package routes.reconcile;

import java.util.Collection;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;
import routes.addr.Ipv4Address;
import routes.addr.Ipv4Prefix;

/** The probe set of docs/MODEL.md section 6.2. Looking up every probe looks up every address. */
public final class Probes {

    private Probes() {
    }

    /**
     * 0.0.0.0, and for every prefix in either collection its first address, its last address and the address after
     * its last. A prefix that ends at 255.255.255.255 has no address after it.
     */
    public static SortedSet<Ipv4Address> of(Collection<Ipv4Prefix> a, Collection<Ipv4Prefix> b) {
        SortedSet<Ipv4Address> probes = new TreeSet<>();
        probes.add(new Ipv4Address(0));
        for (Collection<Ipv4Prefix> side : List.of(a, b)) {
            for (Ipv4Prefix prefix : side) {
                probes.add(prefix.first());
                probes.add(prefix.last());
                prefix.afterLast().ifPresent(probes::add);
            }
        }
        return probes;
    }
}
