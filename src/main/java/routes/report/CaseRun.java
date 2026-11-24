package routes.report;

import java.nio.file.Path;
import java.util.List;
import java.util.SortedMap;
import routes.addr.Ipv4Prefix;
import routes.model.Answer;
import routes.model.ForwardingTable;
import routes.plan.PlanResult;
import routes.plan.Planner;
import routes.plan.StepViolation;
import routes.read.InputException;
import routes.read.KernelRouteReader;
import routes.read.TableReader;
import routes.reconcile.DisagreementRange;
import routes.reconcile.KernelRoutes;
import routes.reconcile.PrefixDiff;
import routes.reconcile.Reconciler;

/**
 * One case folder read through the two readers and worked through: the kernel's desired table, the switch table,
 * the disagreement ranges, the prefix differences, the plan and the step check's violations (none for a refused
 * plan, which has no steps to check).
 */
public record CaseRun(String name, SortedMap<Ipv4Prefix, Answer> desired, ForwardingTable table,
        List<DisagreementRange> ranges, List<PrefixDiff> diffs, PlanResult plan, List<StepViolation> violations) {

    /**
     * Reads kernel.txt, then table.txt, so the first refusal ends the run. A refusal is thrown again with its file
     * named from the folder as shown, with forward slashes, as docs/FORMAT.md section 4 prints it.
     */
    public static CaseRun of(Path folder, String shown) {
        try {
            SortedMap<Ipv4Prefix, Answer> desired = KernelRoutes.desired(
                    KernelRouteReader.read(folder.resolve("kernel.txt")));
            ForwardingTable table = TableReader.read(folder.resolve("table.txt"));
            PlanResult plan = Planner.plan(desired, table);
            List<StepViolation> violations = plan instanceof PlanResult.Plan p
                    ? Planner.check(p.steps(), table, desired) : List.of();
            String name = printable(String.valueOf(folder.toAbsolutePath().normalize().getFileName()));
            return new CaseRun(name, desired, table, Reconciler.ranges(desired, table),
                    Reconciler.prefixDiffs(desired, table), plan, violations);
        } catch (InputException e) {
            String where = printable(shown.replace('\\', '/').replaceAll("/+$", "")) + "/" + e.file();
            throw new InputException(where, e.line(), e.getMessage());
        }
    }

    /** The grid, a blank line and the plan. For cases/two-uplinks this is the README block. */
    public String block() {
        return GridPrinter.grid(name, ranges) + "\n" + PlanPrinter.plan(plan);
    }

    /**
     * The result sentence of spec section 10.2, worked out here from its three parts: no range is left after the
     * plan, the step check found no violation, and a second plan is empty. When any part fails, the sentence says
     * so instead. Empty for a refused plan.
     */
    public String result() {
        if (!(plan instanceof PlanResult.Plan p)) {
            return "";
        }
        ForwardingTable after = Planner.apply(table, p.steps());
        boolean noRangeLeft = Reconciler.ranges(desired, after).isEmpty();
        boolean emptyAgain = Planner.plan(desired, after) instanceof PlanResult.Plan again && again.steps().isEmpty();
        String start = "After " + p.steps().size() + (p.steps().size() == 1 ? " step " : " steps ");
        // all three parts: no range is left, the step check found no address on a third path, and nothing to plan
        return start + (noRangeLeft && violations.isEmpty() && emptyAgain ? "both tables send every address the same"
                + " way, no address took a third path, and a second plan is empty." : "the step check, the table after"
                + " it or a second plan failed.");
    }

    /** The text with each character outside printable ASCII replaced by a question mark, so output stays ASCII. */
    public static String printable(String text) {
        return text.replaceAll("[^ -~]", "?");
    }
}
