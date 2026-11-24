package routes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Every path opened by a fixed name exists in the same letter case, because Linux is case-strict; every case
 * folder and every refusal folder holds its three files and has a lower-case name (criterion 16).
 */
class FixturePathCaseTest {

    /** Paths the code and the tests open by a fixed name. A change that opens another adds it here. */
    private static final List<String> FIXED_PATHS = List.of("cases", "cases/two-uplinks/kernel.txt",
            "cases/two-uplinks/table.txt", "cases/table-too-small", "src", "src/main/java", "tools", "README.md",
            "docs/NUMBERS.md", ".github/workflows/ci.yml", "mvnw", "src/test/resources/bad");

    @Test
    void everyFixedPathIsSpelledAsOnDiskAndAWrongCaseOrAMissingFileIsReported() {
        assertEquals(List.of(), problems(FIXED_PATHS));
        assertEquals(List.of("Cases/two-uplinks/kernel.txt is not on disk with that spelling, letter case included",
                "cases/missing.txt is not on disk with that spelling, letter case included"),
                problems(List.of("Cases/two-uplinks/kernel.txt", "cases/missing.txt")));
    }

    /** A case folder holds expected.txt and a refusal folder refusal.txt; the refusal folders once they exist. */
    @Test
    void everyCaseAndRefusalFolderHoldsItsThreeFilesAndHasALowerCaseName() throws IOException {
        List<String> found = new ArrayList<>();
        for (String parent : List.of("cases", "src/test/resources/bad")) {
            Path path = Path.of(parent);
            try (Stream<Path> list = Files.isDirectory(path) ? Files.list(path) : Stream.empty()) {
                for (Path folder : list.filter(Files::isDirectory).sorted().toList()) {
                    String name = parent + "/" + folder.getFileName();
                    if (!folder.getFileName().toString().matches("[a-z0-9-]+")) {
                        found.add(name + " is not lower-case letters, digits and hyphens");
                    }
                    String third = parent.equals("cases") ? "/expected.txt" : "/refusal.txt";
                    found.addAll(problems(List.of(name + "/kernel.txt", name + "/table.txt", name + third)));
                }
            }
        }
        assertEquals(List.of(), found);
    }

    /** One message per path that is missing or spelled differently on disk, letter case included. */
    private static List<String> problems(List<String> paths) {
        List<String> found = new ArrayList<>();
        for (String path : paths) {
            String onDisk;
            try {
                onDisk = RepoFiles.shown(Path.of("").toRealPath(), Path.of(path).toRealPath());
            } catch (IOException e) {
                onDisk = "missing";
            }
            if (!onDisk.equals(path)) {
                found.add(path + " is not on disk with that spelling, letter case included");
            }
        }
        return found;
    }
}
