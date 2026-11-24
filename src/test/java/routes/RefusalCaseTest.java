package routes;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import routes.read.InputException;
import routes.read.KernelRouteReader;
import routes.read.TableReader;

/**
 * The readers' refusals as data (spec section 5.2, criterion 12). Each folder under src/test/resources/bad/ holds a
 * kernel.txt and a table.txt whose line 1 is "# test-only malformed input", and a refusal.txt line naming the file,
 * the line and text the message must hold. The named file is refused there and the other file reads, so exactly one
 * is malformed. Adding a folder adds a test with no Java change.
 */
class RefusalCaseTest {

    @TestFactory
    List<DynamicTest> everyFolderIsRefusedOnItsFileAndLineWithItsText() throws IOException {
        List<DynamicTest> tests = new ArrayList<>();
        try (Stream<Path> folders = Files.list(Path.of("src/test/resources/bad"))) {
            for (Path folder : folders.filter(Files::isDirectory).sorted().toList()) {
                tests.add(dynamicTest(folder.getFileName().toString(), () -> check(folder)));
            }
        }
        assertTrue(tests.size() >= 20, "only " + tests.size() + " folders under src/test/resources/bad");
        return tests;
    }

    private static void check(Path folder) throws IOException {
        String[] refusal = Files.readString(folder.resolve("refusal.txt"), UTF_8).strip().split(" ", 3);
        for (String file : List.of("kernel.txt", "table.txt")) {
            Path path = folder.resolve(file);
            assertEquals("# test-only malformed input", Files.readAllLines(path, UTF_8).get(0), file);
            Runnable read = file.equals("kernel.txt") ? () -> KernelRouteReader.read(path)
                    : () -> TableReader.read(path);
            if (file.equals(refusal[0])) {
                InputException e = assertThrows(InputException.class, read::run, file);
                assertEquals(refusal[0] + " " + refusal[1], e.file() + " " + e.line(), e.getMessage());
                assertTrue(e.getMessage().contains(refusal[2]), e.getMessage());
            } else {
                read.run(); // the other file reads with no refusal
            }
        }
    }
}
