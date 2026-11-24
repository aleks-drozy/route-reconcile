package routes;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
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
public record OracleCase(String name, List<KernelRoute> routes, ForwardingTable table, List<String> expected) {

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

    /**
     * The lines of expected.txt in file order. Comment and blank lines are skipped (docs/FORMAT.md section 1). A line
     * whose first word is not one of the five kinds of line in section 6, written in lower case, is refused.
     */
    private static List<String> read(Path folder) throws IOException {
        List<String> lines = new ArrayList<>();
        for (String text : Files.readAllLines(folder.resolve("expected.txt"), StandardCharsets.UTF_8)) {
            if (!text.isBlank() && !text.startsWith("#")) {
                if (!text.matches("(range|prefix|step|peak|refused) .*")) {
                    throw new IllegalArgumentException(folder + "/expected.txt: no such kind of line: " + text);
                }
                lines.add(text);
            }
        }
        return lines;
    }
}
