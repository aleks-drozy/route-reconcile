package routes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import routes.report.Numbers;
import routes.report.SampleOutput;

/**
 * The output of every Main command is ASCII (criterion 16), and each command reaches its own branch. The sample and
 * counts texts are compared with SampleOutput and Numbers.page(), the calls Main makes, so this checks the wiring only;
 * ReadmeBlocksTest compares them with README.md and docs/NUMBERS.md.
 */
class AsciiOutputTest {

    /** The exit code, then the arguments. A change that adds a command adds it here. */
    private static final List<List<String>> COMMANDS = List.of(List.of("0", "demo"),
            List.of("0", "reconcile", "cases/two-uplinks"), List.of("1", "reconcile", "cases/table-too-small"),
            List.of("0", "sample"), List.of("0", "counts"), List.of("2", "no-such-command"));

    @Test
    void everyCommandPrintsOnlyAsciiAndExitsWithItsCode() {
        List<String> printed = new ArrayList<>();
        for (List<String> command : COMMANDS) {
            MainTest.Printed run = MainTest.run(command.subList(1, command.size()).toArray(new String[0]));
            // the text was decoded from UTF-8, so a byte at or above 128 shows up as a character at or above 128
            assertTrue(!run.text().isEmpty() && run.text().chars().allMatch(c -> c < 128), command + ": " + run.text());
            assertEquals(Integer.parseInt(command.get(0)), run.code(), command + ": " + run.text());
            printed.add(run.text());
        }
        assertEquals(SampleOutput.block() + "\n" + SampleOutput.result() + "\n", printed.get(3));
        assertEquals(Numbers.page(), printed.get(4));
        assertEquals(Main.USAGE + "\n", printed.get(5));
    }
}
