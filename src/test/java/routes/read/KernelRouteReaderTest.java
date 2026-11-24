package routes.read;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import routes.addr.NextHop;
import routes.model.KernelRoute;

/** The kernel reader: every route shape, the same-prefix same-metric refusal, and refusals only a test can make. */
class KernelRouteReaderTest {

    /** Writes the file under target/reader-tests/folder, so it is made fresh by each run and never committed. */
    static Path write(String folder, String name, byte[] bytes) throws IOException {
        Path dir = Files.createDirectories(Path.of("target", "reader-tests", folder));
        return Files.write(dir.resolve(name), bytes);
    }

    static Path write(String folder, String name, String text) throws IOException {
        return write(folder, name, text.getBytes(StandardCharsets.UTF_8));
    }

    /** The refusal as "file line: message". */
    static String refusal(Executable read) {
        InputException refused = assertThrows(InputException.class, read);
        return refused.file() + " " + refused.line() + ": " + refused.getMessage();
    }

    /** Each route as "line TYPE prefix", its next hops in sorted order, then its metric. */
    private static List<String> read(Path path) {
        List<String> shown = new ArrayList<>();
        for (KernelRoute route : KernelRouteReader.read(path)) {
            StringBuilder text = new StringBuilder(route.line() + " " + route.type() + " " + route.prefix());
            for (NextHop hop : route.hops()) {
                text.append(" via ").append(hop.via()).append(" dev ").append(hop.dev());
            }
            shown.add(text.append(" metric ").append(route.metric()).toString());
        }
        return shown;
    }

    @Test
    void everyRouteShapeIsReadInFileOrderWithItsLineNumberWithLfOrCrLfEndings() throws IOException {
        String text = "# story: every shape\n"
                + "blackhole 10.0.0.0/8\n"
                + "\n"
                + "unreachable 10.1.0.0/16 metric 7\n"
                + "   \n"
                + "198.51.100.0/24 via 192.0.2.1 dev Uplink.0-long_x\n"
                + "default nexthop via 192.0.2.2 dev eth2 nexthop via 192.0.2.1 dev eth1 metric 4294967295\n"
                + "#" + "x".repeat(399) + "\n"
                + "203.0.113.7/32 nexthop via 192.0.2.4 dev eth4 nexthop via 192.0.2.4 dev eth3 metric 0\n"
                + "0.0.0.0/0 via 192.0.2.3 dev eth3 metric 1";
        List<String> expected = List.of("2 BLACKHOLE 10.0.0.0/8 metric 0", "4 UNREACHABLE 10.1.0.0/16 metric 7",
                "6 UNICAST 198.51.100.0/24 via 192.0.2.1 dev Uplink.0-long_x metric 0",
                "7 UNICAST 0.0.0.0/0 via 192.0.2.1 dev eth1 via 192.0.2.2 dev eth2 metric 4294967295",
                "9 UNICAST 203.0.113.7/32 via 192.0.2.4 dev eth3 via 192.0.2.4 dev eth4 metric 0",
                "10 UNICAST 0.0.0.0/0 via 192.0.2.3 dev eth3 metric 1");
        assertEquals(expected, read(write("shapes-lf", "kernel.txt", text)));
        assertEquals(expected, read(write("shapes-crlf", "kernel.txt", text.replace("\n", "\r\n"))));
    }

    @Test
    void aRouteWithThePrefixAndMetricOfAnEarlierOneIsRefusedOnItsLineNamingTheEarlierLine() throws IOException {
        Path path = write("tie", "kernel.txt", "# story: a tie\n10.0.0.0/8 via 192.0.2.1 dev eth1 metric 5\n"
                + "blackhole 10.0.0.0/8 metric 6\n\nunreachable 10.0.0.0/8 metric 5\n");
        assertEquals("kernel.txt 5: same prefix and metric as line 2: 10.0.0.0/8 metric 5",
                refusal(() -> KernelRouteReader.read(path)));
        Path spellings = write("tie-default", "kernel.txt", "default via 192.0.2.1 dev eth1\nblackhole 0.0.0.0/0\n");
        assertEquals("kernel.txt 2: same prefix and metric as line 1: 0.0.0.0/0 metric 0",
                refusal(() -> KernelRouteReader.read(spellings)));
    }

    @Test
    void aFileOfOneMegabyteIsReadAndOneByteMoreIsRefusedAsAWhole() throws IOException {
        // 524,277 comment lines of 2 bytes and one route line of 22 bytes: 1,048,576 bytes in all.
        String full = "#\n".repeat(524_277) + "blackhole 10.0.0.0/16\n";
        Path path = write("size", "kernel.txt", full);
        assertEquals(1_048_576, Files.size(path));
        assertEquals(List.of("524278 BLACKHOLE 10.0.0.0/16 metric 0"), read(path));
        Path over = write("size-over", "kernel.txt", full + "\n");
        assertEquals("kernel.txt 0: larger than 1048576 bytes", refusal(() -> KernelRouteReader.read(over)));
    }

    @Test
    void aSymbolicLinkIsRefusedAsAWholeOrWhereNoneCanBeMadeAFolderIs() throws IOException {
        Path real = write("link", "real.txt", "blackhole 10.0.0.0/8\n");
        Path link = real.resolveSibling("kernel.txt");
        Files.deleteIfExists(link);
        try {
            Files.createSymbolicLink(link, real.getFileName());
        } catch (IOException | UnsupportedOperationException noLinks) {
            // Windows without developer mode cannot make a link. The folder check stands in; this test never skips.
            Path folder = Files.createDirectories(link.resolveSibling("folder").resolve("kernel.txt"));
            assertEquals("kernel.txt 0: not a regular file", refusal(() -> KernelRouteReader.read(folder)));
            return;
        }
        assertEquals("kernel.txt 0: a symbolic link is not followed", refusal(() -> KernelRouteReader.read(link)));
        assertEquals(List.of("1 BLACKHOLE 10.0.0.0/8 metric 0"), read(real));
    }

    @Test
    void aLineThatIsNotStrictUtf8OrNotPrintableAsciiIsRefusedWithItsNumber() throws IOException {
        Path malformed = write("utf8", "kernel.txt", new byte[] {'#', '\n', 'b', (byte) 0xC3, '(', '\n'});
        assertEquals("kernel.txt 2: not valid UTF-8", refusal(() -> KernelRouteReader.read(malformed)));
        Path noBreakSpace = write("non-ascii", "kernel.txt", "#\n#\nblackhole\u00a010.0.0.0/8\n");
        assertEquals("kernel.txt 3: character code 160 at column 10 is not printable ASCII",
                refusal(() -> KernelRouteReader.read(noBreakSpace)));
        Path loneCr = write("lone-cr", "kernel.txt", "blackhole 10.0.0.0/8\r");
        assertEquals("kernel.txt 1: character code 13 at column 21 is not printable ASCII",
                refusal(() -> KernelRouteReader.read(loneCr)));
    }
}
