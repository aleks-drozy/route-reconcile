package routes.report;

import java.nio.file.Path;

/** The README's sample: the code block and the result sentence of the demo's case, cases/two-uplinks. */
public final class SampleOutput {

    /** The repo root: the folder the demo scripts name in the property routes.root, or else the current folder. */
    public static final Path ROOT = Path.of(System.getProperty("routes.root", "")).normalize();
    /** The demo's case folder under the repo root, as the demo prints it. */
    public static final String CASE = "cases/two-uplinks";

    private SampleOutput() {
    }

    /** The demo's case read and worked through. */
    public static CaseRun run() {
        return CaseRun.of(ROOT.resolve(CASE), CASE);
    }

    /** The README code block: the grid and the plan. */
    public static String block() {
        return run().block();
    }

    /** The result sentence printed under the block. */
    public static String result() {
        return run().result();
    }
}
