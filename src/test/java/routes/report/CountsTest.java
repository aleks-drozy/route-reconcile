package routes.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class CountsTest {

    @Test
    void blockHasFiveAsciiLinesWithTheCountedFigures() {
        LineCounter.Totals totals = LineCounter.count(Path.of("").toAbsolutePath());
        String block = Counts.block();
        String[] lines = block.split("\n");
        assertEquals(5, lines.length, block);
        assertTrue(lines[0].startsWith("Java lines (non-blank, non-comment, src/main, src/test and tools): "), block);
        assertTrue(lines[0].contains(": " + totals.codeLines() + " in " + totals.files() + " files"), block);
        assertTrue(lines[0].endsWith(" files (cap 3000)"), block);
        int headroom = LineCounter.DRILL_HEADROOM;
        assertEquals("Drill headroom: " + headroom + " lines held back for Alex's drills", lines[1]);
        int buildLimit = LineCounter.MAX_TOTAL_LINES - headroom;
        assertEquals("Build limit: " + buildLimit + " lines (cap less drill headroom)", lines[2]);
        String longestAt = " characters at " + totals.longestLineAt() + " (limit";
        assertTrue(lines[3].startsWith("Longest line: " + totals.longestLine() + longestAt), block);
        String largestIn = " lines in " + totals.largestClassFile() + " (limit";
        assertTrue(lines[4].startsWith("Largest class: " + totals.largestClass() + largestIn), block);
        assertTrue(totals.perFile().stream().anyMatch(f -> f.path().equals("tools/JavaCheck.java")), block);
        for (int i = 0; i < block.length(); i++) {
            assertTrue(block.charAt(i) < 128, "non-ASCII character at index " + i);
        }
        assertFalse(block.contains("\\"), block);
        assertFalse(block.contains("\r"), block);
    }
}
