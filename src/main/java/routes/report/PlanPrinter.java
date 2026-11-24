package routes.report;

import java.util.List;
import java.util.Locale;
import routes.plan.Op;
import routes.plan.OpKind;
import routes.plan.PlanResult;

/**
 * The plan of spec section 10.1: a header with the peak and the capacity, then one line per step; or a single line
 * when there is nothing to change or the plan is refused. No line ends in a space.
 */
public final class PlanPrinter {

    private PlanPrinter() {
    }

    /** The plan text. Every line ends with a line feed. */
    public static String plan(PlanResult result) {
        if (result instanceof PlanResult.Refused refused) {
            return "plan refused: needs " + refused.peak() + " entries at its peak; the table holds "
                    + refused.capacity() + "\n";
        }
        PlanResult.Plan plan = (PlanResult.Plan) result;
        List<Op> steps = plan.steps();
        if (steps.isEmpty()) {
            return "plan: nothing to change\n";
        }
        StringBuilder out = new StringBuilder("plan: adds and changes longest prefix first, then deletes shortest");
        out.append(" first; peak ").append(plan.peak()).append(" of ").append(plan.capacity()).append('\n');
        int prefixWidth = 0;
        for (Op op : steps) {
            prefixWidth = Math.max(prefixWidth, op.prefix().toString().length() + 2);
        }
        for (int i = 0; i < steps.size(); i++) {
            Op op = steps.get(i);
            out.append(String.format(Locale.ROOT, "%3d  %-8s", i + 1, op.kind().name().toLowerCase(Locale.ROOT)));
            if (op.kind() == OpKind.DELETE) {
                out.append(op.prefix());
            } else {
                out.append(GridPrinter.pad(op.prefix().toString(), prefixWidth)).append(op.answer().show());
            }
            out.append('\n');
        }
        return out.toString();
    }
}
