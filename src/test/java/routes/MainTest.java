package routes;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import routes.report.SampleOutput;

/**
 * One test per exit code of the command line: 0 success, 1 plan refused, 2 input error (spec criteria 2 and 5). The
 * exit 0 test builds its expected block from SampleOutput.block(), the same call Main makes, so it checks the wiring
 * only: a change to the grid or the plan passes it, and ReadmeBlocksTest is the test that catches one.
 */
class MainTest {

    @Test
    void noArgumentsRunsTheDemoAndExitsZero() {
        Printed demo = run();
        assertEquals(0, demo.code());
        assertTrue(demo.text().startsWith("two-uplinks: where the kernel and the switch table send traffic"
                + " differently\n"), demo.text());
        assertTrue(demo.text().contains("\nplan: adds and changes longest prefix first"), demo.text());
        String result = "After 5 steps both tables send every address the same way, no address took a third path,"
                + " and a second plan is empty.";
        assertEquals(SampleOutput.block() + "\n" + result + "\n\n" + Main.DISCLAIMER
                + "\nmore: reconcile cases/two-uplinks\n", demo.text());
    }

    @Test
    void aPlanThatDoesNotFitExitsOneWithBothNumbersAndNoResultSentence() {
        Printed refused = run("reconcile", "cases/table-too-small");
        assertEquals(1, refused.code());
        assertTrue(refused.text().endsWith("\n\nplan refused: needs 3 entries at its peak; the table holds 2\n"),
                refused.text());
    }

    @Test
    void anInputErrorExitsTwoNamingTheFolderAsGivenTheFileAndTheLine() throws IOException {
        Path folder = Path.of("target", "main-test", "host-bits");
        Files.createDirectories(folder);
        // kernel.txt is read first and its refusal ends the run, so the folder needs no table.txt
        Files.writeString(folder.resolve("kernel.txt"), "# made by MainTest\n10.0.0.1/24 via 192.0.2.1 dev eth1\n");
        // the folder is given with this system's separator and printed with forward slashes
        Printed bad = run("reconcile", folder.toString());
        assertEquals(2, bad.code());
        assertEquals("target/main-test/host-bits/kernel.txt line 2: host bits set in 10.0.0.1/24; the nearest valid"
                + " prefix is 10.0.0.0/24\n", bad.text());
        Printed missing = run("reconcile", "cases/no-such-case");
        assertEquals(2, missing.code());
        assertEquals("cases/no-such-case/kernel.txt: no such file\n", missing.text());
    }

    /** The exit code and the printed text of one run. AsciiOutputTest uses it too. */
    record Printed(int code, String text) {
    }

    static Printed run(String... args) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        int code = Main.run(args, new PrintStream(bytes, true, UTF_8));
        return new Printed(code, bytes.toString(UTF_8));
    }
}
