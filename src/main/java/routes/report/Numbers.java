package routes.report;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.stream.Stream;
import routes.plan.PlanResult;

/**
 * The text of docs/NUMBERS.md, which the counts command prints: the counts block, then one row per folder under
 * cases/ with the figures of its run. ReadmeBlocksTest fails when the file and this text differ.
 */
public final class Numbers {

    private Numbers() {
    }

    /** Every figure is computed when it is called. Lines end with a line feed on every operating system. */
    public static String page() {
        StringBuilder out = new StringBuilder("# Numbers\n\nPrinted by the `counts` command of `demo.cmd` and");
        out.append(" `demo.sh`. ReadmeBlocksTest fails the build when this file differs.\n\n```text\n");
        out.append(Counts.block(SampleOutput.REPO_ROOT)).append("```\n\nEvery case under `cases/`, as `reconcile`");
        out.append(" runs it:\n\n| case | disagreement ranges | prefix differences | plan steps | step violations");
        out.append(" | peak | capacity |\n|---|---|---|---|---|---|---|\n");
        // the folders in name order; a symbolic link is not followed
        try (Stream<Path> list = Files.list(SampleOutput.REPO_ROOT.resolve("cases"))) {
            for (Path folder : list.filter(p -> Files.isDirectory(p, LinkOption.NOFOLLOW_LINKS)).sorted().toList()) {
                CaseRun run = CaseRun.of(folder, "cases/" + folder.getFileName());
                String plan = switch (run.plan()) {
                    case PlanResult.Plan p -> p.steps().size() + " | " + run.violations().size() + " | " + p.peak()
                            + " | " + p.capacity();
                    case PlanResult.Refused r -> "refused | not checked | " + r.peak() + " | " + r.capacity();
                };
                out.append("| ").append(run.name()).append(" | ").append(run.ranges().size()).append(" | ");
                out.append(run.diffs().size()).append(" | ").append(plan).append(" |\n");
            }
        } catch (IOException e) {
            throw new UncheckedIOException("cannot list the cases folder", e);
        }
        return out.toString();
    }
}
