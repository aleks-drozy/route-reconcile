package routes.read;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import routes.model.KernelRoute;

/**
 * The hand-written slot (spec section 11), the one skipped test. Today the kernel reader refuses the route type
 * prohibit. Drill 3 reads it and maps it to trap, as docs/MODEL.md section 2 describes.
 */
class ProhibitRouteTest {

    @Test
    @Disabled("Left for Alex to write by hand: the prohibit route type, read and mapped to trap. "
            + "See the cheat sheet, drill 3.")
    void aProhibitRouteIsReadAndMappedToTrap() throws IOException {
        Path kernel = KernelRouteReaderTest.write("prohibit", "kernel.txt", "prohibit 10.7.0.0/16\n");
        List<KernelRoute> routes = KernelRouteReader.read(kernel);
        assertEquals(1, routes.size());
        assertEquals("PROHIBIT", routes.get(0).type().name());
    }
}
