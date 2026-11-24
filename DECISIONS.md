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

### B2. Model documents written from the build spec section 5, before the oracle step (2026-11-24)

- `docs/MODEL.md`, `docs/FORMAT.md` and `docs/ASSUMPTIONS.md` were written by the manager from the build spec
  sections 5.1 to 5.5 (build plan step 2). This step ran no Java, for the reason in B1.
- The plan order and its tie rule are fixed in `docs/ASSUMPTIONS.md` entry 8, before the oracle step.
- The man page and the RFCs are cited by option name and section number only; no text from them is copied. The
  claims were checked against the saved copies. One change came from that check: RFC 1812 section 5.2.4.3 has a
  packet with no remaining route discarded as unreachable, but that section does not itself call for an ICMP reply,
  so the documents say the model "models no ICMP reply" and do not attribute a reply to RFC 1812.
- `docs/ASSUMPTIONS.md` has the twelve entries the spec requires and four more (13 to 16). The extra entries, and
  the matching rules in `docs/FORMAT.md` and `docs/MODEL.md`, settle points that section 5 leaves open, so that the
  oracle and the builders read the same rule. Each is a model choice:
  1. Numbers (octets, prefix lengths, metrics, the capacity) are decimal digits with no sign and no leading zero.
  2. A prefix needs its `/n`. `default` is accepted in both input files as a spelling of `0.0.0.0/0`, and output
     always writes `0.0.0.0/0`.
  3. The word `unicast` is not written in `kernel.txt`; a line starting with it is refused as an unknown word.
  4. Line rules: a comment line has `#` as its first character; a blank line is empty or holds only spaces; any
     character outside printable ASCII is refused, a tab included; lines end with LF or CR LF; "1 MB" means
     1,048,576 bytes; the 400-character line limit does not count the line ending.
  5. Where a refusal is reported: a same-prefix, same-metric pair on the later route's line, naming the earlier
     one; a table over its capacity on the first entry line past the capacity; a missing capacity line on the
     first line that is not a comment or blank. A second `capacity` line is refused. A table file with a capacity
     line and no entries is an empty table, not a refusal.
  6. The printed grid writes a range as a prefix whenever its addresses are those of one prefix, whether or not
     that prefix is in either input; otherwise as `first-last`.
  7. `expected.txt`: its lines come in the order range, prefix, step, then one peak or refused line; every case
     that is not refused has exactly one peak line, also when its plan is empty; comment and blank lines are
     allowed as in the input files.
  8. Next hops sort by gateway address as unsigned values, then by device name in ASCII order.
  9. Why rule 7 takes the kernel word from the kernel's answer: unicast for forward, blackhole for drop,
     unreachable for trap. This is unambiguous while `prohibit` is refused. Drill 3 maps prohibit to trap as
     well, so whoever writes it has to revisit this word.
  10. A peak equal to the capacity fits; only a peak greater than the capacity is refused.
