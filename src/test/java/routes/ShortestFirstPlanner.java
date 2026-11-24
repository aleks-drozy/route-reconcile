package routes;

import java.util.Comparator;
import java.util.List;
import routes.plan.Op;
import routes.plan.OpKind;

/**
 * A naive order the step check must catch (docs/MODEL.md section 7.6): the same operations as the real plan, with the
 * adds and changes run shortest prefix first. The deletes stay last, shortest first, as in the real plan. The sort
 * is stable, so prefixes of one length keep the real plan's order.
 */
final class ShortestFirstPlanner {

    static List<Op> order(List<Op> realSteps) {
        return realSteps.stream().sorted(Comparator.comparing((Op op) -> op.kind() == OpKind.DELETE)
                .thenComparingInt(op -> op.prefix().length())).toList();
    }
}
