package routes.plan;

import java.util.List;

/**
 * What planning gives (docs/MODEL.md section 7.3): a plan whose peak table use fits the capacity, or a refusal with
 * both numbers. A refused plan is never reordered to fit.
 */
public sealed interface PlanResult {

    /** The steps in order, step 1 first; the peak table use and the capacity. No steps means nothing to change. */
    record Plan(List<Op> steps, int peak, int capacity) implements PlanResult {

        public Plan {
            steps = List.copyOf(steps);
        }
    }

    /** The peak table use is greater than the capacity, so no step is planned. */
    record Refused(int peak, int capacity) implements PlanResult {
    }
}
