# Build plan

The manager's module plan for this repo (build plan step 2). The build spec in the vault
(`35-job-targeted-projects/specs/route-reconcile.md`) and the round 3 plan (`PLAN-ROUND3.md`, sections (e) and (f))
are the contract; this file only orders the work. `docs/MODEL.md`, `docs/FORMAT.md` and `docs/ASSUMPTIONS.md` are
the model every module implements. Workers read the spec sections named in their module before writing code.

## Where the repo stands

Updated at the fixer step (`DECISIONS.md` F1), the DevOps step (D1) and the docs step (W1). Figures from
`.\demo.cmd counts` at the fixer step's commit, and the same at the docs step.

- Skeleton committed (`DECISIONS.md` B1) and its deferred checks passed (B4). Model documents committed (B2). The
  oracle's 16 cases and `cases/NOTES.md` committed (O2).
- Modules 1 to 8 built and committed (`DECISIONS.md` M1 to M8).
- Size checkpoint done (`DECISIONS.md` C1 and C2): `.\demo.cmd counts` gave 2320, over 1,950, so `probe` is not
  built and the whole cut order is applied. Cut item 4 removed the unit tests beyond the spec section 11 minimums:
  `.\demo.cmd counts` gave 1878 after it (commit `63fc8c8`), 922 under the build limit.
- The test engineer (T1), the security review (S1), the code, honesty and adversarial reviews and the fixer (F1)
  are done. `.\demo.cmd counts` gives 2800 counted lines in 64 files: the build limit exactly, so no Java line is
  left for a later step.
- The DevOps clean-clone pass is done (`DECISIONS.md` D1, `docs/evidence/timings.txt`). Its one fix was to
  `.gitattributes`; no Java file changed.
- The README text below the first screen is written (`DECISIONS.md` W1), from the finished code. No Java file
  changed, so the count is still 2800, and the README's timings are not drift-tested for want of Java lines.
- Left: the cheat sheet, acceptance, the final council review and the study notes (below).

## Before module 1: the deferred skeleton checks

The first step that runs Java runs plan step 1's pass checks under the memory guard and fixes anything forward with
a new commit: `.\mvnw.cmd -B verify` green with `StructureTest` among the tests run; `.\demo.cmd` exits 0,
compiles once and does not recompile on a second run; `.\demo.cmd counts` prints "(cap 3000)", "Drill headroom:
200" and "Build limit: 2800"; `.\mvnw.cmd -o -B validate` prints "Route Reconcile"; `git ls-files --eol demo.cmd`
shows `w/crlf`.

## Rules for every module

- **Memory guard (spec 3.2).** Before every Maven or demo run, record free memory with
  `[math]::Round((Get-CimInstance Win32_OperatingSystem).FreePhysicalMemory / 1024)` in
  `C:\scratch\route-reconcile-memory.log`, written with an editor, never into the repo. Below the floor, wait and
  check every 2 minutes for at most 30 minutes, then stop and report. Never lower the floor, never close a program
  that is not yours. One JVM-heavy step at a time. `$env:MAVEN_OPTS = "-Xmx512m"` and `"-DargLine=-Xmx512m"` are
  allowed.
- **Shared code rules (spec 3.3).** `Locale.ROOT` in all formatting and no `.formatted(`; UTF-8 stated on every
  read; no sleeps, threads, network, reflection or frameworks; `TreeMap`, `TreeSet`, `ArrayList` and `ArrayDeque`,
  never `HashMap` or `HashSet`; addresses held as `long` and compared unsigned; classes under 150 lines as an aim and
  200 as a hard limit; lines at most 120 characters; ASCII source, docs and output; forward slashes in printed
  paths; every test class name ends in `Test`. Main code has no randomness; a seeded test uses one
  `new java.util.Random(seed)` per test method.
- **Interfaces.** The public signatures in spec section 6 are the contract. Private helpers are the worker's
  choice.
- **The model documents are the rule.** A gap or an ambiguity goes to the manager, who adds or clarifies an entry
  in `docs/ASSUMPTIONS.md` and logs it in `DECISIONS.md`. Workers do not decide it in code alone.
- **Oracle files are never edited to make a test pass.** When a case fails, the module stops and reports the case,
  the line, the expected value and the tool's value. The manager settles it as spec section 8, step 5 says, and
  logs it.
- **Wording.** Every worker brief carries the token lists of spec section 18.1. Those lists, and any grep pattern
  for them or for the dash characters, are never written into the repo: no hygiene test holds such a pattern; the
  greps run from the spec at acceptance (ground rule 30). Commissioned voice in comments and docs.
- **Size.** `StructureTest` fails above 2,800 counted lines. Each module records `.\demo.cmd counts` before and
  after in its commit report. A module that goes past its line budget below stops at the smallest honest version
  and reports to the manager before going further. Over the build limit means stop and apply the cut order in spec
  section 17, never a recorded deviation.
- **Commits.** Commit when the module's tests and `.\mvnw.cmd -B verify` are green. Conventional message, no
  company name, ending with the `Co-Authored-By` line. Local commits only.

## Modules, in build order

Line budgets are allocations of counted lines (main plus test, the `LineCounter` rule), not measurements.

| # | Module | Depends on | Line budget | Criteria served (spec section 9) |
|---|---|---|---|---|
| 1 | Source guards (hygiene, part 1) | skeleton checks | 140 | 13, 16, 1 |
| 2 | Addresses, prefixes and the trie | skeleton checks | 230 | 11, 5, 7, 12, 1 |
| 3 | Answers and the table model | 2 | 170 | 6, 10, 15, 1 |
| 4 | The two readers | 2, 3 | 300 | 12, 5, 1 |
| 5 | Kernel selection and the reconciler | 3, 4, oracle cases committed | 260 | 6, 8, 1 |
| 6 | The planner, step check and apply (size checkpoint after) | 5 | 260 | 6, 9, 10, 5, 8, 1 |
| 7 | Grid and plan printers | 6 | 190 (revised at the checkpoint) | 15, 2, 1 |
| 8 | Command line, sample, counts and the drift tests | 7 | 290 net of the replaced `Main` and `MainTest` (revised at the checkpoint; no `probe`) | 2, 3, 4, 5, 14, 15, 16, 25, 1 |

Modules 1 to 4 can run while the oracle step runs (spec section 8: the prefix type, the trie and the readers may be
built in parallel). Module 5 starts only after the oracle's cases are copied back and committed.

The first plan put the checkpoint at 1,721 if every module kept its budget. Modules 2 to 6 each went over theirs
(`DECISIONS.md` M2 to M6) and the checkpoint measured 2320. After cut item 4 the count is 1878 (`DECISIONS.md` C2).
Allocations from there: module 7 190, module 8 290, the test engineer about 300, the reviews and fixer about 80,
leaving about 60 under the build limit of 2,800. These are allocations, not measurements. The cut order is used up,
so there is nothing left to cut: a module that reaches its budget stops at the smallest honest version and reports,
and never takes lines from the test engineer's allocation, which holds tests on the never-cut list.

### Module 1. Source guards (hygiene, part 1)

Spec sections 3.3 and 9, criteria 13 and 16. Copied from fund-report-preflight at commit `1517c72` (read only, with
`git -C C:\Users\Alex\Projects\fund-report-preflight show 1517c72:<path>`), package renamed to `routes`, adapted:

- `RepoFiles`: the shared file helpers for the hygiene tests (files under a folder by suffix, the path shown with
  forward slashes, the offset of the first non-ASCII byte).
- `AsciiSourceTest`: every text file in the repo is ASCII (`.java`, `.md`, `.yml`, `.cmd`, `.sh`, `.properties`,
  `.txt`, `.xml`, `LICENSE`, `mvnw`, `.gitattributes`, `.gitignore`), with `.git` and `target` not walked and no
  file exempt. Keeps its self-test that a non-ASCII byte is found at its offset.
- `DeterminismRulesTest`: the scan of spec 3.3 over `src/main/java`, with `new Random(` banned in any form (main
  code has no randomness at all) and `String.format(` allowed only with `Locale.ROOT` first. Keeps its self-test
  that each banned call is reported with its line.

Neither test holds a pattern for the dash characters, the company-name list or the wording list.

Done when `.\mvnw.cmd -B "-Dtest=AsciiSourceTest,DeterminismRulesTest" test` passes and `.\mvnw.cmd -B verify` is
green.

### Module 2. Addresses, prefixes and the trie

Spec sections 3.3 (unsigned addresses), 5.1 (next hops), 5.3 (the address after a prefix), 6 rows `routes.addr`
and `routes.trie`; `docs/MODEL.md` section 1; `docs/FORMAT.md` section 1, tokens.

- `routes.addr.Ipv4Address`: `record Ipv4Address(long value)`, range-checked 0 to 4294967295, `parse(String)` per
  the ADDRESS token (four numbers 0 to 255, no sign, no leading zero), `toString()` as `a.b.c.d`, `Comparable` in
  unsigned order.
- `routes.addr.Ipv4Prefix` (core): `record Ipv4Prefix(Ipv4Address first, int length)`; `parse(String)` accepts
  `a.b.c.d/n` and `default`, refuses host bits set with the nearest valid prefix in the message (same length, host
  bits cleared), and refuses a missing or bad length; `last()`, `afterLast()` (empty when `last` is
  255.255.255.255), `contains(Ipv4Address)`; ordered by first address then length; `toString()` as `a.b.c.d/n`.
  Parse failures throw `IllegalArgumentException`; the readers turn them into refusals with file and line.
- `routes.addr.NextHop`: `record NextHop(Ipv4Address via, String dev)`, ordered by address then device name in
  ASCII order.
- `routes.trie.LpmTrie<V>` (core): binary, one address bit per level, at most 33 levels, no recursion. `put`,
  `remove`, `longestMatch`, `size`.

Tests: `Ipv4AddressTest` (both ends of the range, a leading zero refused, unsigned order of 10.x before 198.51.100.x
and 203.0.113.x); `Ipv4PrefixTest` (every length 0 to 32: first, last, address after, both ends contained and the
neighbours outside; host bits set with the suggested prefix in the message; no address after for `0.0.0.0/0` and
for a prefix ending at 255.255.255.255); `LpmTrieTest` (nested prefixes, `/0` and `/32`, a match at both ends of a
prefix, remove then look up again, size). The exhaustive unsigned edges (`UnsignedOrderTest`) and the trie against
a linear scan are the test engineer's.

Done when `.\mvnw.cmd -B "-Dtest=Ipv4AddressTest,Ipv4PrefixTest,LpmTrieTest" test` passes and `.\mvnw.cmd -B
verify` is green.

### Module 3. Answers and the table model

Spec sections 5.1 (answers, next-hop sets, equality), 5.4 (capacity is never checked by the table), 6 rows
`routes.model` and the `OpKind` and `Op` types of `routes.plan`, 10.1 (the shown form); `docs/MODEL.md` sections 2
and 3.

- `sealed interface Answer` with `Forward(SortedSet<NextHop> hops)` (one or more hops, stored unmodifiable),
  `Drop()`, `Trap()`, `NoRoute()`, each with `describe()` (the `expected.txt` form) and `show()` (the printed form).
  Equality as `docs/MODEL.md` section 3 says.
- `enum RouteType { UNICAST, BLACKHOLE, UNREACHABLE }`, `record KernelRoute(...)`, `record Match(...)` as spec 6.
- `final class ForwardingTable` as spec 6: `capacity()`, `size()`, unmodifiable `entries()`, `lookup` through an
  `LpmTrie`, `with(Op)` returning a new table with the same capacity. Neither the constructor nor `with` checks
  capacity.
- `routes.plan.OpKind` and `routes.plan.Op(kind, prefix, answer, before)`, with these field rules: `ADD` carries the
  kernel's answer and `before` `NoRoute`; `CHANGE` carries the kernel's answer and the table's previous answer;
  `DELETE` carries `NoRoute` and the table's previous answer.

Tests: `AnswerTest` (both forms for each answer, hops sorted by unsigned address then device, sets equal in any
order); `ForwardingTableTest` (longest match, `none` with no match, `with` for each kind leaves the old table
unchanged, no capacity check in the constructor or `with`, `entries()` unmodifiable).

Done when `.\mvnw.cmd -B "-Dtest=AnswerTest,ForwardingTableTest" test` passes and `.\mvnw.cmd -B verify` is green.

### Module 4. The two readers

Spec sections 5.2 (all of it), 6 row `routes.read`, 11 row Readers, 18 item 4 (the security focus); `docs/FORMAT.md`
sections 1 to 4.

- `InputException extends RuntimeException` with `file()`, `line()` (0 for a whole-file refusal) and
  `getMessage()`.
- One shared line source for both readers: checks with `LinkOption.NOFOLLOW_LINKS` that the path is a regular file
  and not a symbolic link, checks the size (at most 1,048,576 bytes) before reading, decodes UTF-8 with malformed
  input reported, refuses a line over 400 characters or with a character outside printable ASCII, skips comment
  and blank lines, splits on single spaces and refuses a leading, trailing or double space.
- `KernelRouteReader.read(Path) -> List<KernelRoute>`, routes in file order with their line numbers. It alone
  refuses a same-prefix, same-metric pair, on the later line, naming the earlier one.
- `TableReader.read(Path) -> ForwardingTable`, refusing everything `docs/FORMAT.md` section 3 lists, including more
  entries than the capacity on the first entry line past it.
- Every class under 200 lines.
- `ProhibitRouteTest`, the hand-written slot: annotated
  `@Disabled("Left for Alex to write by hand: the prohibit route type, read and mapped to trap. See the cheat sheet, drill 3.")`
  word for word, with a body that compiles against today's code. It is the one skipped test of criterion 1.

Tests: `KernelRouteReaderTest` and `TableReaderTest` for every accepted shape (at least 8 across the two: blackhole,
unreachable, one-hop unicast, a two-hop `nexthop` set, `default`, with and without `metric`, comment and blank
lines, CR LF endings, an empty table, forward with one and with two hops, drop, trap), the same-prefix,
same-metric refusal with both line numbers, the capacity overflow line, and the whole-file refusals made in files
under `target/` and never committed (at least 3: over 1 MB, not a regular file, no line that is not a comment or
blank, and a symbolic link where this machine can create one; where it cannot, the not-a-regular-file check on a
folder stands in, and the test never skips). The `bad/` refusal folders and `RefusalCaseTest` are the test
engineer's.

Done when `.\mvnw.cmd -B "-Dtest=*ReaderTest,ProhibitRouteTest" test` passes with `ProhibitRouteTest` skipped and
`.\mvnw.cmd -B verify` is green with exactly 1 skipped test.

### Module 5. Kernel selection and the reconciler

Starts after the oracle's cases are committed. Spec sections 5.1 (the why vocabulary), 5.3, 6 row
`routes.reconcile`, 8 step 5, 11 rows Oracle cases and Ranges; `docs/MODEL.md` sections 4 and 6.

- `KernelRoutes.desired(List<KernelRoute>) -> SortedMap<Ipv4Prefix, Answer>` (core): lowest metric per prefix,
  types mapped as `docs/MODEL.md` section 2, `IllegalArgumentException` on a tie the reader should have refused.
- `Probes.of(a, b) -> SortedSet<Ipv4Address>`: `docs/MODEL.md` 6.2.
- `PrefixDiff` with `Kind { MISSING, EXTRA, DIFFERENT }`, and `DisagreementRange(first, last, kernel, table, why)`.
- `Reconciler` (core): `prefixDiffs` (6.1) and `ranges` (6.3, one range per maximal run, split where either matched
  prefix changes; the why text by the seven rules of 6.4, in order).
- A test-only case helper: lists the folders under `cases/`, reads each through the two readers, and reads
  `expected.txt` into typed lines (`docs/FORMAT.md` section 6).

Tests: `KernelRoutesTest` (lowest metric wins whatever the types, the tie throws, the type mapping);
`ReconcilerTest` (a run splits where a matched prefix changes although both answers stay the same, at least 2;
the probe set holds 0.0.0.0 and no address after 255.255.255.255); `CaseFactoryTest`, a `@TestFactory` over every
folder in `cases/` with one dynamic test per expected line, checking the `range` and `prefix` lines both ways
(every expected line is produced and every produced line is expected). Module 6 adds the other line kinds. A
mismatch is reported to the manager, never fixed by editing `expected.txt`.

Done when `.\mvnw.cmd -B "-Dtest=KernelRoutesTest,ReconcilerTest,CaseFactoryTest" test` passes and `.\mvnw.cmd -B
verify` is green.

### Module 6. The planner, step check and apply (size checkpoint after)

Spec sections 5.4, 6 row `routes.plan`, 9 criteria 6, 9 and 10, 11 rows Teeth, Convergence and Contrast per rule;
`docs/MODEL.md` section 7; `docs/ASSUMPTIONS.md` entries 7 to 9.

- `sealed interface PlanResult` with `Plan(List<Op> steps, int peak, int capacity)` and `Refused(int peak, int
  capacity)`; `record StepViolation(step, address, oldAnswer, newAnswer, seen)`.
- `Planner` (core): `plan` (the order and tie rule of `docs/ASSUMPTIONS.md` entry 8; the peak as the number of
  distinct prefixes in either table; refused when the peak is greater than the capacity, the only capacity
  comparison in the code), `check` (every probe after every step, old or new answer, each violation naming the
  step and the address), `apply` (`ForwardingTable.with` per operation, no capacity check).

Tests: `PlannerTest` (the order and the tie rule on a small table, refused at capacity plus one and planned at the
capacity, `apply` past the capacity does not throw); `CaseFactoryTest` extended to the `step`, `peak` and
`refused` lines; `StepCheckTest` with the real plan giving no violation on every committed case (the test engineer
adds the two naive-planner contrasts to this class); `ConvergenceTest` over every case that is not refused:
applying the plan leaves no prefix difference and no range, and planning again gives an empty plan (the test
engineer adds seeded pairs); `RuleContrastTest`, the six contrasts of spec 11 on the committed cases: a first-match
lookup differs on `quiet-misroute`, choosing the highest metric gives no disagreement on `lowest-metric`, a list
comparison reports a difference on `equal-cost-order`, mapping both blackhole and unreachable to drop hides one
range on `blackhole-vs-unreachable`, a traffic-only comparison plans nothing on `harmless-extra`, and raising the
capacity by one lets `table-too-small` plan.

Done when `.\mvnw.cmd -B "-Dtest=PlannerTest,CaseFactoryTest,StepCheckTest,ConvergenceTest,RuleContrastTest" test`
passes and `.\mvnw.cmd -B verify` is green.

**Size checkpoint (spec section 17, plan step 5).** After module 6 the trie, both readers, the reconciler and the
planner are green. The manager runs `.\demo.cmd counts` and writes the figure into `DECISIONS.md`:

- at or under 1,800: module 8 may build the `probe` command;
- over 1,800: `probe` is not built;
- over 1,950: the cut order is applied now, in order: `probe`; seeded pairs outside the two /20 universes in
  `ConvergenceTest`; the per-prefix list in `reconcile`'s printed output; unit tests beyond the spec section 11
  minimums; `MainTest` cases beyond one per exit code.

Result: 2320, so all five items are applied (`DECISIONS.md` C1 and C2). Items 1, 3 and 5 change module 8's brief
below, item 2 changes the test engineer's work, and item 4 removed tests from modules 2 to 6 and holds modules 7 and
8 to the spec section 11 minimums.

### Module 7. Grid and plan printers

Spec sections 10.1 and 10.2, 11 row Printing; `docs/MODEL.md` sections 3 and 6.3 (the shown form, ranges written
as a prefix or `first-last`).

- `GridPrinter.grid(String caseName, List<DisagreementRange>)`: the title line, the header, the columns, the
  two-line entries with the why text under each, the fallback line when entry line 1 would pass 100 characters,
  and the single line `every address goes the same way on both sides` when there is no range.
- `PlanPrinter.plan(PlanResult)`: the plan header with peak and capacity, `plan: nothing to change`, `plan refused:
  needs <p> entries at its peak; the table holds <c>`, and the step lines (number right-aligned in 3, kind padded
  to 8, prefix padded to the longest plus 2, the shown answer for add and change). No line ends in a space.

Tests, at the spec section 11 minimums and no more (cut item 4 holds new tests too): `GridPrinterTest` (one test
per why rule 1 to 7, the fallback line, and the grid and plan of every committed case at or under 100 characters
with no trailing space); `PlanPrinterTest` (add, change, delete, empty, refused). Since the checkpoint these carry
two checks that left with the removed unit tests:

- The seven why rules are tested only here. Build each rule's range through `Reconciler.ranges` on small in-memory
  tables, the plural form of rule 5 included (no committed case reaches it), and check the two-line entry. The
  tables of the removed why-rule test may be reused: `git show 7ddac24:src/test/java/routes/reconcile/ReconcilerTest.java`.
  One `@TestFactory` with a dynamic test per rule is enough.
- `Answer.show()` is tested only here. The change step of `PlanPrinterTest` uses a two-hop answer, so the joined
  form `via A D, A D` is checked.

Budget 190 counted lines (an allocation, revised at the checkpoint): about 90 main and 100 test.

Done when `.\mvnw.cmd -B "-Dtest=GridPrinterTest,PlanPrinterTest" test` passes and `.\mvnw.cmd -B verify` is green.

### Module 8. Command line, sample, counts and the drift tests

Spec sections 3.1 item 5 (`Main` and `MainTest` replaced), 6 rows `routes.Main` and `routes.report`, 9 criteria 2
to 5, 14 to 16 and 25, 10.2, 12 (the first-screen contract), 17 (the cut order).

Changed at the checkpoint (`DECISIONS.md` C1 and C2), because the count there was 2320:

- Cut item 1: no `probe` command, and criterion 28 is dropped. The usage line does not name it.
- Cut item 3: `reconcile` prints no per-prefix list. `Reconciler.prefixDiffs` and `CaseFactoryTest` keep the
  prefix differences.
- Cut item 5: `MainTest` holds one test per exit code and no more.
- Cut item 4: no unit test beyond the ones named below.

- `Main`: no arguments or `demo` runs `cases/two-uplinks` under the repo root read from the `routes.root` system
  property (default: the current folder) and prints the grid, the plan, the result sentence, one disclaimer line
  and `more: reconcile cases/two-uplinks`. `reconcile <case-dir>` prints the title, grid, plan and result sentence.
  `sample` prints the README block and the result sentence. `counts` prints `Numbers.page()`. Exit codes: 0
  success, 1 plan refused, 2 usage or input error (the refusal printed as `docs/FORMAT.md` section 4 says, whole-file
  refusals included). Nothing is written outside `target/`.
- `SampleOutput.block()` and `SampleOutput.result()`; `Numbers.page()`, the counts block and a per-case summary,
  the text of `docs/NUMBERS.md`. `docs/NUMBERS.md` is pasted from `.\demo.cmd counts` with an editor as UTF-8,
  never with `>` in Windows PowerShell 5.1. From here on, every code change refreshes it.
- `README.md`: this module writes only what the drift tests check, as spec section 12's table fixes it: the title,
  the first line (already there), the `sample:start` and `sample:end` markers around the block pasted from
  `.\demo.cmd sample`, the result sentence, the disclaimer and role line drafts given in spec 12, the run line, and
  a `## How it works` heading. The text below the first screen is the docs step, not this module.

Tests: `MainTest` replaced, one test per exit code: 0 (`demo` with no arguments: the title, a `plan:` line, the
result sentence, the disclaimer and the `more:` hint), 1 (`reconcile cases/table-too-small`: the refused line with
both numbers) and 2 (an input error from a malformed case folder made under `target/`, printed as `docs/FORMAT.md`
section 4 says); `AsciiOutputTest` (every command's output is ASCII, so it runs `demo`, `reconcile`, `sample` and
`counts` through `Main` and covers their dispatch);
`FixturePathCaseTest` (every path the code opens by a fixed name exists on disk in the same letter case, every folder
under `cases/` holds `kernel.txt`, `table.txt` and `expected.txt` and has a lower-case name, every folder under
`src/test/resources/bad/` that exists holds `kernel.txt`, `table.txt` and `refusal.txt`); `ReadmeBlocksTest` (the
README block between the sample markers equals `sample`'s output, and `docs/NUMBERS.md` equals `Numbers.page()`,
with carriage returns and path separators normalised); `ReadmeFirstScreenTest` (the spec 12 contract above the
first `## ` heading: at most 38 lines counting every line, a first sentence of at most 25 words containing none of
FIB, RIB, LPM, TCAM, ECMP, CIDR, netlink or trie, one code block of at most 20 lines with no line over 100
characters, the result sentence after the block and then the disclaimer and role line, no counts block, no "What
this shows", no run of 16 or more hex characters, no word "seed"; and no JUnit test count anywhere in the README).
The hygiene tests copied from fund-report-preflight at `1517c72` are adapted to this layout (`docs/NUMBERS.md`,
`docs/evidence/timings.txt`).

Budget 290 counted lines net of the replaced `Main` and `MainTest` (an allocation, revised at the checkpoint).

Done when `.\mvnw.cmd -B "-Dtest=MainTest,AsciiOutputTest,FixturePathCaseTest,ReadmeBlocksTest,ReadmeFirstScreenTest" test`
passes, `.\mvnw.cmd -B verify` is green with exactly 1 skipped test, `.\demo.cmd` exits 0 and `.\demo.cmd counts`
prints the text of `docs/NUMBERS.md`.

## Not in this plan

Each of these is its own step in plan section (e), run by the orchestrator:

- The oracle step (cases and `cases/NOTES.md`).
- The test engineer: the exhaustive /20 universes, the seeded table pairs, the two naive planners and their
  `StepCheckTest` contrasts, the linear scan and `TrieAgainstLinearScanTest`, the `bad/` refusal folders and
  `RefusalCaseTest`, `UnsignedOrderTest`, and the universe pairs in `ConvergenceTest`. About 300 counted lines (an
  allocation). Changed at the checkpoint (`DECISIONS.md` C2):
  - Cut item 2: `ConvergenceTest` gets the pairs of the two /20 universes only, no seeded pairs outside them.
  - Cut item 4 removed unit tests whose checks now rest on this step. `UnsignedOrderTest` takes the unsigned order of
    addresses, prefixes and next hops (an equal-cost set in reordered form), the probes at 127.255.255.255 and
    128.0.0.0, and no address after the last. `TrieAgainstLinearScanTest`'s seeded tables include `/0` and `/32` and
    put-then-remove sequences. The two `StepCheckTest` contrasts check the step and the address of a violation, as
    the removed `PlannerTest` did (`git show 7ddac24:src/test/java/routes/plan/PlannerTest.java`); until they exist,
    no test shows the step check finding a violation.
  - No committed case has two deletes of different lengths, so deletes shortest first rests on the universes: the
    seeded pairs sometimes hold nested prefixes on one side only, with different answers.
  - The `bad/` folders take the line refusals that left the Java reader tests: the same-prefix, same-metric pair
    (also with `default` against `0.0.0.0/0`), the entry past the capacity, missing and bad prefix lengths, and a
    leading zero in an address. A folder that breaks more than one rule is reported in the order of
    `docs/ASSUMPTIONS.md` entry 14.
- The code, security, honesty and adversarial reviews, and the fixer.
- The DevOps clean-clone pass and `docs/evidence/timings.txt`.
- The README text below the first screen, the cheat sheet, acceptance and `docs/evidence/acceptance.txt`, the final
  council review and the study notes.
