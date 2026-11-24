package routes.reconcile;

import routes.addr.Ipv4Address;
import routes.model.Match;

/**
 * A disagreement range (docs/MODEL.md section 6.3): the addresses first to last, which all have the same kernel match
 * and the same table match, with answers that differ, and the why text of section 6.4.
 */
public record DisagreementRange(Ipv4Address first, Ipv4Address last, Match kernel, Match table, String why) {
}
