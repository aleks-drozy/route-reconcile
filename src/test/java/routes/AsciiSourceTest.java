package routes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Source, docs, scripts and case files are ASCII, with no file exempt (build spec section 3.3, criterion 16). */
class AsciiSourceTest {

    private static final String[] TEXT_FILES = {".java", ".md", ".yml", ".cmd", ".sh", ".properties", ".txt",
        ".xml", "LICENSE", "mvnw", ".gitattributes", ".gitignore"};
    /** Git's own store and the build output are not the repo's text. */
    private static final List<String> NOT_WALKED = List.of(".git", "target");
    private static final Path ROOT = Path.of("").toAbsolutePath();

    @Test
    void everyTextFileIsAscii() throws IOException {
        List<Path> files = textFiles();
        List<String> failures = new ArrayList<>();
        for (Path file : files) {
            int at = RepoFiles.firstNonAscii(Files.readAllBytes(file));
            if (at >= 0) {
                failures.add(RepoFiles.shown(ROOT, file) + " has a non-ASCII byte at offset " + at);
            }
        }
        assertEquals(List.of(), failures);
        // so an empty walk cannot pass: it reaches the hidden folders and the files with no suffix
        assertTrue(files.containsAll(List.of(ROOT.resolve(".github/workflows/ci.yml"), ROOT.resolve("mvnw"))));
    }

    @Test
    void aNonAsciiByteIsFoundAtItsOffset() {
        // 127 is the last ASCII value, so a line ending in it is still all ASCII
        assertEquals(-1, RepoFiles.firstNonAscii(new byte[] {'v', 'i', 'a', ' ', '1', 127}));
        // "via" then a no-break space, which UTF-8 writes as the two bytes C2 A0, where a plain space belongs
        byte[] noBreak = {'v', 'i', 'a', (byte) 0xC2, (byte) 0xA0, '1'};
        assertEquals(3, RepoFiles.firstNonAscii(noBreak));
    }

    private static List<Path> textFiles() throws IOException {
        List<Path> files = new ArrayList<>();
        try (Stream<Path> top = Files.list(ROOT)) {
            for (Path entry : top.sorted().toList()) {
                if (!NOT_WALKED.contains(entry.getFileName().toString())) {
                    files.addAll(RepoFiles.under(entry, TEXT_FILES));
                }
            }
        }
        return files;
    }
}
