package routes;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.SortedMap;
import java.util.stream.Stream;
import routes.addr.Ipv4Prefix;
import routes.model.Answer;
import routes.model.ForwardingTable;
import routes.model.KernelRoute;
import routes.plan.PlanResult;
import routes.plan.Planner;
import routes.read.KernelRouteReader;
import routes.read.TableReader;
import routes.reconcile.KernelRoutes;

/**
 * One committed case under cases/ (docs/FORMAT.md sections 5 and 6): its kernel routes and its switch table, read
 * through the two readers, and the lines of the expected.txt the oracle step wrote. Tests run from the repo root.
 */
public record OracleCase(String name, List<KernelRoute> routes, ForwardingTable table, List<ExpectedLine> expected) {

    /** The five kinds of expected line, each named by the line's first word. */
    public enum Kind {
        RANGE, PREFIX, STEP, PEAK, REFUSED
    }

    /** One line of expected.txt: its kind and its whole text. */
    public record ExpectedLine(Kind kind, String text) {
    }

    /** Every folder under cases/, sorted by name. */
    public static List<OracleCase> all() throws IOException {
        List<OracleCase> cases = new ArrayList<>();
        try (Stream<Path> folders = Files.list(Path.of("cases"))) {
            for (Path folder : folders.filter(Files::isDirectory).sorted().toList()) {
                List<KernelRoute> routes = KernelRouteReader.read(folder.resolve("kernel.txt"));
                ForwardingTable table = TableReader.read(folder.resolve("table.txt"));
                cases.add(new OracleCase(folder.getFileName().toString(), routes, table, read(folder)));
            }
        }
        return cases;
    }

    /** The folder of that name under cases/. */
    public static OracleCase named(String name) throws IOException {
        return all().stream().filter(c -> c.name().equals(name)).findFirst().orElseThrow();
    }

    public SortedMap<Ipv4Prefix, Answer> desired() {
        return KernelRoutes.desired(routes);
    }

    public PlanResult plan() {
        return Planner.plan(desired(), table);
    }

    /** The texts of the expected lines of these kinds, in file order. */
    public List<String> lines(Kind... kinds) {
        List<Kind> wanted = List.of(kinds);
        return expected.stream().filter(line -> wanted.contains(line.kind())).map(ExpectedLine::text).toList();
    }

    /**
     * Comment and blank lines are skipped (docs/FORMAT.md section 1). A first word that names no kind is refused by
     * valueOf; a word in the wrong case gets through here, but its line then matches no line the tool writes.
     */
    private static List<ExpectedLine> read(Path folder) throws IOException {
        List<ExpectedLine> lines = new ArrayList<>();
        for (String text : Files.readAllLines(folder.resolve("expected.txt"), StandardCharsets.UTF_8)) {
            if (!text.isBlank() && !text.startsWith("#")) {
                String word = text.split(" ", 2)[0];
                lines.add(new ExpectedLine(Kind.valueOf(word.toUpperCase(Locale.ROOT)), text));
            }
        }
        return lines;
    }
}
