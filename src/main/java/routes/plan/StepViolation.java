package routes.plan;

import routes.addr.Ipv4Address;
import routes.model.Answer;

/**
 * An address that took a third path (docs/MODEL.md section 7.4): just after step number step (counted from 1), the
 * table gave it the answer seen, which is neither its old answer (the starting table's) nor its new one (the
 * desired table's).
 */
public record StepViolation(int step, Ipv4Address address, Answer oldAnswer, Answer newAnswer, Answer seen) {
}
