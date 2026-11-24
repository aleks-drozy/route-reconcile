package routes;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The determinism scan of the build spec section 3.3 over src/main/java, comments included (criterion 13). */
class DeterminismRulesTest {

    /**
     * Wall clock, default zone and locale, sleeps, threads, randomness and hash order. Main code has no randomness
     * at all, so Random is banned seeded or not, imported or written in full. printf and a PrintStream's format
     * (written out.format and err.format here), a Formatter, the java.text formatters and a DateTimeFormatter take the
     * default locale, and any now( call reads the clock. Network and process calls are banned too (spec section 3.3):
     * java.net, a host name lookup through InetAddress, and starting a process.
     */
    private static final List<String> BANNED = List.of("System.currentTimeMillis", "System.nanoTime", "Instant.now",
            "LocalDate.now", "LocalDateTime.now", "LocalTime.now", "ZonedDateTime.now", "OffsetDateTime.now",
            "Year.now", "YearMonth.now", "Clock.", "new Date(", "Calendar.getInstance", "ZoneId.systemDefault",
            "Thread.sleep", "new Thread", "Math.random", "new Random(", "new java.util.Random(", "java.util.Random;",
            "ThreadLocalRandom", "SecureRandom", "new HashMap", "new HashSet", "java.util.HashMap", "java.util.HashSet",
            ".formatted(", "printf(", "out.format(", "ofPattern(", "new Scanner(", "Locale.getDefault",
            "TimeZone.getDefault", ".toUpperCase()", ".toLowerCase()", ".now(", "java.text.", "Formatter",
            "err.format(", "java.net.", "InetAddress", "ProcessBuilder", "Runtime.getRuntime");
    private static final String FORMAT = "String.format(";

    @Test
    void mainCodeUsesNoneOfTheBannedCalls() throws IOException {
        List<String> found = new ArrayList<>();
        List<Path> files = RepoFiles.under(Path.of("src", "main", "java"), ".java");
        assertFalse(files.isEmpty(), "no Java files under src/main/java");
        for (Path file : files) {
            found.addAll(violations(file.toString().replace('\\', '/'), Files.readAllLines(file, UTF_8)));
        }
        assertEquals(List.of(), found);
    }

    @Test
    void theScanReportsEachBannedCallWithItsLine() {
        List<String> lines = List.of("System.nanoTime()", "new HashMap<>(); new TreeMap<>()", "new Random(42)",
                "new java.util.Random(7L)", "String.format(Locale.ROOT, s, n)", "String.format(s, Locale.ROOT)",
                "String.format(Locale.ROOT, s, n) + String.format(s, m) + s.formatted(n)", "System.err.format(s)");
        assertEquals(List.of("A.java:1 System.nanoTime", "A.java:2 new HashMap", "A.java:3 new Random(",
                "A.java:4 new java.util.Random(", "A.java:6 String.format without Locale.ROOT", "A.java:7 .formatted(",
                "A.java:7 String.format without Locale.ROOT", "A.java:8 err.format("), violations("A.java", lines));
    }

    private static List<String> violations(String file, List<String> lines) {
        List<String> found = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            for (String banned : BANNED) {
                if (line.contains(banned)) {
                    found.add(file + ":" + (i + 1) + " " + banned);
                }
            }
            // String.format takes the default locale unless Locale.ROOT is its first argument
            for (int at = line.indexOf(FORMAT); at >= 0; at = line.indexOf(FORMAT, at + 1)) {
                if (!line.startsWith("Locale.ROOT", at + FORMAT.length())) {
                    found.add(file + ":" + (i + 1) + " String.format without Locale.ROOT");
                }
            }
        }
        return found;
    }
}
