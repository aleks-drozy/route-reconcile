package routes.read;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.util.Map;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import routes.addr.Ipv4Prefix;
import routes.model.Answer;
import routes.reconcile.KernelRoutes;

/**
 * The hand-written slot (spec section 11), the one skipped test. Today the kernel reader refuses the route type
 * prohibit. Drill 3 reads it and maps it to trap, as docs/MODEL.md section 2 describes. The test checks that mapping
 * through the desired table, so it names no route type and compiles before the drill.
 */
class ProhibitRouteTest {

    @Test
    @Disabled("Left for Alex to write by hand: the prohibit route type, read and mapped to trap. "
            + "See the cheat sheet, drill 3.")
    void aProhibitRouteIsReadAndMappedToTrap() throws IOException {
        // The desired table of a kernel.txt holding one prohibit route has that prefix, with the answer trap.
        assertEquals(Map.of(Ipv4Prefix.parse("10.7.0.0/16"), new Answer.Trap()), KernelRoutes.desired(
                KernelRouteReader.read(KernelRouteReaderTest.write("drill", "kernel.txt", "prohibit 10.7.0.0/16\n"))));
    }
}
