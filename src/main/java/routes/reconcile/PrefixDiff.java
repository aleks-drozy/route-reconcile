package routes.reconcile;

import routes.addr.Ipv4Prefix;
import routes.model.Answer;

/**
 * One prefix difference (docs/MODEL.md section 6.1), with the kernel's answer and the table's answer for the prefix.
 * The side that does not hold the prefix has the answer none.
 */
public record PrefixDiff(Ipv4Prefix prefix, Kind kind, Answer kernel, Answer table) {

    /** MISSING: in the desired table only. EXTRA: in the switch table only. DIFFERENT: in both, answers differ. */
    public enum Kind {
        MISSING, EXTRA, DIFFERENT
    }
}
