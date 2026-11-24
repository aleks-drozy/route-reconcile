package routes.plan;

import routes.addr.Ipv4Prefix;
import routes.model.Answer;

/**
 * One plan operation (docs/MODEL.md section 7.1). answer is what the table gets and before is what it had: ADD
 * carries the kernel's answer and before none; CHANGE carries the kernel's answer and the table's previous answer;
 * DELETE carries none and the table's previous answer.
 *
 * <p>No main code reads before: the per-prefix list of reconcile, which would have shown it, was cut at the size
 * checkpoint (cut item 3), and applying an op does not compare it with the table. It stays because spec section 6
 * names it, and the constructor still checks it against the kind.
 */
public record Op(OpKind kind, Ipv4Prefix prefix, Answer answer, Answer before) {

    public Op {
        if ((kind == OpKind.DELETE) != (answer instanceof Answer.NoRoute)) {
            throw new IllegalArgumentException("only DELETE carries the answer none: " + kind + " " + prefix);
        }
        if ((kind == OpKind.ADD) != (before instanceof Answer.NoRoute)) {
            throw new IllegalArgumentException("only ADD has the answer none before it: " + kind + " " + prefix);
        }
    }
}
