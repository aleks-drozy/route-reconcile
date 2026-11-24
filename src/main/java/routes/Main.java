package routes;

import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import routes.plan.PlanResult;
import routes.read.InputException;
import routes.report.CaseRun;
import routes.report.Numbers;
import routes.report.SampleOutput;

/**
 * Command line entry point. The demo scripts compile it once into target/demo-classes and name the repo root in the
 * property routes.root, so the demo's case is found from any folder, while a case folder given to reconcile is
 * found from the folder the user is in. No command writes a file.
 */
public final class Main {

    static final String USAGE = "usage: [demo] | reconcile <case-dir> | sample | counts";
    static final String DISCLAIMER = "The switch table format is invented, and the input is this repo's own text"
            + " files, not real ip route output.";

    private Main() {
    }

    public static void main(String[] args) {
        int code = run(args, System.out);
        System.out.flush();
        if (code != 0) {
            System.exit(code);
        }
    }

    /** Runs one command and returns the exit code: 0 success, 1 plan refused, 2 usage or input error. */
    static int run(String[] args, PrintStream out) {
        String command = args.length == 0 ? "demo" : args[0];
        try {
            if (command.equals("demo") && args.length <= 1) {
                int code = reconcile(SampleOutput.run(), out);
                out.print("\n" + DISCLAIMER + "\nmore: reconcile " + SampleOutput.CASE + "\n");
                return code;
            }
            if (command.equals("reconcile") && args.length == 2) {
                return reconcile(CaseRun.of(Path.of(args[1]), args[1]), out);
            }
            if (command.equals("sample") && args.length == 1) {
                // The README block and the result sentence under it, which is what reconcile prints for the demo's
                // case. One read of the case gives both, as SampleOutput.block() and SampleOutput.result() would.
                return reconcile(SampleOutput.run(), out);
            }
            if (command.equals("counts") && args.length == 1) {
                out.print(Numbers.page());
                return 0;
            }
        } catch (InputException e) {
            // docs/FORMAT.md section 4: a refusal of the whole file has line 0 and is printed with no line number
            out.print(e.file() + (e.line() == 0 ? "" : " line " + e.line()) + ": " + e.getMessage() + "\n");
            return 2;
        } catch (InvalidPathException | UncheckedIOException e) {
            // a case folder that is not a valid path here, or (run from another folder) no cases or src folder
            out.print(command + ": " + CaseRun.printable(e.getMessage().replace('\\', '/')) + "\n");
            return 2;
        }
        out.print(USAGE + "\n");
        return 2;
    }

    /** The grid and the plan, then the result sentence when the plan fits. Exit 0, or 1 when the plan is refused. */
    private static int reconcile(CaseRun run, PrintStream out) {
        out.print(run.block());
        if (run.plan() instanceof PlanResult.Refused) {
            return 1;
        }
        out.print("\n" + run.result() + "\n");
        return 0;
    }
}
