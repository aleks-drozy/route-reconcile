package routes.report;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import routes.addr.Ipv4Address;
import routes.addr.Ipv4Prefix;
import routes.addr.NextHop;
import routes.model.Answer;
import routes.plan.Op;
import routes.plan.OpKind;
import routes.plan.PlanResult;

/** The plan layout of spec section 10.1: the header, the three kinds of step line, an empty plan and a refusal. */
class PlanPrinterTest {

    private static final Answer NONE = new Answer.NoRoute();

    /**
     * The lines of a plan, peak 7 of 8: an add, a change to two next hops, and a delete whose prefix text is the
     * longest in the plan (15 characters), so it sets the padding.
     */
    private static List<String> printed() {
        Answer twoHops = new Answer.Forward(new TreeSet<>(List.of(new NextHop(Ipv4Address.parse("192.0.2.4"), "eth4"),
                new NextHop(Ipv4Address.parse("192.0.2.3"), "eth3"))));
        List<Op> steps = List.of(new Op(OpKind.ADD, Ipv4Prefix.parse("10.0.2.0/25"), new Answer.Drop(), NONE),
                new Op(OpKind.CHANGE, Ipv4Prefix.parse("10.0.3.0/24"), twoHops, new Answer.Trap()),
                new Op(OpKind.DELETE, Ipv4Prefix.parse("198.51.100.0/24"), NONE, new Answer.Drop()));
        return PlanPrinter.plan(new PlanResult.Plan(steps, 7, 8)).lines().toList();
    }

    @Test
    void anAddStepShowsTheNewAnswerAfterThePrefixPaddedToTheLongestPlusTwo() {
        assertEquals("plan: adds and changes longest prefix first, then deletes shortest first; peak 7 of 8",
                printed().get(0));
        assertEquals("  1  add     10.0.2.0/25      drop", printed().get(1));
    }

    @Test
    void aChangeStepShowsBothNextHopsJoinedInOrder() {
        assertEquals("  2  change  10.0.3.0/24      via 192.0.2.3 eth3, 192.0.2.4 eth4", printed().get(2));
    }

    @Test
    void aDeleteStepEndsAtItsPrefix() {
        assertEquals(List.of("  3  delete  198.51.100.0/24"), printed().subList(3, printed().size()));
    }

    @Test
    void anEmptyPlanIsOneLine() {
        assertEquals("plan: nothing to change\n", PlanPrinter.plan(new PlanResult.Plan(List.of(), 5, 8)));
    }

    @Test
    void aRefusedPlanGivesBothNumbersAndNoStep() {
        assertEquals("plan refused: needs 3 entries at its peak; the table holds 2\n",
                PlanPrinter.plan(new PlanResult.Refused(3, 2)));
    }
}
