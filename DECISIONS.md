# Decisions: route-reconcile

Non-obvious calls made while building this repo, with the date, written by the AI agents that built it.

## Build and toolchain log

### B1. Skeleton copied from eu261-rules-engine tag skeleton-green, Java checks deferred (2026-11-24)

- Copied with `git archive skeleton-green` in a local clone of eu261-rules-engine, piped to `tar -x` in this
  folder. In that clone the tag resolves to commit `93a2634`.
- This step ran no Java: no Maven Wrapper, no `java` or `javac`, no demo script. Free memory on the build machine
  had not yet cleared the memory guard in the build spec (section 3.2), so the skeleton checks are deferred to the
  first Java step, which runs them under that guard: `.\mvnw.cmd -B verify` green with `StructureTest` among the
  tests run; `.\demo.cmd` exiting 0, compiling once and not recompiling on a second run; `.\demo.cmd counts`
  printing the cap, drill headroom and build limit lines; `.\mvnw.cmd -o -B validate` printing the project name.
  Until those run, nothing in this commit is known to compile or pass.
- Edits made, the build spec's skeleton list (section 3.1), items 1 to 10:
  1. `pom.xml`: artifactId `route-reconcile`, `<name>` `Route Reconcile`. No version, plugin or dependency change.
  2. Package root `rights` renamed `routes`: the folders and every `package` and `import` line.
  3. `LineCounter`: `MAX_TOTAL_LINES` is 3000, `DRILL_HEADROOM = 200` is added, and `count` also walks `tools/`
     when it exists (the walk is fund-report-preflight's at commit `1517c72`). `Counts`: the label reads
     "src/main, src/test and tools", and two lines computed from the constants follow the first: drill headroom
     and build limit. `CountsTest` now checks five lines; it computes the headroom and build-limit lines from the
     constants, so setting `DRILL_HEADROOM` to 0 for a drill does not break it. `LineCounterTest` gains
     fund-report-preflight's test for the `tools/` walk.
  4. `demo.cmd` and `demo.sh` replaced by fund-report-preflight's at `1517c72` (copied with `git archive`), with
     the five package-specific tokens changed to `routes`. A search of both files for the old package name finds
     nothing.
  5. `Main.DEMO_LINE` is "Route Reconcile skeleton: build and demo wiring only." and `Main` with no arguments
     prints it and exits 0, as `demo` does. `MainTest`: a no-argument test (exit 0, the demo line) replaces the
     no-argument half of the old bad-usage test, and the unknown-command test also checks the usage line.
  6. `tools/JavaCheck.java`: the fallback line names `routes.Main demo`. The JDK 22 floor stays.
  7. `.github/workflows/ci.yml` replaced by fund-report-preflight's at `1517c72`, with the upload path cut to
     `target/surefire-reports`. The workflow has not been run.
  8. `.gitattributes`: `*.txt text eol=lf` appended. The skeleton's lines stay.
  9. `README.md` (title and first line only, for now) and this file: new content.
  10. `StructureTest` copied from fund-report-preflight at `1517c72`, package renamed, and adapted as the build
     spec says: it pins `MAX_TOTAL_LINES` at 3000 and asserts the counted lines are at most
     `MAX_TOTAL_LINES - DRILL_HEADROOM`. It does not pin `DRILL_HEADROOM`. Its doc comment names the new limits.
- Two doc comments were made true again after item 4, because the new scripts compile once and do not change
  folder: `Main` (the scripts compile it into `target/demo-classes`) and `Counts.block()` (it counts the current
  folder, so `counts` is run from the repo root). No behaviour change beyond the list.
- `mvnw` and `demo.sh` are marked executable with `git update-index --chmod=+x`.
