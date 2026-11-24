package routes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import routes.report.LineCounter;

/** Spec section 17 and the shared code rules: 3,000 Java lines less the drill headroom, 120 a line, 200 a class. */
class StructureTest {

    @Test
    void theRepoIsInsideAllThreeLimits() {
        assertEquals(3000, LineCounter.MAX_TOTAL_LINES);
        assertEquals(120, LineCounter.MAX_LINE_LENGTH);
        assertEquals(200, LineCounter.MAX_CLASS_LINES);
        LineCounter.Totals t = LineCounter.count(Path.of(""));
        assertTrue(t.files() > 0, "no Java files were counted");
        int buildLimit = LineCounter.MAX_TOTAL_LINES - LineCounter.DRILL_HEADROOM;
        assertTrue(t.codeLines() <= buildLimit, t.codeLines() + " Java lines in all, build limit " + buildLimit);
        assertTrue(t.longestLine() <= LineCounter.MAX_LINE_LENGTH, "a line of " + t.longestLine() + " characters at "
                + t.longestLineAt());
        assertTrue(t.largestClass() <= LineCounter.MAX_CLASS_LINES, "a class of " + t.largestClass() + " lines in "
                + t.largestClassFile());
    }
}
