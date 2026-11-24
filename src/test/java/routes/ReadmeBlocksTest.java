package routes;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import routes.report.Numbers;
import routes.report.SampleOutput;

/**
 * Criterion 15: the README's sample block and the result sentence under it are what sample prints now, and
 * docs/NUMBERS.md is what counts prints now, so a figure that drifts fails the build. Carriage returns and path
 * separators are normalised on both sides. The demo's case is read once for both the block and the sentence.
 */
class ReadmeBlocksTest {

    @Test
    void theReadmeSampleAndDocsNumbersAreWhatTheCommandsPrintNow() throws IOException {
        var run = SampleOutput.run();
        String sample = "<!-- sample:start -->\n```text\n" + run.block() + "```\n<!-- sample:end -->\n\n"
                + run.result() + "\n";
        String readme = normal(Files.readString(Path.of("README.md"), UTF_8));
        assertTrue(readme.contains(normal(sample)), "README.md does not hold:\n" + sample);
        assertEquals(normal(Numbers.page()), normal(Files.readString(Path.of("docs", "NUMBERS.md"), UTF_8)));
    }

    private static String normal(String text) {
        return text.replace("\r", "").replace('\\', '/');
    }
}
