package routes.read;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static routes.read.KernelRouteReaderTest.refusal;
import static routes.read.KernelRouteReaderTest.write;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import routes.model.ForwardingTable;

/** The table reader: every entry shape, the empty table, the entry past the capacity, and whole-file refusals. */
class TableReaderTest {

    /** The capacity, then each entry as "prefix answer" in prefix order. */
    private static List<String> read(Path path) {
        ForwardingTable table = TableReader.read(path);
        List<String> shown = new ArrayList<>(List.of("capacity " + table.capacity()));
        table.entries().forEach((prefix, answer) -> shown.add(prefix + " " + answer.describe()));
        return shown;
    }

    @Test
    void everyEntryShapeIsReadWithLfOrCrLfEndings() throws IOException {
        String text = "# story: every shape\n\ncapacity 4\n  \n10.0.0.0/8 drop\n"
                + "default forward via 192.0.2.2 dev eth2 via 192.0.2.1 dev eth1\n"
                + "203.0.113.7/32 trap\n# a comment\n198.51.100.0/24 forward via 192.0.2.4 dev eth4";
        List<String> expected = List.of("capacity 4", "0.0.0.0/0 forward via 192.0.2.1 dev eth1 via 192.0.2.2 dev eth2",
                "10.0.0.0/8 drop", "198.51.100.0/24 forward via 192.0.2.4 dev eth4", "203.0.113.7/32 trap");
        assertEquals(expected, read(write("entries-lf", "table.txt", text)));
        assertEquals(expected, read(write("entries-crlf", "table.txt", text.replace("\n", "\r\n"))));
    }

    @Test
    void aCapacityLineWithNoEntriesIsAnEmptyTable() throws IOException {
        assertEquals(List.of("capacity 100000"), read(write("empty", "table.txt", "# nothing yet\ncapacity 100000\n")));
    }

    @Test
    void entriesUpToTheCapacityAreReadAndTheFirstEntryPastItIsRefusedOnItsLine() throws IOException {
        String full = "capacity 2\n10.0.0.0/8 drop\n# a comment\n10.1.0.0/16 trap\n";
        assertEquals(List.of("capacity 2", "10.0.0.0/8 drop", "10.1.0.0/16 trap"),
                read(write("at-capacity", "table.txt", full)));
        Path over = write("over-capacity", "table.txt", full + "\n10.2.0.0/16 trap\n10.3.0.0/16 trap\n");
        assertEquals("table.txt 6: more entries than the capacity of 2", refusal(() -> TableReader.read(over)));
    }

    @Test
    void aFileWithNoContentLineAFolderOrAMissingFileIsRefusedAsAWhole() throws IOException {
        Path comments = write("comments-only", "table.txt", "# story: nothing\n\n   \n#capacity 4\n");
        assertEquals("table.txt 0: no line that is not a comment or blank", refusal(() -> TableReader.read(comments)));
        Path empty = write("empty-file", "table.txt", "");
        assertEquals("table.txt 0: no line that is not a comment or blank", refusal(() -> TableReader.read(empty)));
        Path folder = Files.createDirectories(Path.of("target", "reader-tests", "folder", "table.txt"));
        assertEquals("table.txt 0: not a regular file", refusal(() -> TableReader.read(folder)));
        Path missing = Path.of("target", "reader-tests", "missing", "table.txt");
        assertEquals("table.txt 0: no such file", refusal(() -> TableReader.read(missing)));
    }
}
