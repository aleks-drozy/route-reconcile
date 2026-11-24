package routes;

import java.util.Comparator;
import java.util.List;
import routes.plan.Op;
import routes.plan.OpKind;

/**
 * A naive order the step check must catch (docs/MODEL.md section 7.6): the same operations as the real plan, with
 * every delete moved before the adds and changes. The sort is stable, so each group keeps the real plan's order.
 */
final class DeletesFirstPlanner {

    static List<Op> order(List<Op> realSteps) {
        // false sorts before true, so the deletes come first.
        return realSteps.stream().sorted(Comparator.comparing(op -> op.kind() != OpKind.DELETE)).toList();
    }
}
