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

## Oracle step

### O1. The oracle folder was prepared (2026-11-24)

- Prepared by the manager after commit `706680e` (the model documents). This step ran no Java.
- `C:\scratch\round3-oracle\route-reconcile\` did not exist beforehand (`ls` of `C:\scratch\round3-oracle`
  reported no such folder), so nothing was renamed.
- Commands, in Git Bash, from the repo root:

  ```
  mkdir -p /c/scratch/round3-oracle/route-reconcile
  cp docs/MODEL.md docs/FORMAT.md docs/ASSUMPTIONS.md /c/scratch/round3-oracle/route-reconcile/
  cp /c/scratch/round3-sources/systems-linux-networking/ip-route-8.txt \
     /c/scratch/round3-sources/systems-linux-networking/rfc1812.txt \
     /c/scratch/round3-sources/systems-linux-networking/rfc4632.txt \
     /c/scratch/round3-sources/systems-linux-networking/rfc5737.txt /c/scratch/round3-oracle/route-reconcile/
  ```

  Then `BRIEF.md` was written into the folder with an editor. A SHA-256 comparison with `git show HEAD:docs/<file>`
  confirmed that the three model documents in the folder are the committed ones.
- Files given: `MODEL.md`, `FORMAT.md`, `ASSUMPTIONS.md` (from `docs/`); `ip-route-8.txt`, `rfc1812.txt`,
  `rfc4632.txt`, `rfc5737.txt` (from `C:\scratch\round3-sources\systems-linux-networking\`, saved 2026-11-24);
  `BRIEF.md`. No source code and no tests.
- The brief holds the required case table of build spec section 8, the case budgets of 8.1, the print layout of
  10.1 and 10.2 (for the two-uplinks block length check), the `expected.txt` format, the build spec's token lists
  and the rule that none of the brief's wording or token lists goes into any returned file. The brief stays in the
  scratch folder and is never copied into this repo.
- Folder listing before the oracle step (`ls -l` and `sha256sum *` in the folder):

  ```
  -rw-r--r-- 1 Alex 197121   8051 Nov 24 18:20 ASSUMPTIONS.md
  -rw-r--r-- 1 Alex 197121  16795 Nov 24 18:21 BRIEF.md
  -rw-r--r-- 1 Alex 197121   8224 Nov 24 18:20 FORMAT.md
  -rw-r--r-- 1 Alex 197121  17229 Nov 24 18:20 MODEL.md
  -rw-r--r-- 1 Alex 197121  31066 Nov 24 18:20 ip-route-8.txt
  -rw-r--r-- 1 Alex 197121 416231 Nov 24 18:20 rfc1812.txt
  -rw-r--r-- 1 Alex 197121  67518 Nov 24 18:20 rfc4632.txt
  -rw-r--r-- 1 Alex 197121   7479 Nov 24 18:20 rfc5737.txt

  679e8013fa447f1ba354eccf527d433e2ce7dafa5d8f4f39563468a8056fe4b2 *ASSUMPTIONS.md
  148217aba08c8f872e47f4902a9d502bbbc1826edadb2a831f6f20235fa433b3 *BRIEF.md
  7bed886deba8fddc40fc6d69a83e85f80dae4179575e44d60e19e1c791cc224f *FORMAT.md
  6d40342d324ee7b0fa7582c654dd78a127f75c732420797c1a1b4241a4d040e7 *MODEL.md
  82e20d42eea2c68acbe1bf24bc17bca043863212570d3db9a43a1ed79feaa98f *ip-route-8.txt
  8fbeb558376c5e133df472c6911f413d3b5e37a2436cfe62549693edd9851a91 *rfc1812.txt
  b18d076d418e74d6dd7467300f634c1bd9fc4ecf60739462b7ebb6dcfbdbbdbf *rfc4632.txt
  7f485a87ccdf896c603348242c4b7947e257b98338e90713162fc962e84ab5ca *rfc5737.txt
  ```

- The oracle writes `cases/<name>/kernel.txt`, `table.txt` and `expected.txt` for the 13 required cases (and at
  most three more) and `cases/NOTES.md`, all inside that folder. The folder listing after the oracle step, the
  copy-back command and the commit hash are recorded here at copy-back.

### O2. The oracle's cases were copied back and committed (2026-11-24)

- The oracle author worked only in the scratch folder and returned the 13 required cases, three extra cases
  (`adjacent-runs`, `partial-cover`, `two-devices`) and `NOTES.md`, all under `cases/` there. It reported that it
  ran no Java. The copy-back step ran no Java either (memory guard, B1). Its report reached the manager cut short;
  the returned files and `cases/NOTES.md` are the record of its working.
- Folder listing before the oracle step: O1. Folder listing after it (`ls -l`, `ls -l cases`, then per case the
  sizes in bytes of `kernel.txt`, `table.txt` and `expected.txt`):

  ```
  -rw-r--r-- 1 Alex 197121   8051 Nov 24 18:20 ASSUMPTIONS.md
  -rw-r--r-- 1 Alex 197121  16795 Nov 24 18:21 BRIEF.md
  -rw-r--r-- 1 Alex 197121   8224 Nov 24 18:20 FORMAT.md
  -rw-r--r-- 1 Alex 197121  17229 Nov 24 18:20 MODEL.md
  drwxr-xr-x 1 Alex 197121      0 Nov 24 18:39 cases
  -rw-r--r-- 1 Alex 197121  31066 Nov 24 18:20 ip-route-8.txt
  -rw-r--r-- 1 Alex 197121 416231 Nov 24 18:20 rfc1812.txt
  -rw-r--r-- 1 Alex 197121  67518 Nov 24 18:20 rfc4632.txt
  -rw-r--r-- 1 Alex 197121   7479 Nov 24 18:20 rfc5737.txt

  -rw-r--r-- 1 Alex 197121 33584 Nov 24 18:39 NOTES.md
  drwxr-xr-x 1 Alex 197121     0 Nov 24 18:33 adjacent-runs
  drwxr-xr-x 1 Alex 197121     0 Nov 24 18:33 blackhole-vs-unreachable
  drwxr-xr-x 1 Alex 197121     0 Nov 24 18:33 default-only
  drwxr-xr-x 1 Alex 197121     0 Nov 24 18:33 equal-cost-order
  drwxr-xr-x 1 Alex 197121     0 Nov 24 18:33 harmless-extra
  drwxr-xr-x 1 Alex 197121     0 Nov 24 18:33 host-routes
  drwxr-xr-x 1 Alex 197121     0 Nov 24 18:32 in-sync
  drwxr-xr-x 1 Alex 197121     0 Nov 24 18:33 low-and-high
  drwxr-xr-x 1 Alex 197121     0 Nov 24 18:33 lowest-metric
  drwxr-xr-x 1 Alex 197121     0 Nov 24 18:33 nested-adds
  drwxr-xr-x 1 Alex 197121     0 Nov 24 18:34 partial-cover
  drwxr-xr-x 1 Alex 197121     0 Nov 24 18:32 quiet-misroute
  drwxr-xr-x 1 Alex 197121     0 Nov 24 18:33 split-into-halves
  drwxr-xr-x 1 Alex 197121     0 Nov 24 18:33 table-too-small
  drwxr-xr-x 1 Alex 197121     0 Nov 24 18:34 two-devices
  drwxr-xr-x 1 Alex 197121     0 Nov 24 18:32 two-uplinks

  adjacent-runs              202 52 390
  blackhole-vs-unreachable   134 45 236
  default-only               122 50 205
  equal-cost-order           282 169 18
  harmless-extra             125 97 69
  host-routes                208 99 210
  in-sync                    275 204 18
  low-and-high               233 196 681
  lowest-metric              194 54 207
  nested-adds                220 52 489
  partial-cover              153 99 262
  quiet-misroute             169 54 206
  split-into-halves          228 95 235
  table-too-small            173 95 280
  two-devices                163 55 257
  two-uplinks                377 221 870
  ```

  `sha256sum` of the eight given files after the step matches the O1 hashes line for line, so the oracle changed
  none of them; the only new entry is `cases/`. `find . -type f` in the folder lists the eight given files, the 48
  case files and `cases/NOTES.md`, nothing else.
- Copy-back command, in Git Bash, from the repo root:

  ```
  mkdir cases && cp -r $(find /c/scratch/round3-oracle/route-reconcile/cases -mindepth 1 -maxdepth 1 -type d | sort) cases/ && cp /c/scratch/round3-oracle/route-reconcile/cases/NOTES.md cases/NOTES.md
  ```

  Only the 16 case folders and `NOTES.md` were copied. `BRIEF.md`, the three model documents and the four source
  copies stay in the scratch folder.
- Checks before the commit, all on the copied files:
  1. `diff -r` of the scratch `cases/` against the repo's `cases/` reported no difference.
  2. Every file ends lines with LF only, holds printable ASCII only, has no tab and ends with a newline.
  3. A case-insensitive grep for the company-name list of build spec section 18.1, a grep for that section's
     wording list, and a grep for both dashes (as characters, as their UTF-8 bytes, as HTML entities and as Java
     escapes) found nothing. The patterns were typed on the command line only. No word in `cases/NOTES.md` was
     replaced and no input or expected file had a hit; no file was edited after copy-back.
  4. No line of 40 or more characters in `BRIEF.md` appears in any returned file.
  5. The input files use devices `eth1` to `eth4` and gateways 192.0.2.1 to 192.0.2.5 only.
- Commit `ffd6576c49e9d4b267fd9306ed3b5b1f73d482aa`, "test: route cases and expected results from the oracle step",
  49 files. For each of the 49 paths, the SHA-256 of `git cat-file blob` equals that of the scratch file, so the
  committed content is the oracle's byte for byte. `cases/NOTES.md` falls under `* text=auto`: its blob is LF, and a
  Windows checkout with `core.autocrlf` true writes it with CR LF; the `.txt` files are pinned to LF by
  `.gitattributes`.

## Module plan

### B3. Eight build modules, with the size checkpoint after the planner (2026-11-24)

- The build plan (in the repo then, kept outside it since the publish-readiness pass) breaks the rest of the build
  spec into eight modules in dependency order, each mapped to the acceptance criteria it serves. The checkpoint
  `counts` runs after module 6, when the trie, both readers, the reconciler and the planner are green.
- The skeleton's counted lines were taken without Java, with an awk copy of the `LineCounter` rule over every
  `.java` file under `src/` and `tools/` (trimmed line empty, starting with two slashes, or inside a block comment
  opened at the start of a trimmed line: not counted). It gave 361. The same awk rule gave 3,247 for
  fund-report-preflight at `1517c72`, the figure the build spec quotes for that repo, so it matches `LineCounter`.
  The first Java step confirms 361 with `.\demo.cmd counts`.
- Source guards (`AsciiSourceTest`, `DeterminismRulesTest`) come first, so every later module is held to the ASCII
  and determinism rules from its first line. This raises the checkpoint figure by their size; the module budgets
  still put the checkpoint under 1,800 if they hold.
- `ReadmeBlocksTest` and `ReadmeFirstScreenTest` cannot pass without a README first screen, so module 8 writes the
  parts of it that spec section 12 fixes and the `sample` output pasted from the command. The README text below
  the first screen stays with the docs step.
- The test engineer's work, the reviews, DevOps, the README text, the cheat sheet and acceptance are not modules;
  they are their own orchestrator steps.

## Skeleton checks

### B4. The deferred plan step 1 checks all pass; nothing needed fixing (2026-11-24)

- Run by the DevOps step on commit `f9199e5`, the first Java in this repo. Each run was preceded by the memory
  guard of build spec section 3.2 with the 300 MB floor the orchestrator set in R3-D37: free memory read 730, 763,
  810, 768 and 775 MB before the five runs, so no run waited. The readings are logged in
  `C:\scratch\route-reconcile-memory.log`, outside the repo. `MAVEN_OPTS` was `-Xmx512m` and every Maven command
  line carried `"-DargLine=-Xmx512m"`. One run at a time.
- `.\mvnw.cmd -B verify`: BUILD SUCCESS. 14 tests run, 0 failures, 0 errors, 0 skipped: `MainTest` 4, `CountsTest`
  1, `LineCounterTest` 8, `StructureTest` 1.
- `.\demo.cmd`, with no `target\demo-classes` before it: exit 0, printed "Route Reconcile skeleton: build and demo
  wiring only.", and wrote the five classes under `target\demo-classes` in one compile, with the source copy in
  `target\demo-sources`. A second `.\demo.cmd`: exit 0, the same line, and the `Main.class` time stamp unchanged,
  so it did not recompile.
- `.\demo.cmd counts`: exit 0, no recompile. First three lines: "Java lines (non-blank, non-comment, src/main,
  src/test and tools): 361 in 8 files (cap 3000)", "Drill headroom: 200 lines held back for Alex's drills",
  "Build limit: 2800 lines (cap less drill headroom)". Longest line 119 characters (limit 120), largest class 110
  lines (limit 200). The 361 matches the awk figure in B3.
- `.\mvnw.cmd -o -B validate`: BUILD SUCCESS, printing "Building Route Reconcile 1.0.0".
- `git ls-files --eol demo.cmd`: `i/lf w/crlf attr/text eol=crlf`. `git ls-files -s mvnw demo.sh`: mode 100755
  for both.
- No check failed, so no source, script or test changed. `git status --porcelain` was empty after the runs
  (`target/` is ignored). `demo.sh` is not among the step 1 checks and was not run here; the DevOps clean-clone
  step runs it.

## Modules

### M1. Source guards copied from fund-report-preflight at 1517c72 (2026-11-24)

- Precondition: the deferred plan step 1 checks had already passed (B4), so they were not run again.
- `RepoFiles`, `AsciiSourceTest` and `DeterminismRulesTest` were read with
  `git -C C:\Users\Alex\Projects\fund-report-preflight show 1517c72:src/test/java/preflight/<name>.java` and
  adapted here, package `routes`. The source repo was not changed.
- `RepoFiles`: as copied, apart from the package and the example in one comment.
- `AsciiSourceTest`: the three exempt schema files and their check are gone, so no file is exempt. The folders not
  walked are `.git` and `target` only (`report` left the list). The suffix list is the one in module 1 of the build
  plan, kept outside this repo (`.csv` and `.xsd` left it; this repo has neither). Added: one assertion that the
  walk reached `.github/workflows/ci.yml` and `mvnw`, so a walk that found nothing cannot pass. The self-test now
  checks that byte 127 counts as ASCII and that a no-break space (bytes C2 A0) is found at its offset.
- `DeterminismRulesTest`: the banned list is the spec 3.3 list plus the extra calls fund-report-preflight already
  banned (other clocks, the default locale and zone, printf, Scanner, case changes with no locale). Main code has
  no randomness at all, so `new Random()` became `new Random(` and `new java.util.Random(`, `java.util.Random;`,
  `ThreadLocalRandom` and `SecureRandom` were added. The `String.format` rule is unchanged: `Locale.ROOT` must
  follow the open bracket directly. The self-test now covers a seeded `Random`, the full-name form, `Locale.ROOT`
  given second, and one line holding a good and a bad `String.format`.
- Two things later modules should know: the scan reads comments too, so a main-code comment naming a banned call
  fails it; and a `String.format(` with `Locale.ROOT` on the next line is reported, so main code keeps the two on
  one line.
- Neither test holds a pattern for the dash characters, the company-name list or the wording list.
- Each guard was seen to fail once on a planted file, both deleted before the commit: a `.md` file under `.github`
  holding a no-break space was reported with its offset, and a main class holding `new java.util.Random(1)` with
  its line.
- `.\demo.cmd counts`: 361 counted lines before, 501 after, so the module used 140, its whole budget. Longest line
  120 characters (limit 120), in `DeterminismRulesTest`.
- `.\mvnw.cmd -B verify`: BUILD SUCCESS, 18 tests, 0 failures, 0 errors, 0 skipped. Free memory was read before
  every Maven and demo run of this step and was never below 1,400 MB, against the 300 MB floor of R3-D37, so no
  run waited. Every reading is in `C:\scratch\route-reconcile-memory.log`.

### M2. Addresses, prefixes and the trie (2026-11-24)

- Built from spec sections 3.3, 5.1, 5.3 and 6 (rows `routes.addr` and `routes.trie`), `docs/MODEL.md` section 1
  and `docs/FORMAT.md` section 1. New: `routes.addr.Ipv4Address`, `Ipv4Prefix` and `NextHop`,
  `routes.trie.LpmTrie`, and `Ipv4AddressTest`, `Ipv4PrefixTest` and `LpmTrieTest`.
- The `Ipv4Prefix` record constructor refuses a length outside 0 to 32 and any host bit set, so every
  `Ipv4Prefix` in the program has its host bits clear. `parse` adds only the word `default` and the `/n` syntax.
  Every failure is an `IllegalArgumentException`. The messages the readers will wrap: `not an IPv4 address
  a.b.c.d: <text>`, `prefix needs a length from /0 to /32: <text>`, and, for example, `host bits set in
  192.0.2.1/24; the nearest valid prefix is 192.0.2.0/24`.
- The numbers inside an address and a prefix length are read by the package-private `Ipv4Address.number`: at most
  three ASCII digits, no sign, no leading zero. It is not shared with the readers, which need their own rule for
  `metric` (up to 4294967295) and `capacity`.
- `NextHop` does not check the NAME token (1 to 15 characters); that check belongs to the readers (module 4).
- `LpmTrie` keeps, at each node where a stored prefix ends, one entry made with `Map.entry`. So a null value is
  refused at `put`, and `longestMatch` returns an entry the caller cannot change. `remove` clears the entry and
  leaves the empty path of nodes in place for a later `put` to reuse; each stored prefix adds at most 32 nodes.
  Every walk is a loop of at most 32 steps.
- Tests: `Ipv4AddressTest` (both ends of the range, a leading zero and other malformed text refused, unsigned order
  with 10.0.0.0 before 128.0.0.0, 198.51.100.0 and 203.0.113.0, next hops by address then device in ASCII order);
  `Ipv4PrefixTest` (every length 0 to 32 for the prefixes holding 0.0.0.0, 10.1.2.3, 203.0.113.77, 255.255.255.254
  and 255.255.255.255: the last address, both ends inside, both neighbours outside, the address after or none; the
  host-bits message word for word; missing and bad lengths; `default`; the sort order); `LpmTrieTest` (nested
  prefixes put out of order, /0, /32 at both ends of the space, both ends of a /24 and its neighbours, an empty
  trie, remove then look up again, put again replacing a value, size).
- Three faults were planted together and the three classes run against them, then the files were restored from a
  copy and the restore checked with grep. A signed compare in `Ipv4Address` was caught by both sort tests, and a
  trie walk stopping one level short by both match tests at the /32s. `afterLast` turning empty one address early
  was not caught, because no tested prefix ended at 255.255.255.254, so 255.255.255.254 was added to the
  every-length addresses: 255.255.255.254/32 is now checked to have 255.255.255.255 after it.
- Oracle cases: a scratch program outside the repo (`C:\scratch\route-reconcile-m2\CaseTokens.java`, run against
  `target/classes`) read the 16 folders under `cases/` with these classes. All 128 prefix tokens and 184 address
  tokens parsed and printed back unchanged, every `range` line has FIRST at or before LAST, and in every case the
  trie agreed with a linear scan on all 114 probe addresses of the kernel and table prefixes together. No case file
  was changed. The committed trie-against-scan test is the test engineer's.
- Line budget: `.\demo.cmd counts` gave 501 counted lines before and 786 after, so the module used 285 against its
  budget of 230, 55 over (an awk copy of the `LineCounter` rule: 149 main, 136 test). This is the smallest version
  kept; the overrun is reported to the manager, as the build plan (kept outside this repo) asks. The build limit of
  2,800 is not reached; the checkpoint figure after module 6 moves up by the same 55 if the other modules keep their
  budgets.
- `.\mvnw.cmd -B "-Dtest=Ipv4AddressTest,Ipv4PrefixTest,LpmTrieTest" test`: 10 tests, 0 failures.
  `.\mvnw.cmd -B verify`: BUILD SUCCESS, 28 tests, 0 failures, 0 errors, 0 skipped. Free memory was read before
  every Maven, demo and java run of this step; no reading was below the 300 MB floor of R3-D37, so no run waited.
  Every reading is in `C:\scratch\route-reconcile-memory.log`.

### M3. Answers and the table model (2026-11-24)

- Built from spec sections 5.1, 5.4, 6 (row `routes.model`, and `OpKind` and `Op` of row `routes.plan`) and 10.1,
  and `docs/MODEL.md` sections 2 and 3. New: `routes.model.Answer` (with the nested records `Forward`, `Drop`,
  `Trap` and `NoRoute`), `RouteType`, `KernelRoute`, `Match` and `ForwardingTable`; `routes.plan.OpKind` and `Op`;
  `AnswerTest` and `ForwardingTableTest`.
- `Answer.show()` is a default method that returns `describe()`; `Forward` and `NoRoute` override it (`via A D, A D`
  and `no route`). `Forward` copies its hops into a new plain `TreeSet`, so a set handed in with another comparator
  is sorted again by `NextHop`'s own order (address unsigned, then device in ASCII order). It refuses an empty set
  and holds the copy unmodifiable. Equality is the records' own, which compares the hop sets as sets.
- `Match` refuses `none` with a prefix and any other answer without one (`docs/MODEL.md` section 3). So a table
  entry whose answer is `none` is refused when a lookup reaches it, not when the table is made.
- `KernelRoute` is a plain record with no checks and no copy of its hop set: the reader (module 4) checks that a
  unicast route has next hops and the other types have none, and should pass a new set for each route.
- `ForwardingTable` copies the given map into a new plain `TreeMap` and builds its own `LpmTrie`. `with(op)` copies
  the entries, applies the op (`ADD` and `CHANGE` put, `DELETE` removes) and builds a new table with the same
  capacity, so every op costs one copy of the table. Nothing compares the size with the capacity, and the capacity
  itself is not range-checked (the table reader checks 1 to 100000).
- `Op` makes the field rules of module 3 of the build plan (kept outside this repo) true by construction, as two
  checks: the answer is `none` only for `DELETE`, and the before answer is `none` only for `ADD`. `with` does not
  compare `before` with the table: every prefix has at most one op in a plan, and the case and convergence tests of
  modules 5 and 6 would catch an op made from the wrong table.
- `routes.model.ForwardingTable` imports `routes.plan.Op`, and `routes.plan.Op` imports `routes.model.Answer`. The
  two packages depend on each other because the spec section 6 signatures do.
- Tests: `AnswerTest` (both forms of every answer, one and two hops; hops sorted by unsigned address then device from
  a set sorted in reverse; sets equal in any order with equal hash codes, a strict subset and a different device
  not equal; an empty forward refused and the hop set unmodifiable and unaffected by later changes to the given
  set; both refusals of `Match`); `ForwardingTableTest` (longest match at both ends of a /24 inside a /23 and a
  default, and on a /32; `none` with no matching prefix and on an empty table; `with` for each kind on a new table
  while the old one keeps its entries; capacity 1 with 4 entries and 5 after an add, no exception; `entries()` a
  copy in prefix order that cannot be changed; the six wrong shapes of `Op` refused).
- Faults planted in the first version, all three together, then the files restored from a copy and the restore
  checked with grep: `Forward` keeping the given set's comparator was caught by the sort test, the table keeping the
  caller's map by the entries test, and `with` skipping a `before` check (since removed, below) by its test.
- Oracle cases: a scratch program outside the repo (`C:\scratch\route-reconcile-m3\CaseAnswers.java`, run against
  `target/classes` after the trim below) read the 16 folders under `cases/` with these classes and a scratch copy of
  the lowest-metric rule. For all 24 `range` lines, the kernel and table answers looked up at FIRST and at LAST and
  written with `describe()` equal the expected text. All 68 answer texts in `range` and `step` lines parse and are
  written back unchanged. The 26 `step` lines, applied in order with `with` and `before` taken from the table, leave
  in every case that is not refused the kernel's desired entries and the same capacity. 220 checks, no difference.
  No case file was changed.
- Line budget: `.\demo.cmd counts` gave 786 counted lines before and 1093 after, so the module used 307 against its
  budget of 170, 137 over (an awk copy of the `LineCounter` rule: 142 main, 165 test). The first green version used
  354. To reach the smallest honest version, these were removed: the `KernelRoute` checks and hop copy, the table
  constructor's refusal of a `none` entry (`Match` refuses it at lookup), the `before` check in `with`, and
  assertions that repeated others. The seven public types of spec section 6 take 142 lines without tests, against a
  budget of 170 with tests. Modules 2 and 3 together are 192 lines over their budgets (55 and 137), reported to the
  manager; the build limit of 2,800 is not reached.
- `.\mvnw.cmd -B "-Dtest=AnswerTest,ForwardingTableTest" test`: 11 tests, 0 failures. `.\mvnw.cmd -B verify`: BUILD
  SUCCESS, 39 tests, 0 failures, 0 errors, 0 skipped. Free memory was read before every Maven, demo and java run of
  this step; no reading was below the 300 MB floor of R3-D37, so no run waited. Every reading is in
  `C:\scratch\route-reconcile-memory.log`.

### M4. The two readers (2026-11-24)

- Built from spec sections 5.2, 6 (row `routes.read`), 11 (row Readers) and 18 item 4, and `docs/FORMAT.md` sections
  1 to 4. New in `routes.read`: `InputException`, `KernelRouteReader` and `TableReader` (public), and the
  package-private `LineSource` and `InputLine`; `KernelRouteReaderTest`, `TableReaderTest` and `ProhibitRouteTest`.
- `LineSource` is the one line source both readers use. In order: the path must be a regular file, checked with
  `LinkOption.NOFOLLOW_LINKS` (a symbolic link, a folder and a missing path are each refused with line 0); its size
  must be at most 1,048,576 bytes before any byte is read; the file is then opened with `NOFOLLOW_LINKS` as well and
  read with `readNBytes` up to one byte past the limit, so a file that grew after the size check is refused too.
  Each line is decoded as strict UTF-8 (malformed input reported, on its line), refused over 400 characters, and
  refused for any character outside 32 to 126. A CR is dropped only directly before an LF; any other CR is refused
  as a control character. Comment and blank lines are skipped, a leading, trailing or double space is refused, and
  a file with no content line is refused with line 0. Only the last part of the path is checked for a link; folders
  above it are not.
- `InputLine` reads one content line word by word. Every refusal names the file (`path.getFileName()`, so
  `kernel.txt` or `table.txt` in a case folder) and the line number. Parse failures from `Ipv4Prefix` and
  `Ipv4Address` keep their messages, so the host-bits message names the nearest valid prefix. The NAME rule (1 to
  15 letters, digits, `.`, `-`, `_`) is checked here, as M2 left it to the readers.
- `KernelRouteReader`: a first word of lower-case letters only, other than `default`, is read as a type word, so
  `unicast` is refused as an unexpected word (B2 item 3). The same-prefix, same-metric check keeps, per prefix, a
  map from metric to line, and refuses on the later line naming the earlier one. `default` and `0.0.0.0/0` are the
  same prefix there and in the table reader's duplicate check.
- `TableReader`: on each entry line the line's own checks come first (prefix, action, next hops, words left over),
  then the duplicate prefix, then the capacity. So an entry line past the capacity that is also malformed is
  refused for being malformed; the line number is the same either way. `docs/FORMAT.md` does not say which message
  comes first; the manager may want an entry in `docs/ASSUMPTIONS.md` before the test engineer writes `bad/`
  folders that meet both.
- Two whole-file refusals are not in the list in `docs/FORMAT.md` section 4, and both have line 0: a missing path
  ("no such file", which `Main` will meet for `cases/no-such-case`) and an I/O failure while reading ("the file
  cannot be read", with no path or exception text in the message).
- Refusal messages, from a scratch program outside the repo (`C:\scratch\route-reconcile-m4\Refusals.java`), for
  the test engineer's `refusal.txt` lines: `host bits set in 10.0.0.1/24; the nearest valid prefix is 10.0.0.0/24`;
  `prefix needs a length from /0 to /32: ...`; `not an IPv4 address a.b.c.d: 2001:db8::`; `route type local is not
  read` (also `broadcast`, `multicast`, `throw`, `nat` and `prohibit`); `unexpected word unicast` (and `proto`,
  `weight`, a second `metric`, `via` after `blackhole`); `a connected route, with dev and no via, is not read`;
  `expected via but found the end of the line` (a unicast route with no next hop); `a multipath route needs two or
  more nexthop clauses`; `duplicate next hop via 192.0.2.1 dev eth1`; `metric must be a number from 0 to
  4294967295: ...`; `a device name is 1 to 15 letters, ...`; `words must be separated by single spaces, ...`;
  `character code 9 at column 11 is not printable ASCII` (a tab); `line longer than 400 characters`; `same prefix
  and metric as line <n>: ...`. For the table: `the first line that is not a comment or blank must be capacity N,
  not ...`; `capacity must be a number from 1 to 100000: ...`; `a second capacity line`; `duplicate prefix
  0.0.0.0/0`; `forward needs at least one next hop`; `unknown action reject`; `missing action`; `more entries than
  the capacity of <c>`.
- `ProhibitRouteTest` carries the spec section 11 `@Disabled` text. With the annotation and its indent the line
  would pass the 120-character limit, so the string is split into two literals joined with `+`, as
  fund-report-preflight's drill slot is; its value is the spec text word for word. The body compiles against
  today's code: it reads `prohibit 10.7.0.0/16` and asserts one route whose type name is `PROHIBIT`. It is the one
  skipped test.
- Tests: `KernelRouteReaderTest` (blackhole, unreachable, one-hop unicast with a 15-character device name, a
  two-hop `nexthop` set given out of order, two hops with one address on two devices, `default`, with and without
  `metric` and metric 4294967295, the same prefix at two metrics, comment and blank lines, a 400-character comment,
  a last line with no line ending, each with LF and with CR LF; the tie refused on line 5 naming line 2, and
  `default` against `0.0.0.0/0`; a file of exactly 1,048,576 bytes read with its route on line 524,278, and one
  byte more refused with line 0; a symbolic link refused with line 0 while the file it points to is read; malformed
  UTF-8, a no-break space and a CR at the end of the last line, each refused on its line). `TableReaderTest`
  (forward with one and with two hops, drop, trap, `default`, comment and blank lines, with LF and CR LF; capacity
  100000 with no entries is an empty table; two entries at capacity 2 read and the next entry refused on line 6; a
  file of comments and blanks only, an empty file, a folder and a missing path, each refused with line 0). Every
  file is written under `target/reader-tests/` and never committed. The symbolic-link test falls back to the folder
  check where no link can be made and never skips; on this machine the link was made (`ls -la` showed `kernel.txt
  -> real.txt`; developer mode is on), so the link branch ran.
- Six faults were planted together and the reader tests run against them, then the files were restored from a copy
  and `diff -r` against the copy printed nothing: no link check and links followed (caught by the link test:
  opening with `NOFOLLOW_LINKS` still refused the link, but with the wrong message), `>=` in the size check (the
  1 MB test), no tie check (the tie test), the capacity compared with `>` (the capacity test, which then refused
  line 7), and no CR dropped before LF (both shape tests).
- Oracle cases: a scratch program outside the repo (`C:\scratch\route-reconcile-m4\CaseReads.java`, run against
  `target/classes`) read all 16 folders under `cases/` with the two readers: 40 routes and 34 entries, no refusal.
  With a scratch copy of the lowest-metric rule, it checked each `range` line's answers at FIRST and LAST, each
  `prefix` line's kind, each `step` line's prefix and answer, and each `peak` or `refused` line's peak (distinct
  prefixes on both sides), capacity (as read) and refusal: 198 checks, no difference. No case file was changed.
- Line budget: `.\demo.cmd counts` gave 1093 counted lines before and 1590 after, so the module used 497 against its
  budget of 300, 197 over (an awk copy of the `LineCounter` rule: 324 main, 173 test). The main code alone passes
  the budget: the two readers need the shared line rules, a word reader with a refusal for each malformed word, and
  the two formats. The clearer messages for connected routes and left-out route types (5 lines) were kept, because
  the `bad/` folders check message text. Reported to the manager; the build limit of 2,800 is not reached.
- `.\mvnw.cmd -B "-Dtest=*ReaderTest,ProhibitRouteTest" test`: 10 tests, 0 failures, 1 skipped
  (`ProhibitRouteTest`). `.\mvnw.cmd -B verify`: BUILD SUCCESS, 49 tests, 0 failures, 0 errors, 1 skipped. Free
  memory was read before every Maven, demo and java run of this step; no reading was below the 300 MB floor of
  R3-D37, so no run waited. Every reading is in `C:\scratch\route-reconcile-memory.log`.

### M5. Kernel selection and the reconciler (2026-11-24)

- Started after the oracle's cases were committed (O2). Built from spec sections 5.1, 5.3, 6 (row `routes.reconcile`),
  8 step 5 and 11 (rows Oracle cases and Ranges), and `docs/MODEL.md` sections 4 and 6. New in `routes.reconcile`:
  `KernelRoutes`, `Probes`, `PrefixDiff` (with `Kind`), `DisagreementRange` and `Reconciler`. New tests:
  `KernelRoutesTest`, `ReconcilerTest` and `CaseFactoryTest`, with the test-only case helper `routes.OracleCase`.
- `KernelRoutes.desired` keeps, per prefix, a map from metric to route and takes its first entry, the lowest metric.
  It throws `IllegalArgumentException` on any same-prefix, same-metric pair, also one above the lowest metric, with a
  message naming both lines. The reader refuses such pairs first, so this is only a second guard.
- `Reconciler.ranges` looks the desired table up through a `ForwardingTable` (its capacity, the map's size, is never
  used), as `docs/MODEL.md` section 5 says both tables are looked up the same way. It walks the probes in order: each
  probe starts a stretch that ends just before the next probe, and neighbouring stretches join while the kernel's
  `Match` and the table's `Match` both stay equal. `Match` equality compares the prefix as well as the answer, so a
  run ends where either matched prefix changes. A run whose answers differ is a range; the last one ends at
  255.255.255.255 when no probe follows it.
- The why text applies the seven rules of `docs/MODEL.md` 6.4 in order. Rule 1 is checked as written (no T and a
  kernel answer that is not none), although a range with no T always has a kernel answer. Rule 7 takes the kernel
  word from the kernel's answer (B2 item 9). In a `PrefixDiff`, the side that lacks the prefix has the answer none.
- `OracleCase` reads every folder under `cases/`, sorted by name, through the two readers, and reads `expected.txt`
  into typed lines: a `Kind` named by the first word (a word that names no kind is refused) and the whole text.
  Comment and blank lines are skipped. `CaseFactoryTest` makes one dynamic container per case, with one dynamic test
  per `range` and `prefix` line (the tool produces that line) and one test that the tool's `range` and `prefix` lines
  equal the expected ones in the same order, so no line is produced that is not expected. It needs at least 13
  folders. The 16 cases hold 24 `range` and 28 `prefix` lines, so it runs 68 dynamic tests. The `step`, `peak` and
  `refused` lines are read but not yet checked; module 6 adds them.
- Oracle cases: every `range` and `prefix` line matched; no mismatch to report, and no case file was changed. A
  scratch program outside the repo (`C:\scratch\route-reconcile-m5\CaseWhys.java`, run against `target/classes`)
  printed the matched prefixes and why text of all 24 ranges; each why text equals the one `cases/NOTES.md` gives
  for that range. No case reaches the plural form of rule 5 (`cases/NOTES.md` says so too); `ReconcilerTest` covers
  it.
- Tests: `KernelRoutesTest` (the lowest metric wins over each other type, wherever it is listed, with metric
  4294967295 against 0; unicast maps to forward with its whole set, blackhole to drop, unreachable to trap; a tie
  above the lowest metric throws, naming both lines). `ReconcilerTest` (prefix differences of each kind with both
  answers, an equal set in another order not listed, empty tables giving nothing; a run split where the kernel's
  matched prefix changes and back, three ranges with the same pair of answers; a run split where the table's
  matched prefix changes, two ranges; every why rule in order, with both forms of rule 5, a superset for rule 6 and
  three forms of rule 7; the probe set holding 0.0.0.0, 127.255.255.255 and 128.0.0.0, and no address after
  255.255.255.255).
- Four faults were planted together and the three test classes run against them; then the files were restored from
  a copy and `diff` against the copy printed nothing. Keeping the highest metric was caught by `KernelRoutesTest`
  and the `lowest-metric` case; no after-last probe by the probe test and the case lines; the singular form for
  every rule 5 text by the why test. Joining stretches on equal answers alone, run again as the only fault, was
  caught by both split tests and by the `adjacent-runs` case (`nested-adds` does not catch it, because its two
  kernel answers differ).
- Line budget: `.\demo.cmd counts` gave 1590 counted lines before and 1985 after, so the module used 395 against its
  budget of 260, 135 over (an awk copy of the `LineCounter` rule: 154 main, 241 test). The first green version used
  411; the type-mapping test was merged into the lowest-metric test and the line kind read with `valueOf`. Modules 2
  to 5 together are 524 lines over their budgets. The count before module 6 already passes the 1,950 line of the
  size checkpoint in the build plan (kept outside this repo); reported to the manager. The build limit of 2,800 is
  not reached.
- `.\mvnw.cmd -B "-Dtest=KernelRoutesTest,ReconcilerTest,CaseFactoryTest" test`: 75 tests, 0 failures.
  `.\mvnw.cmd -B verify`: BUILD SUCCESS, 124 tests, 0 failures, 0 errors, 1 skipped. Free memory was read before
  every Maven, demo and java run of this step; no reading was below the 300 MB floor of R3-D37, so no run waited.
  Every reading is in `C:\scratch\route-reconcile-memory.log`.

### M6. The planner, step check and apply (2026-11-24)

- Built from spec sections 5.4, 6 (row `routes.plan`), 9 (criteria 6, 9 and 10) and 11 (rows Teeth, Convergence and
  Contrast per rule), `docs/MODEL.md` section 7 and `docs/ASSUMPTIONS.md` entries 7 to 9. New in `routes.plan`:
  `PlanResult` (with `Plan` and `Refused`), `StepViolation` and `Planner`. New tests: `PlannerTest`, `StepCheckTest`,
  `ConvergenceTest` and `RuleContrastTest`. Changed: `CaseFactoryTest` (all five line kinds) and the test helper
  `OracleCase` (`named` and `plan`).
- `Planner.plan` first counts the distinct prefixes of both tables as the peak and returns `Refused` when it is
  greater than the capacity; it is the only capacity comparison in the code. Otherwise each `PrefixDiff` becomes one
  `Op` with the diff's two answers (`MISSING` to `ADD`, `DIFFERENT` to `CHANGE`, `EXTRA` to `DELETE`), and the two
  groups are sorted with explicit comparators: length descending, then length ascending, each with ties by first
  address in unsigned order (`docs/ASSUMPTIONS.md` entry 8). `Plan` holds an unmodifiable copy of its steps.
  `routes.plan` now imports `routes.reconcile` (`Reconciler.prefixDiffs`, `Probes`), which imports `routes.model`,
  which imports `routes.plan.Op`; the spec section 6 signatures make that cycle.
- `Planner.check` looks up the probe set after every step, comparing with each probe's answer in the starting table
  and in the desired table. Its probe set also takes the steps' own prefixes, so a step list holding a prefix from
  neither table is still checked at every address. The real plan and the naive planners use input prefixes only, so
  for them this adds nothing. `Planner.apply` is `ForwardingTable.with` per op, with no capacity check.
- `StepCheckTest` plans each case on a copy of its table with the capacity at `Integer.MAX_VALUE`: capacity only
  decides refusal, so the other 15 cases get their real plan, and `table-too-small` is checked too. The naive-planner
  contrasts are the test engineer's. Until they exist, `StepCheckTest` cannot catch a step check that finds nothing,
  so `PlannerTest` holds one hand-written deletes-first list on in-memory tables and checks every violation's step
  and address.
- `RuleContrastTest` writes each wrong rule in a few lines of test code: the first match in prefix order (which is
  the shortest match) on `quiet-misroute`; the highest metric per prefix through `KernelRoutes.desired` on
  `lowest-metric`; the next hops in written order, read from the two files, on both prefixes of `equal-cost-order`;
  trap turned into drop on `blackhole-vs-unreachable` (only an unreachable route gives trap); no range on
  `harmless-extra` while the real plan deletes the /25; and the capacity raised by one on `table-too-small`.
- Oracle cases: `CaseFactoryTest` now checks every line of every `expected.txt`, both ways: 110 dynamic tests over
  the 16 cases. Every `step`, `peak` and `refused` line matched on the first run; no mismatch to report, and no case
  file was changed.
- Three rounds of faults were planted in `Planner` and the five test classes run against each, then the file was
  restored from a copy outside the repo and `diff` against the copy printed nothing. Refusing at a peak equal to the
  capacity together with ties by descending first address: `CaseFactoryTest` (24 failures), `PlannerTest` (3) and
  `RuleContrastTest` (1). Adds sorted shortest first: `StepCheckTest` on `nested-adds` (step 1, 10.8.0.0 and
  10.8.255.255 sent to the /8's next hop), `CaseFactoryTest` (6) and `PlannerTest` (1). A step check that never
  applied the steps: `PlannerTest` only, which is why its step-check test is kept.
- Line budget: `.\demo.cmd counts` gave 1985 counted lines before and 2320 after, so the module used 335 against its
  budget of 260, 75 over (an awk copy of the `LineCounter` rule: 92 main, 243 test). The first green version used
  343; a shorter written-order reader in `RuleContrastTest` and one assertion `ForwardingTableTest` already covers
  were removed. Most of the rest is the six contrasts and the imports of four new test classes. Reported to the
  manager; the build limit of 2,800 is not reached.
- `.\mvnw.cmd -B "-Dtest=PlannerTest,CaseFactoryTest,StepCheckTest,ConvergenceTest,RuleContrastTest" test`: 151
  tests, 0 failures. `.\mvnw.cmd -B verify`: BUILD SUCCESS, 207 tests, 0 failures, 0 errors, 1 skipped. Free memory
  was read before every Maven and demo run of this step; no reading was below the 300 MB floor of R3-D37, so no run
  waited. Every reading is in `C:\scratch\route-reconcile-memory.log`.

## Size checkpoint

### C1. 2320 counted lines at core-green, over 1,950: no `probe`, and the cut order applies (2026-11-24)

- Run in the module 6 step, on the files of its commit, after `.\mvnw.cmd -B verify` was green: the trie, both
  readers, the reconciler and the planner are built and tested. `.\demo.cmd counts` printed "Java lines
  (non-blank, non-comment, src/main, src/test and tools): 2320 in 51 files (cap 3000)", "Build limit: 2800 lines
  (cap less drill headroom)", longest line 120 characters (limit 120) and largest class 110 lines (limit 200).
- By spec section 17 and the build plan (kept outside this repo): over 1,800, so the `probe` command is not built;
  over 1,950, so the cut order is applied now, in order:
  1. `probe` (and criterion 28): not built. Module 8 builds `demo`, `reconcile`, `sample` and `counts` only.
  2. Seeded pairs outside the two /20 universes in `ConvergenceTest`: not written. `ConvergenceTest` keeps the cases
     and gets the universe pairs only (`ConvergenceTest.assertConverges` is there for them).
  3. The per-prefix list in `reconcile`'s printed output: module 8 does not print it. The API and `CaseFactoryTest`
     keep the prefix differences.
  4. Unit tests beyond the minimums in spec section 11: this item reaches tests already committed by modules 2 to 6.
     Which tests go is left to the manager; this step removed none.
  5. `MainTest` cases beyond one per exit code: module 8 writes one test per exit code.
- 480 lines remain under the build limit (2800 less 2320). Nothing on the never-cut list of spec section 17 is cut.

### C2. The manager's checkpoint run gives 2320 again; cut item 4 removes the unit tests beyond the minimums (2026-11-24)

- Run by the manager on commit `7ddac24`, before any change. Free memory was read before each of the five Maven and
  demo runs of this step: 940, 871, 836, 876 and 950 MB, against the 300 MB floor of R3-D37, so no run waited. The
  readings are in `C:\scratch\route-reconcile-memory.log`. `MAVEN_OPTS` was `-Xmx512m`, every Maven command line
  carried `"-DargLine=-Xmx512m"`, and one run went at a time.
- `.\mvnw.cmd -B verify`: BUILD SUCCESS, 207 tests, 0 failures, 0 errors, 1 skipped. `.\demo.cmd counts`: "Java
  lines (non-blank, non-comment, src/main, src/test and tools): 2320 in 51 files (cap 3000)". This is the checkpoint
  figure, the same as C1.
- Spec section 17 and plan step 5: 2320 is over 1,800, so `probe` is not built; it is over 1,950, so the cut order is
  applied now. Items 1, 2, 3 and 5 stand as C1 records them. For item 4, the lines the plan still had to spend (the
  allocations in the build plan, kept outside this repo, for modules 7 and 8, the test engineer, and the reviews and
  fixer) came to more than the 480 left, so all of it is applied: every unit test beyond the spec section 11
  minimums goes, unless an acceptance criterion in spec section 9 needs it or it is on the never-cut list.
- Removed whole, none of them named in spec section 11 (counted lines by an awk copy of the `LineCounter` rule, run
  in this step), with what checks the same behaviour now:
  1. `Ipv4AddressTest` (32): unsigned order goes to `UnsignedOrderTest` (criterion 11), malformed addresses to the
     `bad/` folders.
  2. `LpmTrieTest` (54): `TrieAgainstLinearScanTest` (criterion 7), with `/0`, `/32` and put-then-remove sequences
     in its seeded tables.
  3. `AnswerTest` (69): `describe()` through `CaseFactoryTest`; `show()` through the printer tests of module 7; sets
     equal in any order through the `equal-cost-order` case in `CaseFactoryTest` and `RuleContrastTest`, and
     through `UnsignedOrderTest`.
  4. `ForwardingTableTest` (96): lookup through `CaseFactoryTest` and the exhaustive universes; `with` for each kind
     of step through `ConvergenceTest`, which applies every plan that fits.
  5. `KernelRoutesTest` (44): the lowest metric through `RuleContrastTest` and the `lowest-metric` case; the type
     mapping through `CaseFactoryTest` (`blackhole-vs-unreachable`).
  6. `PlannerTest` (71): the order and tie rule through the `step` lines of `CaseFactoryTest`; a peak one over the
     capacity refused through `table-too-small` in `CaseFactoryTest`, and a peak equal to it planned through
     `RuleContrastTest`; the step check finding a violation through the two naive-planner
     contrasts in `StepCheckTest` (the test engineer's step, never cut).
- Trimmed to what spec section 11 or a criterion names:
  1. `ReconcilerTest` (96 to 48) keeps the two split tests (spec 11, Ranges, minimum 2). The prefix-differences test
     went: the 28 `prefix` lines of the cases hold all three kinds (a grep of `cases/*/expected.txt` counted 12
     MISSING, 7 EXTRA and 9 DIFFERENT). The why-rule test went to module 7, whose `GridPrinterTest` has one test per
     why rule (spec 11, Printing) and builds each range through `Reconciler.ranges`, the plural form of rule 5
     included. The probe-set test went to `UnsignedOrderTest` (criterion 11).
  2. `Ipv4PrefixTest` (50 to 34) keeps every length 0 to 32, both ends and host bits set (spec 11). Missing and bad
     lengths go to the `bad/` folders, and the sort order to `UnsignedOrderTest`.
  3. `KernelRouteReaderTest` (102 to 92) loses the same-prefix, same-metric test, which becomes a `bad/` folder
     (criterion 12 names it). It keeps the 1 MB and symbolic-link tests, because criterion 12 asks for every
     whole-file refusal, and the malformed UTF-8, no-break space and lone CR test: no committed `bad/` folder can
     hold those bytes (`AsciiSourceTest` reads every `.txt` file), and the readers' refusals are on the never-cut
     list.
  4. `TableReaderTest` (52 to 50) loses the entry past the capacity, which becomes a `bad/` folder. A table full to
     its capacity is still read.
- Not touched: `CaseFactoryTest`, `OracleCase`, `StepCheckTest`, `ConvergenceTest`, `RuleContrastTest`,
  `ProhibitRouteTest` and the hygiene and inherited tests (`AsciiSourceTest`, `DeterminismRulesTest`,
  `StructureTest`, `CountsTest`, `LineCounterTest`, `MainTest`, `RepoFiles`).
- No longer checked by any test after this step, each held by the code alone: the refusal of an empty forward set
  and the unmodifiable hop set (`Answer.Forward`); the two refusals of `Match`; `entries()` being unmodifiable, and
  `with` leaving the old table as it was; the six wrong shapes of `Op`; the `IllegalArgumentException` of `KernelRoutes.desired` on a tie (the reader refuses a
  tie first); `Planner.apply` past the capacity (R3-D32); and deletes shortest first across lengths, which no
  committed case reaches (no case has two deletes of different lengths) and which rests on the exhaustive universes
  of the test engineer's step. Until that step adds the two naive-planner contrasts, no test shows the step check
  finding a violation; modules 7 and 8 do not touch `routes.plan`.
- After the cut: `.\mvnw.cmd -B verify`: BUILD SUCCESS, 178 tests, 0 failures, 0 errors, 1 skipped, both before
  and after the document changes below. `.\demo.cmd
  counts`: "Java lines (non-blank, non-comment, src/main, src/test and tools): 1878 in 45 files (cap 3000)", longest
  line 120 characters (limit 120), largest class 110 lines (limit 200). Item 4 freed 442 lines (2320 less 1878);
  922 are left under the build limit.
- New allocations, written into the build plan (in the repo then, kept outside it since the publish-readiness
  pass): module 7 190, module 8 290 net, the test engineer about 300, the reviews and fixer about 80, leaving about
  60. They are allocations, not measurements. The cut order is used up, so a module that reaches its allocation
  stops at the smallest honest version and reports.
- The overruns of modules 2 to 6 (M2 to M6) are accepted as committed; this checkpoint is the answer to them.
- Open points from the module reports, settled here as model choices:
  1. Which fault is reported when a file breaks more than one rule (M4): `docs/ASSUMPTIONS.md` entry 14 now gives
     the order the readers already follow, from the whole-file checks through each line's character rules to its
     words, then a repeated prefix or a same-prefix, same-metric pair, then the capacity. `docs/FORMAT.md` section 4
     points to it.
  2. Two whole-file refusals the readers make that `docs/FORMAT.md` section 4 did not list (M4): a path that does
     not exist ("no such file") and a file that cannot be read. Both are now in its list, with line 0. No code
     changed, and no oracle case holds a reader refusal, so no case is affected.

## Modules after the size checkpoint

### M7. Grid and plan printers (2026-11-24)

- Built from spec sections 10.1, 10.2 and 11 (row Printing), `docs/MODEL.md` sections 3 and 6.3, and B2 item 6. New
  in `routes.report`: `GridPrinter` and `PlanPrinter`. New tests: `GridPrinterTest` and `PlanPrinterTest`. No other
  file changed; `Main` is module 8's.
- `GridPrinter.grid` returns the title line and either the single line `every address goes the same way on both
  sides` or the header and one entry per range. The address column is the longest range text (at least
  `addresses`) plus 2, the kernel column the longest kernel cell (at least `kernel sends it`) plus 2, and the table
  cell is not padded. A cell is `Answer.show()` and ` (/n)`, or `no route`. The why line is indented to the kernel
  column. When entry line 1 would be longer than 100 characters, line 1 ends at the kernel cell and the table cell
  gets a line of its own at the kernel column, before the why line. A range is written as a prefix when its size is
  2^(32 - n) for some n and its first address is a multiple of that size, else as `first-last`. Every line ends
  with a line feed.
- `PlanPrinter.plan` returns `plan refused: needs <p> entries at its peak; the table holds <c>`, `plan: nothing to
  change`, or the header with `peak <p> of <c>` and one line per step: `%3d`, two spaces, the kind in lower case
  padded to 8, then for a delete the prefix and nothing more, else the prefix padded to the longest prefix in the
  plan plus 2 and `Answer.show()`. So no line ends in a space without any trimming.
- `GridPrinterTest`: one `@TestFactory` with a dynamic test per why rule (rule 5 in both forms, so 8), each range made
  by `Reconciler.ranges` on two small in-memory tables from the removed why-rule test at `7ddac24`, adapted so that
  rule 1's range prints as `first-last` and rule 2's as a prefix in neither input; each checks the whole entry
  under the header, so a missing or extra range fails. The fallback test checks the whole grid of a 101-character
  entry line, title and header included. The case test prints the grid and plan of every committed case through
  `OracleCase` and checks each line for at most 100 characters and no trailing space. `PlanPrinterTest`: add, change
  (a two-hop answer, so the joined `show()` form), delete, empty and refused.
- Oracle cases: a scratch program outside the repo (`C:\scratch\route-reconcile-m7\PrintAll.java`, run against
  `target/classes`) printed the grid and plan of all 16 cases. For `two-uplinks` every figure in the print layout of
  `cases/NOTES.md` matched: columns 13 and 42, entry lines 79, 94, 79, 65 and 79, why lines 59, 58, 49, 43 and 50,
  title 75, header 69, plan header 85, step lines 30, 44, 60, 30 and 24, and 19 lines in all. The four range texts
  the notes name for other cases (`10.0.0.0/13`, `10.9.0.0-10.255.255.255`, `0.0.0.0/0` and
  `10.13.1.0-10.13.3.255`) print as the notes say. Four cases print the no-disagreement line. No mismatch to report,
  and no case file was changed. The widest line over all cases is 94 characters.
- Two faults were planted together and both test classes run against them, then the files were restored from a copy
  outside the repo and `diff` against the copy printed nothing: the fallback taken at 100 characters as well was
  caught by a 100-character entry in the fallback test (since cut, below), and the prefix padded to the longest plus
  1 by the add and change tests.
- Line budget: `.\demo.cmd counts` gave 1878 counted lines before and 2115 after, so the module used 237 against its
  allocation of 190, 47 over (an awk copy of the `LineCounter` rule: 94 main, 143 test). The first green version
  used 250. To reach the smallest honest version, three checks beyond the spec section 11 minimums were taken out
  again: the 100-character entry kept whole in the fallback test, two more forms of rule 7 (`unicast programmed as
  trap`, `blackhole programmed as forward`), and a check that the no-range cases print the title and the
  no-disagreement line. So these are not checked by any test now: the fallback boundary at exactly 100 characters,
  the kernel words `unicast` and `blackhole` and the table actions `trap` and `forward` in rule 7's text, and the
  no-disagreement line. The rest is the spec minimum: 10 grid and 5 plan tests, their imports, and the two table
  helpers the why-rule tests need. Reported to the manager; 685 lines remain under the build limit of 2,800.
- `.\mvnw.cmd -B "-Dtest=GridPrinterTest,PlanPrinterTest" test`: 15 tests, 0 failures. `.\mvnw.cmd -B verify`:
  BUILD SUCCESS, 193 tests, 0 failures, 0 errors, 1 skipped. Free memory was read before every Maven, demo and java
  run of this step; no reading was below the 300 MB floor of R3-D37, so no run waited. Every reading is in
  `C:\scratch\route-reconcile-memory.log`.

### M8. Command line, sample, counts and the drift tests (2026-11-24)

- Built from spec sections 3.1 item 5, 6 (rows `routes.Main` and `routes.report`), 9 (criteria 2 to 5, 14 to 16 and
  25), 10.2, 12 and 17, with the checkpoint changes of C1 and C2: no `probe` (the usage line does not name it), no
  per-prefix list in `reconcile`, and `MainTest` at one test per exit code. `Main` and `MainTest` are replaced. New in
  `routes.report`: `CaseRun`, `SampleOutput` and `Numbers`. New tests: `AsciiOutputTest`, `FixturePathCaseTest`,
  `ReadmeBlocksTest` and `ReadmeFirstScreenTest`. New files: `docs/NUMBERS.md`; `README.md` gains its first screen.
- `CaseRun` is a helper record, not in the spec section 6 table: one case folder read (`kernel.txt` first, so the
  first refusal ends the run) and worked through, with its desired table, switch table, ranges, prefix differences,
  plan and the step check's violations. `Main`, `SampleOutput` and `Numbers` all use it, so the three print the same
  figures. A refusal is thrown again with its file named from the folder as given (backslashes turned into forward
  slashes, trailing slashes dropped), and `Main` prints it as `docs/FORMAT.md` section 4 says, with no line number for
  line 0. Any character outside printable ASCII in a printed folder name or path is replaced by `?`, so the output
  stays ASCII whatever folder name is given.
- The result sentence is worked out on each run, not fixed text: the plan is applied, and the sentence of spec 10.2
  is printed only when no range is left, the step check found no violation and a second plan is empty. Otherwise it
  reads "After k steps the step check, the table after it or a second plan failed." No committed case reaches that
  line. One step is written "1 step" (`quiet-misroute`, `default-only` and others).
- `Main`: no arguments or `demo` prints `cases/two-uplinks` under the root from `routes.root` (default the current
  folder), as `reconcile` would, then a blank line, the disclaimer (the spec 10.2 example, word for word) and `more:
  reconcile cases/two-uplinks`. `reconcile <case-dir>` reads the folder from the current folder and prints the grid,
  the plan and, when the plan fits, a blank line and the result sentence; a refused plan exits 1 with no result
  sentence. `sample` prints the block, a blank line and the result sentence. `counts` prints `Numbers.page()`. Exit 2
  for a usage error, a refusal, a path Windows cannot form (such as `cases\a*b`, printed as `reconcile: Illegal char
  <*> at index 7: cases/a*b`) and a cases or `src` folder that cannot be read. Every line ends with a line feed only.
  No command writes a file.
- `Numbers.page()` is a Markdown page: a heading, one line naming the command and the drift test, the counts block
  in a fence (`Counts.block` of the same root, so the scripts give the same page from any folder), and a table with
  one row per folder under `cases/`: disagreement ranges, prefix differences, plan steps (or `refused`), step
  violations (or `not checked`), peak and capacity. A symbolic link under `cases/` is not followed. For every case the
  ranges, prefix differences, steps and the peak and capacity match the counts of `range`, `prefix` and `step` lines
  and the `peak` or `refused` line of its `expected.txt` (a grep count in Git Bash, outside the repo); no mismatch, and
  no case file was changed.
- `docs/NUMBERS.md` was pasted from `.\demo.cmd counts` with an editor, as UTF-8. A PowerShell `Compare-Object` of the
  printed lines and the file's lines gave 32 lines each and no difference.
- `README.md`: only the spec 12 first screen. The block between the `sample` markers was pasted from `.\demo.cmd
  sample`; the result sentence, the spec 12 disclaimer draft, the role line draft and the run line follow, then `## How
  it works` with nothing under it yet (the docs step writes the text below the first screen). 36 lines sit above the
  heading.
- Tests, adapted from fund-report-preflight at `1517c72` (read with `git show`; that repo was not changed):
  - `MainTest`: exit 0 (no arguments: the title, the plan line, the result sentence for 5 steps, the disclaimer and
    the hint, and the whole output); exit 1 (`reconcile cases/table-too-small`: the output ends with the refused line
    and both numbers, so no result sentence); exit 2 (a `kernel.txt` with host bits set, written under
    `target/main-test/` and given with this system's separator: the folder printed with forward slashes, the file,
    line 2 and the nearest valid prefix; and `cases/no-such-case`, the whole-file form with no line number). Its run
    helper is shared with `AsciiOutputTest`.
  - `AsciiOutputTest`: `demo`, `reconcile` on two cases, `sample`, `counts` and an unknown command, each with its exit
    code and only ASCII printed; `sample` and `counts` print exactly `SampleOutput` and `Numbers.page()`, and the
    unknown command the usage line.
  - `FixturePathCaseTest`: the fixed paths (the two-uplinks inputs, `cases`, `src`, `tools`, `README.md`,
    `docs/NUMBERS.md` and others) are spelled as on disk, letter case included, with a wrong case and a missing file
    shown to be reported; every folder under `cases/` and under `src/test/resources/bad/` (none yet) has a name of
    lower-case letters, digits and hyphens and holds its three files. The source's message used a phrase on the
    wording list, so it was reworded.
  - `ReadmeBlocksTest`: the README holds the start marker, the fenced `SampleOutput.block()`, the end marker, a blank
    line and `SampleOutput.result()`; `docs/NUMBERS.md` equals `Numbers.page()`. Carriage returns and backslashes are
    normalised on both sides.
  - `ReadmeFirstScreenTest`: the spec 12 contract on the lines above the first `## ` heading, and no JUnit test count
    in the whole README. The disclaimer is found by its words "not real ip route output" and the role line by
    "Commissioned by ". A made-up README that breaks each of the eleven rules once is caught once per rule.
- `docs/evidence/timings.txt` does not exist yet, so it is not in `FixturePathCaseTest`'s list and `ReadmeBlocksTest`
  does not check the README's timing medians. The DevOps step writes the file and the docs step the `## Commands`
  text; whichever comes second should add the path and a timing check.
- Three faults were planted together, then the files were restored from a copy outside the repo and `diff` against the
  copy printed nothing: the line number printed for line 0 (caught by `MainTest`'s exit 2 test); the result sentence
  judged on the table before the plan (caught by `MainTest`'s exit 0 test, `ReadmeBlocksTest` and
  `ReadmeFirstScreenTest`); and the ranges column filled with the prefix differences, run again on its own (caught by
  `ReadmeBlocksTest` against `docs/NUMBERS.md`).
- Not checked by any test: the failure form of the result sentence, the invalid-path and unreadable-folder branches of
  `Main`, the `?` replacement, and dropping a trailing slash from a given folder.
- `.\demo.cmd` runs: no arguments, exit 0; `counts`, exit 0; `reconcile cases\table-too-small`, exit 1 with `plan
  refused: needs 3 entries at its peak; the table holds 2`; `reconcile cases\no-such-case`, exit 2 with
  `cases/no-such-case/kernel.txt: no such file`; `reconcile cases\quiet-misroute\`, exit 0; `sample` run from a
  scratch folder, exit 0 with the same result sentence; an unknown command, exit 2 with the usage line. `git status
  --porcelain` listed only this module's files.
- Line budget: `.\demo.cmd counts` gave 2115 counted lines before and 2424 after, so the module used 309 against its
  allocation of 290 net of the replaced `Main` and `MainTest`, 19 over (an awk copy of the `LineCounter` rule: 165
  main and 222 test, less the replaced 37 and 41). The first green version used 363. To reach the smallest honest
  version: the two error catches were merged, each hygiene self-test was folded into its test method, `AsciiOutputTest`
  uses `MainTest`'s run helper, `ReadmeFirstScreenTest` reads the first screen with one split and flags each rule on
  one line, the folder walk of `FixturePathCaseTest` became one loop, the `Numbers` header was shortened and the result
  sentence's fallback made one line. 376 lines remain under the build limit of 2,800, 4 fewer than the allocations
  still to spend (the test engineer about 300, the reviews and fixer about 80). Reported to the manager.
- `.\mvnw.cmd -B "-Dtest=MainTest,AsciiOutputTest,FixturePathCaseTest,ReadmeBlocksTest,ReadmeFirstScreenTest" test`:
  8 tests, 0 failures. `.\mvnw.cmd -B verify`: BUILD SUCCESS, 197 tests, 0 failures, 0 errors, 1 skipped. Free memory
  was read before every Maven and demo run of this step and was never below 880 MB, against the 300 MB floor of
  R3-D37, so no run waited. Every reading is in `C:\scratch\route-reconcile-memory.log`.

## Test engineer

### T1. Exhaustive universes, seeded pairs, naive planners, linear scan and refusal folders (2026-11-24)

- Plan step 6, run by a test engineer who wrote no module of this repo, from spec sections 5.2 to 5.4, 9 (criteria 6
  to 12), 11 and 17, the "Not in this plan" list of the build plan (kept outside this repo) and C2. No file under
  `src/main` and no file under `cases/` was changed.
- New test-only classes: `LinearScan`, `TablePairs`, `DeletesFirstPlanner`, `ShortestFirstPlanner`. New tests:
  `ExhaustiveUniverseTest`, `TrieAgainstLinearScanTest`, `UnsignedOrderTest`, `RefusalCaseTest`. Changed:
  `StepCheckTest` (the two naive-planner contrasts), `ConvergenceTest` (the universe pairs) and `FixturePathCaseTest`
  (`src/test/resources/bad` joins its list of fixed paths, on an existing line). New data: 51 folders under
  `src/test/resources/bad/`.
- `CaseFactoryTest` was not changed. It already runs over every folder in `cases/`, with one dynamic test per
  expected line (the tool produces it) and one test that the produced lines equal the expected lines in order (no
  other line is produced): 110 dynamic tests over the 16 cases. It passed in this step's runs.
- The naive planners take the real plan's operations and only reorder them, with a stable sort, so a contrast differs
  from the real plan in order alone. `DeletesFirstPlanner` moves every delete to the front; `ShortestFirstPlanner`
  runs the adds and changes shortest first and keeps the deletes last.
- `StepCheckTest` contrasts. The expected violations were worked out by hand from the two case folders and
  `docs/MODEL.md` 6.2 and 7.4 before the first run: deletes first on `split-into-halves` gives step 1 at 10.7.0.0,
  10.7.0.127, 10.7.0.128 and 10.7.0.255 and step 2 at 10.7.0.128 and 10.7.0.255, each seen as `via 192.0.2.1 eth1`
  (the default route); shortest first on `nested-adds` gives step 1 at 10.8.0.0 and 10.8.255.255, seen as
  `via 192.0.2.2 eth2` (the /8's router). Both match the tool.
- `TablePairs`: a pool of 16 prefixes of length /20 to /32 inside the universe; each side takes 1 to 12 of them and,
  one time in four, a default route; five answers (drop, trap, forward via 192.0.2.1 eth1, via 192.0.2.2 eth2, and
  both); a prefix on both sides keeps the kernel's answer half the time. Capacity 100, so every plan fits.
- `ExhaustiveUniverseTest`: 10.20.0.0/20 (seed 21) and 192.0.0.0/20 (seed 22), 100 pairs each. All 4,096 addresses
  are looked up through `ForwardingTable` directly, not through the probes. (1) Each address differs exactly when a
  reported range holds it; the ranges are in order and apart; and their sizes add up to the differing addresses in
  the universe plus 2^32 less 4,096 when the answers at 0.0.0.0 differ, else nothing, since outside the universe only
  a default route can match. (2) After every step of the real plan, every address has its old or its new answer.
  (3) After the plan, every address has its new answer. Added beyond criterion 8: for the same operations in the
  two naive orders, the steps where some address takes a third path, found address by address, must equal the steps
  `Planner.check` names through the probes, which checks the probe argument of `docs/MODEL.md` 6.2 at every step.
  The test also fails if its pairs are too tame (no naive violation of either kind, 50 or fewer runs with a range, or
  no run that deletes prefixes of two lengths). Printed by the verify run: "10.20.0.0/20: no violation found in 100
  seeded runs, all 100 of them used randomness, 4096 addresses each; 100 runs had a disagreement and 83 deleted
  prefixes of two or more lengths; the deletes-first and shortest-first orders took a third path in 81 and 48 runs,
  at the steps the step check named", and for 192.0.0.0/20 the same with 100, 74, 68 and 56.
- `ConvergenceTest`: 100 pairs in each universe (seeds 31 and 32), no pairs outside them (cut item 2). Printed: "no
  violation found in 100 seeded runs, all 100 of them used randomness" for each universe.
- `TrieAgainstLinearScanTest`: `LinearScan` applies RFC 1812 s5.2.4.3 rules 1 and 2 to a list. The trie is compared
  on every probe of both sides of all 16 cases, and in 200 seeded runs (seed 7) of 24 operations each: a put two
  times in three, else a remove (its return value compared too), on prefixes cut from two random addresses,
  127.255.255.255 and 255.255.255.255, with one length in four /0 or /32. After each operation the size and the
  longest match on the probes of every stored prefix and the touched one are compared. Printed: "no disagreement
  found in 200 seeded runs, all 200 of them used randomness, 72330 lookups compared".
- `UnsignedOrderTest`: addresses and prefixes sorted across 128.0.0.0; a three-hop set handed over in reverse order
  equal to the same set and written by unsigned address, then device in ASCII order; no address after the last for
  `default`, 128.0.0.0/1, 255.255.255.0/24 and 255.255.255.255/32; /32 host routes at 0.0.0.0 and 255.255.255.255
  (probes and lookups); the probe set and the ranges at the split between 127.255.255.255 and 128.0.0.0. The tie
  order of plan steps in unsigned order is left to the `step` lines of `low-and-high` in `CaseFactoryTest` (a plan
  check here was dropped for size).
- `RefusalCaseTest` and the `bad/` folders. Each folder's `refusal.txt` gives file, line and message text; the test
  checks those, checks that the other file reads with no refusal, and checks line 1 of both inputs. Files and line
  numbers were worked out from `docs/FORMAT.md` and `docs/ASSUMPTIONS.md` entry 14; the message texts are the
  readers' wording as M4 lists it. The 51 folders: `host-bits-set` and `prohibit-route` (the two fixed names);
  `local-route`, `broadcast-route`, `multicast-route`, `throw-route`, `nat-route`, `unicast-word`, `connected-route`;
  `ipv6-prefix`, `ipv6-gateway`, `missing-length`, `bad-length`, `leading-zero`, `gateway-leading-zero`,
  `table-host-bits-set`; `proto-word`, `scope-word`, `src-word`, `table-word`, `weight-word`, `metric-twice`,
  `blackhole-with-via`, `extra-word`, `metric-in-table`; `duplicate-next-hop`, `table-duplicate-next-hop`,
  `single-nexthop`, `no-next-hop`, `forward-no-next-hop`, `missing-action`, `unknown-action`, `metric-too-large`,
  `long-device-name`; `same-prefix-same-metric`, `default-same-metric` (`default` against `0.0.0.0/0`, both at the
  metric 0 of an omitted `metric`); `missing-capacity`, `second-capacity`, `capacity-zero`, `capacity-too-large`,
  `duplicate-prefix`, `over-capacity`; `double-space`, `long-line` (401 characters), `empty-kernel`, `empty-table`;
  and five for the order of entry 14: `spacing-before-words` (a spacing fault on line 3 is reported before a word
  fault on line 2), `character-before-empty-file` (a tab in a file of comments is reported on its line, not as an
  empty file), `words-before-same-metric`, `words-before-capacity` and `repeat-before-capacity`. A tab and a long
  line can be committed because `AsciiSourceTest` refuses only bytes at or above 128. The refusals no committed file
  can show (over 1 MB, a symbolic link, not a regular file, malformed UTF-8, a lone CR) stay in the reader tests.
- Disagreements with the oracle files or the model documents: none. Every new test passed on its first run against
  the committed code and cases, so nothing is left for the manager to settle.
- Faults were planted in four rounds in the working files of `src/main`, after a copy of each file was saved outside
  the repo (`C:\scratch\route-reconcile-te\orig`), and each round was undone by copying the saved file back; after
  the last round `git diff --quiet -- src/main` passed and the SHA-256 of each of the five files, carriage
  returns removed, equals that of `git show HEAD:<file>`. (A) Deletes sorted longest first: caught only by
  `ExhaustiveUniverseTest` (run 3 in both universes); no committed case reaches it. A trie walk stopping one level
  short: both `TrieAgainstLinearScanTest` tests and `CaseFactoryTest` (`host-routes`). No same-prefix, same-metric
  check in the kernel reader: `RefusalCaseTest` (`same-prefix-same-metric`, `default-same-metric`). (B) A signed
  address compare: all three `UnsignedOrderTest` tests, both universes and 7 `CaseFactoryTest` lines. (C) No
  after-last probe: both universes (range check), two `UnsignedOrderTest` tests and 26 `CaseFactoryTest` lines. (D) A
  step check that never reports: both `StepCheckTest` contrasts and the naive-order check in both universes.
- Line budget: 2424 counted lines before (the M8 figure; an awk copy of the `LineCounter` rule gave the same at the
  start of this step) and 2781 after (`.\demo.cmd counts`), so this step used 357 against its allocation of about
  300, 57 over: `ExhaustiveUniverseTest` 79, `UnsignedOrderTest` 61, `TrieAgainstLinearScanTest` 56,
  `RefusalCaseTest` 46, `TablePairs` 44, `LinearScan` 16, the two planners 10 and 11, and 21 and 13 more in
  `StepCheckTest` and `ConvergenceTest`. The first green version used 411; it was cut by merging helpers, dropping
  imports, and removing a next-hop sort check, a hash-code check and a plan-order check that other tests cover. 19
  lines remain under the build limit of 2,800, against the reviews' and fixer's allocation of about 80. Beyond the
  criteria and first in line if lines are needed: the naive-order check in `ExhaustiveUniverseTest` (about 10
  lines) and the lookup count in `TrieAgainstLinearScanTest` (2). Reported to the manager.
- `docs/NUMBERS.md` was updated with an editor from `.\demo.cmd counts`: only the counts line changed (2781 lines in
  64 files); the case table is the same.
- `.\mvnw.cmd -B "-Dtest=RefusalCaseTest,UnsignedOrderTest,StepCheckTest,TrieAgainstLinearScanTest,ConvergenceTest,ExhaustiveUniverseTest,CaseFactoryTest" test`:
  203 tests, 0 failures. `.\mvnw.cmd -B verify`: BUILD SUCCESS, 259 tests, 0 failures, 0 errors, 1 skipped
  (`ProhibitRouteTest`). Every Maven run was offline (`-o`) with `MAVEN_OPTS` `-Xmx512m` and `"-DargLine=-Xmx512m"`,
  one at a time. The final verify ran after this entry was written. Free memory was read before every Maven and demo
  run of this step: 819, 984, 1052, 1335, 1538, 1586, 1619 and 1676 MB, against the 300 MB floor of R3-D37, so no run waited. Every reading is in
  `C:\scratch\route-reconcile-memory.log`.
- Added at the fixer step (F1, adversarial finding 2): the brute force of `ExhaustiveUniverseTest` covers `/0` and
  prefixes of `/20` to `/32` inside two /20s in the middle of the address space. It never sees a prefix of length 1
  to 19, nested covering prefixes over a universe, or a range outside a universe other than the default route's;
  the space's two ends rest on `UnsignedOrderTest` and `Ipv4PrefixTest` with fixed inputs.

## Security review

### S1. Security review of commit 383602d, build spec section 18 item 4 (2026-11-24)

- Run by the security review step, an AI agent that wrote no module of this repo, on a fresh clone in
  `C:\scratch\route-reconcile-review-security\`, deleted afterwards. Scope: input size and line limits, symbolic
  links and non-regular files (`LinkOption.NOFOLLOW_LINKS`), trie depth, recursion on input, network, secrets,
  writes outside `target/`, and the wall clock, default time zone and default locale in main code (ground rule 29).
  Nothing in `src/`, `docs/` or `cases/` was changed; this section is the only edit.
- Every Java run (one `.\demo.cmd counts` to compile, then `java -Xmx512m -cp target\demo-classes routes.Main ...`)
  was preceded by the memory guard of build spec section 3.2 with the 300 MB floor of R3-D37, and ran only when no
  other Java process was running. No reading was below the floor, so no run waited. The readings are in
  `C:\scratch\route-reconcile-memory.log`.

Findings, most severe first. None is fixed by this step; the fixer step takes them.

1. Major. `src/main/java/routes/plan/Planner.java` (`check` and `apply`), through `ForwardingTable.with`. The 1 MB
   and 400-character limits bound the input but not the work done on it. `check` rebuilds the whole table (a
   `TreeMap` copy and a new trie) at every step, then looks up every probe in three tables at every step, so a plan
   of n steps over p probes costs about n x p lookups and n table copies; `CaseRun.result()` copies the table n more
   times through `apply`. Measured on the clone with `routes.Main reconcile <folder>`, a `kernel.txt` of n
   `blackhole` /32 routes and a `table.txt` of `capacity 100000` with no entries: 1,000 routes 0.8 s, 2,000 1.6 s,
   4,000 5.0 s, 8,000 17.9 s, 16,000 72.9 s, each exit 0. The time grows about four times for each doubling. A
   `kernel.txt` of this shape at the 1,048,576-byte limit holds 42,111 routes (counted when it was generated); it
   was not run. With a `table.txt` near its own limit as well, a plan that fits can reach 100,000 steps.
   Fix wanted: keep the step check's output the same and make it incremental. Build one `LpmTrie` for the current
   table and `put` or `remove` per step instead of calling `with`. After a step, look up only the probes inside that
   step's prefix (`subSet(first, true, last, true)` of the probe set), since no other address can change its match.
   Keep a sorted map of the probes in violation now and report all of them at every step, as the code does today,
   so `StepCheckTest` and `ExhaustiveUniverseTest` see the same list. Look up each probe's old and new answers once,
   not once per step. Make `apply` copy the entries once and apply every op to that copy. Each probe lies in at most
   one prefix of each length, so the check then costs at most 33 lookups per probe. Add a test that a plan of
   several thousand /32 adds finishes inside the wide margin of ground rule 31, or record why none fits the line
   budget.
2. Minor. `docs/FORMAT.md` line 20 says "Links are not followed", but only the last part of each path is checked,
   as M4 records. A case folder that is itself a link is followed: on the clone, `reconcile cases\zz-symlink` and
   `reconcile cases\zz-junction` (a folder link made with `mklink /D` and a junction made with `mklink /J`, both
   pointing outside `cases/`) each read the linked folder's files and exited 0. Only files named `kernel.txt` and
   `table.txt` can be reached this way, through a path the user gives, so no code change is wanted. Fix wanted:
   reword line 20 to say that `kernel.txt` and `table.txt` must each be a regular file and not a symbolic link
   (`LinkOption.NOFOLLOW_LINKS`), and that links and junctions in the folder path above them are followed.
3. Minor. `src/main/java/routes/read/LineSource.java` lines 56 to 68: the link check, the regular-file check and the
   open are separate steps. A file swapped for a symbolic link in between is still refused, because the open passes
   `NOFOLLOW_LINKS` too. A file swapped for a named pipe on Linux or macOS is not: the open waits for a writer, so
   the run hangs. Only someone who can write into the case folder during the run can do this, and Java has no
   non-blocking open for a plain read, so no code change is wanted. Fix wanted: one sentence in `docs/FORMAT.md`
   beside the link rule saying the checks are made before the file is opened, and that a file replaced by a named
   pipe between the two makes the read wait.
4. Minor. `src/test/java/routes/DeterminismRulesTest.java` lines 22 to 28 (ground rule 29). Main code is clean
   today: a search of `src/main/java` found no clock, zone or default-locale call, and every `String.format` and
   `toLowerCase` in it names `Locale.ROOT`. But the banned list misses calls that read the default locale or the
   clock: `new Formatter(`, the `java.text` formatters (`NumberFormat`, `DecimalFormat`, `MessageFormat`,
   `DateFormat`, `SimpleDateFormat`), `DateTimeFormatter.ofLocalized...`, a `PrintStream.format` called on any name
   but `out` (such as `System.err.format(`), and the `now` methods of the date types not listed (`OffsetTime`,
   `MonthDay` and others). Fix wanted: add `.now(`, `java.text.`, `Formatter` and `err.format(` to the list, with one
   self-test line for one of them.
5. Minor. `src/test/java/routes/DeterminismRulesTest.java`: no test keeps network or process calls out of main code.
   Build spec section 3.3 rules out network, and criterion 24 checks reflection only. A search found no `java.net`,
   socket, URL, HTTP client, `InetAddress` (which can make a DNS query) or `ProcessBuilder` in `src/main`, `src/test`
   or `tools`, so nothing is wrong today. Fix wanted: add `java.net.`, `InetAddress`, `ProcessBuilder` and
   `Runtime.getRuntime` to the banned list.
6. Minor. `src/test/java/routes/report/LineCounterTest.java` lines 48, 63 and 75: three tests take a JUnit
   `@TempDir`, made under the system temp folder (`java.io.tmpdir`), outside `target/`. JUnit deletes it afterwards,
   but it is the only write by this repo's code outside `target/`. The test came with the skeleton. Fix wanted: write
   these trees under `target/line-counter-tests/<test>` as the reader tests do, emptying the folder first, or record
   why `@TempDir` stays.
7. Minor, no change wanted now. `.github/workflows/ci.yml`: the three actions are pinned by major tag (`@v6`, `@v5`,
   `@v6`), not by commit hash, and `actions/checkout` leaves its token in the clone's git config for the job, its
   default. The token is read-only (`permissions: contents: read`), the workflow has not been run, and the build
   spec fixes this file as copied. Fix wanted before the workflow first runs: pin each action to a full commit hash
   with its tag in a comment, and set `persist-credentials: false` on the checkout step.

Checked, no finding:

- Size and line limits. `LineSource` refuses a file over 1,048,576 bytes before reading it and reads at most one
  byte past the limit, so a file that grows after the size check is refused too. Every line, comments included, is
  refused over 400 characters or for any character outside 32 to 126, so no control character reaches a message
  that repeats an input word. `TableReader` refuses entries past the capacity line, which is at most 100,000.
- Links and non-regular files. `Files.isSymbolicLink`, `Files.isRegularFile(path, NOFOLLOW_LINKS)` and
  `Files.newInputStream(path, NOFOLLOW_LINKS)`; a link, a folder and a missing path are refused with line 0 (reader
  tests and `bad/` folders). `Numbers.page()` skipped both the folder link and the junction under `cases/` on the
  clone: `counts` printed no row for either. With `NOFOLLOW_LINKS`, JDK 26 reports a junction as neither a link nor
  a folder (a scratch probe printed `isSymbolicLink=false isDirectory(NOFOLLOW_LINKS)=false isOther=true`).
- Trie depth and recursion. The `Ipv4Prefix` constructor refuses a length outside 0 to 32, so `LpmTrie.put` walks
  at most 32 levels and `longestMatch` is a loop of at most 32 steps. No method in `src/main` calls itself. The
  folder walks use `Files.walk` and `Files.list`, which keep their own stack. The regular expressions in
  `InputLine`, `Ipv4Address`, `KernelRouteReader` and `CaseRun` are single classes or bounded repeats on words of at
  most 400 characters.
- Network. None in `src/main`, `src/test`, `tools`, `demo.cmd` or `demo.sh`. The Maven Wrapper fetches Maven 3.9.16
  from Maven Central once and checks it against `distributionSha256Sum`.
- Secrets. A search of the tracked files for password, secret, token and key shapes, and of the history for
  private-key and access-key shapes, found only the Maven Wrapper's optional `MVNW_USERNAME` and `MVNW_PASSWORD`
  variables, which this repo does not set. No `.env` or key file is tracked.
- Writes. `src/main` has no write call; `Main` writes only to standard output. `demo.cmd` and `demo.sh` write only
  under `target/`. The other tests write under `target/main-test/` and `target/reader-tests/`. Finding 6 is the one
  write outside `target/`.
- Ground rule 29. `src/main` holds no wall clock, default zone or default locale call; `Counts` and `PlanPrinter`
  pass `Locale.ROOT`. Finding 4 is about the test that guards this, not the code.
- Output. A refusal message repeats input words only after the line has passed the printable-ASCII check, and
  `CaseRun.printable` turns anything outside printable ASCII in a folder name or path message into `?`.

### S2. What the fixer step did with each security finding (2026-11-24)

Done by the fixer step (F1, under "Review findings" below). S1 above is left as the review wrote it.

1. Major, the work done per input. Fixed. `Planner.check` builds one `LpmTrie` of the starting table and puts or
   removes one prefix per step, instead of copying the table at every step. It looks up each probe's old and new
   answers once, before the first step. After a step it looks up again only the probes inside that step's prefix
   (`subMap(first, true, last, true)` of its probe map), since no other address can change its match, and it keeps
   the probes now on a third path in a sorted map and reports all of them after every step, as before. The steps'
   own prefixes stay in the probe set. `Planner.apply` copies the entries once and applies every op to that copy,
   and `ForwardingTable.with` is now `Planner.apply` for one op. The output is unchanged: every `StepCheckTest` and
   `CaseFactoryTest` line passes, and the naive-order comparison of `ExhaustiveUniverseTest` prints the figures T1
   recorded (83, 81 and 48; 74, 68 and 56). Regression test: `StepCheckTest` checks, then applies, a plan of
   32,000 `/32` adds to an empty table, each inside the 30-second margin of ground rule 31; F1 lists the planted
   runs that show it fails on the old code. Measured after the fix with `java -Xmx512m -cp target\demo-classes
   routes.Main reconcile <folder>` under `Measure-Command`, one run each: this review's shape at the 1,048,576-byte
   limit (42,111 `blackhole` /32 routes, which matches the figure above, and a `table.txt` of `capacity 100000`
   only) took 4.4 seconds, and the code review's shape (27,916 unicast /24 routes against 27,916 other /24 `drop`
   entries, 55,832 steps) took 5.8 seconds. Both exited 0 and printed the result sentence.
2. Minor, the link wording in `docs/FORMAT.md`. Fixed: section 1 now says that `kernel.txt` and `table.txt` must
   each be a regular file and not a symbolic link, checked with `LinkOption.NOFOLLOW_LINKS`, and that links and
   junctions in the folder path above them are followed. No code change.
3. Minor, the named pipe. Fixed in `docs/FORMAT.md` section 1: the checks are made before the file is opened, and a
   file replaced by a named pipe in between makes the read wait. No code change.
4. Minor, the gaps in the ground rule 29 scan. Fixed: `DeterminismRulesTest` also bans `.now(`, `java.text.`,
   `Formatter` and `err.format(`, and its self-test reports a line `System.err.format(s)` as `err.format(`. Main code
   holds none of them.
5. Minor, network and process calls. Fixed: `java.net.`, `InetAddress`, `ProcessBuilder` and `Runtime.getRuntime`
   are on the same list. Main code holds none of them.
6. Minor, `@TempDir` in `LineCounterTest`. Declined, with the reason recorded as the finding allows: the test came
   with the skeleton, JUnit deletes the folder after each test, and moving the three trees under `target/` with a
   helper that empties the folder first costs about 9 counted lines, which the build limit does not have (2,800 of
   2,800 after the fixer step).
7. Minor, `.github/workflows/ci.yml`. No change now, as the finding says. Still to do before the workflow first
   runs: pin each action to a full commit hash with its tag in a comment, and set `persist-credentials: false` on
   the checkout step.

## Review findings

### F1. The fixer step: what was done with every review finding (2026-11-24)

- Plan step 8, run by the fixer, an AI agent that wrote no module of this repo, on commit `2604bc8`. Scope: the
  findings of the code, security, honesty and adversarial reviews. The code, honesty and adversarial reviews
  committed nothing, so their findings are recorded here for the first time, each with what was done. The security
  findings are S1 above, and what was done with them is S2.
- Line budget: 2781 counted lines before and 2800 after (`.\demo.cmd counts`), the build limit exactly. The cut
  order of spec section 17 is used up (C1, C2), so every fix that needed lines past 2,800 was declined and is listed
  below with its cost. Room was made without removing an assertion. Removed: `OracleCase` 8 (code finding 8),
  `ForwardingTable` 5 (`with` calls `Planner.apply` instead of repeating it), `TrieAgainstLinearScanTest` 2 (its
  printed lookup count, which T1 named first in line; a printed figure, not a check), and 1 each in
  `ProhibitRouteTest`, `Main` and `CaseFactoryTest`. Added: `StepCheckTest` 26 (two tests and their imports),
  `Planner` 8 (the new check less the shorter `apply`), and 1 each in `CaseRun`, `ReadmeBlocksTest` and
  `DeterminismRulesTest`. No Java line is left for a later step. The README timing check that M8 and honesty
  finding 1 give the docs step needs some, so the orchestrator decides where they come from.
- Planted faults. A copy of each changed main file was saved outside the repo
  (`C:\scratch\route-reconcile-fixer\orig`), faults were put into the working files, `StepCheckTest` was run against
  each, and the copies were put back; `diff` against them printed nothing. (A) The old `Planner` and
  `ForwardingTable` from `HEAD`: only the size test failed, its check of 16,000 adds over the 30-second margin by
  22.3 seconds. (B) Three faults in the new `Planner` at once (the steps' prefixes left out of the probe set, a
  probe never taken off the third-path map, and the old per-op `apply` with the old `with`): the step-prefix test
  (no violation found) and both naive contrasts (later steps named as well) failed; the size test passed, because
  the old `apply` of 16,000 adds stayed inside the margin (the test class took 16.25 seconds). So the size went up
  to 32,000. (C) The old `apply` alone, at 32,000: the size test failed at its apply line, over the margin by 38.6
  seconds. The old check was not run at 32,000; it already failed at 16,000.
- Commit authorship (honesty finding 6). Every commit in this repo, from `393e11c` on and this step's included, was
  made by an AI agent under the machine's git identity, so the author field shows Alex's name and personal email
  address; each carries the `Co-Authored-By` trailer. History is not rewritten. Whether later agent commits use
  another local identity is for Alex or the orchestrator to decide.
- `.\mvnw.cmd -o -B "-DargLine=-Xmx512m" verify` with `MAVEN_OPTS` `-Xmx512m`, one run at a time. The first run
  failed only in `ReadmeBlocksTest`, because `docs/NUMBERS.md` still held 2781. `docs/NUMBERS.md` was then updated
  with an editor from `.\demo.cmd counts` (the line count and the longest-line line changed; the case table is the
  same), and the final run, after this entry was written, gave BUILD SUCCESS, 261 tests, 0 failures, 0 errors, 1
  skipped (`ProhibitRouteTest`). Free memory was read before every Maven, demo and java run of this step: 1173,
  1183, 1139, 1222, 1199, 1149, 1148 and 1115 MB, against the 300 MB floor of R3-D37, so no run waited. Every
  reading is in `C:\scratch\route-reconcile-memory.log`.

Code review, 18 findings:

1. Major. The step check's run time grew with the square of the number of differences, and its locals were
   misnamed. Fixed, as S2 item 1 says. The locals are now `desiredTable` and `probePrefixes`, and
   `Reconciler.ranges` calls its desired table `desiredTable` too. The README Limits line with a measured time is
   for the docs step, which writes that section; it should take its figure from a fresh run of the same command
   (S2 item 1 has this step's: 42,111 routes in 4.4 seconds).
2. Major. `ProhibitRouteTest` checked an enum name, not the mapping. Fixed: it asserts that the desired table of a
   `kernel.txt` holding `prohibit 10.7.0.0/16` is that prefix with the answer trap, through
   `KernelRoutes.desired(KernelRouteReader.read(...))`. It names no route type, so it compiles today, and it stays
   skipped with its `@Disabled` text word for word.
3. Minor. No test can fail on `CaseRun.result()`, and its local `agree` hid half its meaning. Partly fixed: `agree`
   is gone, and the condition reads `noRangeLeft && violations.isEmpty() && emptyAgain`, with a comment naming the
   three parts. Declined for the build limit: the assertion with one `StepViolation` (about 6 to 9 counted lines
   with its imports). So no test checks the failure sentence yet.
4. Minor. `ConvergenceTest`'s third assertion follows from its first. Kept, because criterion 10 names it, with a
   comment saying so. For the docs step and the cheat sheet: do not present it as a separate check.
5. Minor. Members that nothing read: `Op.before()`, `StepViolation.oldAnswer()` and `newAnswer()`,
   `ForwardingTable.size()` and `Counts.block()` with no argument. The Javadoc option: `Op` now says that no main
   code reads `before` since cut item 3 removed the per-prefix list, and why it stays. Refusing an op whose `before`
   differs from the table (about 3 lines and a test) is declined for the build limit. `ForwardingTable.with` joins
   the list: nothing in `src` calls it now, and its Javadoc says so; it stays because spec section 6 names it.
6. Minor. `sample` read and worked through its case twice. Fixed: `Main`'s `sample` branch prints through the same
   `reconcile` method as `demo`, from one `SampleOutput.run()`, which gives the same text, and `ReadmeBlocksTest`
   reads the case once.
7. Minor. `TablePairs` hard-coded a /20. Fixed: lengths run from the universe's own to 32, and the offset is drawn
   below the universe's size, `Math.toIntExact(1L << (32 - length))`, which refuses a /0 or a /1 instead of going
   wrong without a word. For a /20 the calls on the random source are the same as before, so both universes print
   the figures T1 recorded. `ExhaustiveUniverseTest.SIZE` stays 4,096 for its two /20s.
8. Minor. Unused generality in `OracleCase`. Fixed: it holds the expected lines as a `List<String>`, and the
   `ExpectedLine` record, the varargs filter and the `Kind` enum are gone. A line whose first word is not one of
   the five kinds, in lower case, is still refused, now by a pattern. 8 counted lines saved.
9. Minor. Test lines that are hard to explain one by one. Partly fixed, at no line cost: brackets around both
   shifts in `LinearScan`; masks written `~((1L << (32 - length)) - 1)` in `TablePairs` and
   `TrieAgainstLinearScanTest`; the map there is `scan` and the scan's answer `expected` (the suggested
   `scanEntries` made a line of 122 characters); `outside` is `outsideUniverse`, with a comment saying what it holds
   before and after the loop; `seen` is `runs`, with a comment naming each slot. Declined for the build limit: four
   separate counters and the subtraction after the loop (2 to 3 lines).
10. Minor. `ForwardingTable` accepts an entry whose answer is none. Declined for the build limit (3 lines and a
    test). The Javadoc of `lookup` keeps its sentence about `Match`, which is still where such an entry is refused.
11. Minor. No test reaches the tie that `KernelRoutes.desired` refuses. Declined for the build limit (about 5
    counted lines with the import). The throw stays; C2 already lists it as checked by no test.
12. Minor. `MainTest` and `AsciiOutputTest` check wiring only. The Javadoc option: both now say so, and name
    `ReadmeBlocksTest` as the test that catches a change to the grid or the plan.
13. Minor. The second half of why rule 1 always holds in `Reconciler.why`. Kept to mirror `docs/MODEL.md` 6.4,
    with a comment saying it always holds there.
14. Minor. `Ipv4Address.parse` and `LpmTrie.put`. Fixed at no line cost: `parse` checks the number of parts and
    every part once, before adding them up; `put` makes a missing child with a plain `if` and then steps down to it.
15. Minor. `GridPrinter.cell` repeated "no route". Fixed: it prints `match.answer().show()`, then ` (/n)` only when
    a prefix matched.
16. Minor. `SampleOutput.ROOT` is the root for every command. Renamed `REPO_ROOT`; its Javadoc says so and names
    `Numbers` and `Counts` as users.
17. Minor. `PlanPrinterTest` said "longest prefix" for the longest prefix text. Reworded: the delete's prefix text
    is the longest in the plan (15 characters) and sets the padding.
18. Minor. A byte-order mark is refused with a message that does not name it. The documentation option:
    `docs/FORMAT.md` section 1 names the mark (character code 65279 at column 1 of line 1), says to save the file
    without one, and says Windows PowerShell 5.1 writes it when `Set-Content` or `Out-File` is given
    `-Encoding utf8` (checked on this machine: both files began with the bytes EF BB BF). The message in
    `LineSource` is unchanged: naming the mark there with a reader test costs about 4 lines.

Security review, 7 findings: S1 items 1 to 7, and S2 items 1 to 7 for what was done.

Honesty review, 6 findings:

1. Major. The README stops at an empty `## How it works`, and no README or `docs/` text yet says the workflow file
   has not run. A gate for the docs step, as the finding says, not a defect in the work done: this step writes no
   README text below the first screen. For the docs step: every section of spec 12 below the first screen; in
   `## Limits`, in substance, that the workflow file has not run, that it was built and run on JDK 26 only, IPv4
   and the main table only, that real `ip route` output, netlink and switches are not read, and that lines stay
   within 100 characters for the committed cases only; in `## How the tests were checked`, that an AI agent wrote
   the expected results separately, from the model documents and the cited sources only, in a folder with no code;
   in `## Commands`, timings only from `docs/evidence/timings.txt`, with the path added to `FixturePathCaseTest` and
   a timing check to `ReadmeBlocksTest`, as M8 asks. That check needs Java lines and none is left (see above).
   Acceptance should not start while the README has an empty section.
2. Minor. `docs/FORMAT.md` line 20 said links are not followed, which was false for the folders above the file.
   Fixed, as S2 items 2 and 3 say.
3. Minor. "Where the repo stands" in the build plan (in the repo then, kept outside it since the publish-readiness
   pass) was out of date. Updated, each figure with its date: 1878 at commit `63fc8c8`, and 2800 in 64 files from
   `.\demo.cmd counts` at this step.
4. Minor. The honesty review queried the Linux runner label on line 15 of `.github/workflows/ci.yml`, while spec
   section 3.1 item 7 fixes the file with that label. Left for the orchestrator, as the finding asks; the file is
   unchanged. The choices: keep the label as the platform identifier that spec 3.1 item 7 requires, or change the
   matrix to `[macos-latest, windows-latest]`, which keeps a POSIX leg for `./mvnw` and `./demo.sh`. Either way the
   README Limits section says the workflow has not run. Settled in the publish-readiness pass (P2): the label is
   kept as an ordinary runner label.
5. Minor. `cases/NOTES.md` says its lines were derived "by hand" and names no author. `NOTES.md` is unchanged (the
   oracle's record, O2). `docs/FORMAT.md` section 5 now says that an AI agent, given only the model documents, the
   saved sources and a brief, and no code, wrote `cases/` and `cases/NOTES.md` in a folder of its own. The README
   sentence is the docs step's (item 1).
6. Minor. The author field of every commit. Recorded above under F1. History is not rewritten, and no email address
   is written into the repo.

Adversarial review, 2 findings:

1. Minor. No test covered a step on a prefix in neither table. Fixed:
   `StepCheckTest.aStepOnAPrefixInNeitherTableIsCheckedAtItsOwnAddresses` runs the five steps of the finding on
   `split-into-halves` (add 10.7.0.32/27 to drop, the real plan, delete the /27) and expects its 8 violations,
   steps 1 to 4 at 10.7.0.32 and 10.7.0.63, each seen as drop. The rewritten check keeps the steps' own prefixes in
   its probe set; with that line made a no-op (planted run B above), the test failed with no violation found.
   `docs/MODEL.md` 7.4 now says that a step's own prefix joins the probe set.
2. Minor. The universes never see some shapes of table. The second option: one line added at the end of T1 saying
   what the brute force covers. Drawing covering prefixes of length 1 to 19 in `TablePairs` would change the seeded
   draws of both universes and needs lines the build limit does not have.

## DevOps clean-clone pass

### D1. Clean-clone pass: every check passes after one fix to .gitattributes (2026-11-24)

- Plan step 9, run by the DevOps step, an AI agent that wrote no module of this repo, in fresh clones under
  `C:\scratch`: first of `8926132`, then of the fix `fd813fd`. The commands, every figure and every free-memory
  reading are in `docs/evidence/timings.txt`, written with an editor as UTF-8. No reading was under the 300 MB floor
  of R3-D37 (the lowest was 1447 MB), so no run waited. `MAVEN_OPTS` was `-Xmx512m`, every Maven command line
  carried `"-DargLine=-Xmx512m"`, and one run went at a time. The scratch clones and folders were deleted afterwards.
- One check failed on a clean clone of `8926132`: `git ls-files --eol mvnw demo.sh cases` (criterion 18) showed
  `cases/NOTES.md` as `i/lf w/crlf attr/text=auto`. Git for Windows on this machine sets `core.autocrlf` to true in
  its system config, and Markdown files fall under `* text=auto`. The working copy never showed it, because
  `NOTES.md` was copied in with LF endings and never checked out there. Fixed in `fd813fd`: `cases/** text eol=lf`
  appended to `.gitattributes`, the earlier lines unchanged. No source, test, script or case file changed, and no
  code was changed for a timing figure.
- Pass 2, in a new clone of `fd813fd`: `bash ./mvnw -B verify` green; the cold-cache build green with its folder
  empty before it (193 downloads, all from Maven Central); five green `.\mvnw.cmd -B verify` runs in a row, each with
  261 tests, 0 failures, 0 errors and 1 skipped; the demo timing PASS (the first, compiling run 2.636 s; the median
  of the three runs after it 0.385 s, against a `java Hello.java` baseline median of 0.601 s); `Main.class` not
  compiled again; `git status --porcelain` empty after the runs; the outputs of `bash ./demo.sh` and `.\demo.cmd`
  byte-identical, with or without carriage returns removed; `mvnw` and `demo.sh` at mode 100755; every file under
  `cases`, `mvnw` and `demo.sh` at `i/lf w/lf`; `demo.cmd` and `mvnw.cmd` at `w/crlf`.
- 77 other text files under `* text=auto` (the Markdown files, the Java sources, `pom.xml` and others) are checked
  out with CR LF on this machine. No criterion names them, and the build, the tests and both demo scripts pass with
  them, so they are left as they are.
- The workflow file matches spec 3.1 item 7 and has not been run (`docs/evidence/timings.txt` section 8). S2 item 7
  and honesty finding 4 under F1 stay open for the orchestrator.
- For the docs step: `docs/evidence/timings.txt` now exists. M8's note stands: adding its path to
  `FixturePathCaseTest` and a timing check to `ReadmeBlocksTest` needs Java lines, and this step changed no Java
  file (2800 of 2800 at F1).

## Docs step

### W1. README text below the first screen, written from the finished code (2026-11-24)

- Plan step 10, the README part, run by an AI agent that wrote no module of this repo, from build spec section 12
  and the finished code, model documents, cases and evidence files. Changed: `README.md` (the role line and every
  section below the first screen), the build plan's "Where the repo stands" (the plan was in the repo then and is
  kept outside it since the publish-readiness pass) and this entry. No Java file, script, case file or
  `docs/NUMBERS.md` changed.
- First screen. Unchanged apart from the role line, which now ends with an HTML comment on the same line marking it
  as a draft for Alex to confirm or rewrite before any push (ground rule 11, spec 12). The rendered page does not
  show the comment, and `ReadmeFirstScreenTest` still finds the line by its start, "Commissioned by ". 36 lines sit
  above the first `## ` heading (an awk count), against the limit of 38.
- The block and `docs/NUMBERS.md`. `.\demo.cmd sample` printed the block and the result sentence, and `diff` against
  the README between the sample markers printed nothing. `.\demo.cmd counts` printed `Numbers.page()`, and `diff`
  against `docs/NUMBERS.md`, carriage returns removed, printed nothing, so that file was left as it is (2800 lines in
  64 files, the case table unchanged).
- Below the first screen, the spec 12 sections in its order: How it works (five paragraphs, then the links to the
  three model documents), How the tests were checked (its six points), Commands, Limits (its nine points), Next step
  (not built), Licence and sources. `probe` is not listed, because it was not built (C1).
- Where each figure below the first screen comes from:
  - 16 case folders: `ls -d cases/*/ | wc -l`, and the rows of `docs/NUMBERS.md`.
  - "no disagreement found in 200 seeded runs" and, for each universe of `ExhaustiveUniverseTest` and
    `ConvergenceTest`, "no violation found in 100 seeded runs", every run using randomness, with 4,096 addresses
    each: printed by this step's first `.\mvnw.cmd -B verify`, before any edit.
  - `plan refused: needs 3 entries at its peak; the table holds 2` and `every address goes the same way on both
    sides`: `.\demo.cmd reconcile cases\table-too-small` (exit 1) and `.\demo.cmd reconcile cases\harmless-extra`
    (exit 0), run in this step. Also run: `reconcile cases\no-such-case` (exit 2), `reconcile
    cases\quiet-misroute` (exit 0), and `probe cases\quiet-misroute 10.0.0.1`, which printed the usage line and
    exited 2, so `probe` is indeed not built.
  - 2.636 s, 0.385 s and 0.601 s, JDK 26.0.1 and Windows 11: `docs/evidence/timings.txt`, its header and section 4,
    as spec 12 asks.
  - No case file changed since the oracle step: `git log --oneline -- cases` lists `ffd6576` only.
  - The source titles, sections, blocks and the read date: `docs/MODEL.md`, section Sources.
- Earlier findings this step answers:
  - Honesty finding 1 (F1). Every spec 12 section now has text. Limits says that the workflow file has not been
    run, that the repo was built and run on JDK 26 only, IPv4 and the main table only, that real `ip route` output,
    netlink and switches are not read, and that the 100-character limit holds for the committed cases only. How the
    tests were checked says that an AI agent wrote the expected results separately, from the three model documents,
    saved copies of the sources and a brief only, in a folder with no code.
  - Code finding 4 (F1). `ConvergenceTest`'s empty second plan is given as following from "no prefix difference is
    left", not as a separate check.
  - Adversarial finding 2 (F1). The README says that the drawn prefixes lie inside each universe, apart from a
    default route, so no shorter covering prefix is drawn.
- Not done, left for the orchestrator:
  - M8, honesty finding 1 and D1 ask for `docs/evidence/timings.txt` in `FixturePathCaseTest`'s list and a timing
    check in `ReadmeBlocksTest`. Both need Java lines, and the count is 2800 of 2800 (`StructureTest` fails above
    it), so no Java file was changed. The README says instead that its timings are copied from that file by hand and
    that no test compares them with it.
  - Code finding 1 (F1) suggested a Limits line with a measured step-check time. Spec 12's Limits list has no such
    line and this step follows that list, so none was added; S2 item 1 keeps the measured figures.
- Kept out of the repo, as spec 12 says: the About line and the topics are kept outside this repo. No cheat sheet
  is in the repo.
- Checks on the working tree, with the patterns typed on the command line only: the dash grep of criterion 20, the
  company-name grep of criterion 21 over the files and the wording greps of criterion 22 printed nothing; `README.md`
  holds only printable ASCII; `ReadmeFirstScreenTest`'s pattern for a JUnit test count finds nothing in it.
- `.\mvnw.cmd -o -B "-DargLine=-Xmx512m" verify` before any edit: BUILD SUCCESS, 261 tests, 0 failures, 0 errors, 1
  skipped. After the README edits, `.\mvnw.cmd -o -B "-DargLine=-Xmx512m"
  "-Dtest=ReadmeBlocksTest,ReadmeFirstScreenTest,GridPrinterTest" test`: 12 tests, 0 failures, 0 errors. The final
  `.\mvnw.cmd -B verify` ran after this entry was written. `MAVEN_OPTS` was `-Xmx512m`, and one run went at a time.
  Free memory was read before every Maven and demo run of this step: 1524, 1511, 1472, 1482, 1482, 1477, 1477, 1515
  and 1534 MB before this entry, against the 300 MB floor of R3-D37, so no run waited. Every reading is in
  `C:\scratch\route-reconcile-memory.log`.

2026-11-24. Final council review (five seats): approved for Alex's review, average 8.0, 5 of 5 approving; the record is kept outside the repo.

## Publish-readiness pass (2026-11-26)

- Run by an AI agent that wrote no module of this repo. The pass builds nothing new: it takes out of the repo what
  points at the build's private notes, hardens the workflow file and settles the findings left open for it, with no
  behaviour change. Nothing was pushed, no remote was added, no tag was moved and no history was rewritten.
- Decision ids such as R3-D37, R3-D12 and R2-D28, and plan step numbers such as "plan step 9" or "section (e) step
  11", refer to the build log and the plan kept outside this repo. The build spec, cited by section number
  throughout this file, is kept outside this repo too.
- Before any edit, at `e7fa08b`: `.\mvnw.cmd -B "-DargLine=-Xmx512m" verify` with `MAVEN_OPTS` `-Xmx512m` gave
  BUILD SUCCESS, 261 tests, 0 failures, 0 errors, 1 skipped; `.\demo.cmd counts` gave 2800 counted lines in 64
  files; `.\demo.cmd` exited 0, and its output was saved outside the repo for the comparison at the end.

### P1. The build plan is kept outside the repo (2026-11-26)

- `docs/BUILD_PLAN.md`, the module plan of B3, was copied to a private store outside this repo from the committed
  blob (`git show HEAD:docs/BUILD_PLAN.md` at `e7fa08b`), with a header added above the copied text. `cmp` of the
  copied part against the blob found no difference. The file was then removed with `git rm`. It stays in the git
  history; whether that history is rewritten before any push is for Alex to decide.
- Every reference to it was changed, 12 in all. In this file, the entries that record the plan as a file in the
  repo (B3, the new allocations of C2, honesty finding 3 under F1, and W1) now say "the build plan (in the repo
  then, kept outside it since the publish-readiness pass)". M1, M2, M3, M5, C1, the cut item 4 note of C2 and T1
  now say "the build plan (kept outside this repo)". `docs/evidence/acceptance.txt` criterion 2 records a
  `git diff --stat` listing; its entry for the file now reads the same way as B3, and its recorded results are
  unchanged. The README never linked to the file.
- The final council review asked for this before publishing: the plan was 360 lines of agent workflow outside the
  spec's layout, already out of date, and it named the private notes.

### P2. Wording that pointed at the private notes, and honesty finding 4 (2026-11-26)

- The publish wording check (the patterns typed on the command line only, never written into the repo) was run over
  every tracked file. Apart from the build plan (P1), it found five places, each changed here:
  1. `docs/evidence/acceptance.txt` line 1 and `docs/evidence/timings.txt` line 1 named the private plan file of the
     build. Both now read "plan section (e) step 11" and "plan section (e) step 9", like the other plan step
     references in this file.
  2. `docs/evidence/acceptance.txt` criterion 27 gave the folder path of the private notes store. It now says the
     cheat sheet exists outside this repo, with its frontmatter, H1 and "Last updated" line. The recorded result is
     unchanged.
  3. W1 here said the About line and the topics stay in that store. It now says they are kept outside this repo.
  4. Honesty finding 4 under F1 gave the reason the reviewer queried the Linux runner label. It now names the query
     only, and records how it is settled: the label is kept as an ordinary runner label. The workflow file still
     names it on line 15, as spec 3.1 item 7 requires.
- The other matches of the check are ordinary words and are left as they are: "applied" and "apply" in their usual
  sense ("applied as stated", "the cut order is applied"), and "plan step" in `README.md`, `docs/FORMAT.md`,
  `docs/NUMBERS.md` and `Numbers.java`, where it means a step of the reconcile plan.
- Left as recorded: `docs/evidence/acceptance.txt` criterion 1 quotes the old `@Disabled` text of
  `ProhibitRouteTest` (P3), and criterion 23 records the `git ls-files` command that checked no cheat sheet file is
  in the repo.
- Kept, with Alex to decide: the role line of the README and its draft marker, and the counts line "lines held back
  for Alex's drills" (`Counts.java`, shown in `docs/NUMBERS.md`), which is program output.

### P3. The drill test message names no missing file (2026-11-26)

- The `@Disabled` text of `ProhibitRouteTest`, the one skipped test, pointed readers at a cheat sheet that is not in
  the repo. Only the string literal changed, to "A practice exercise left unimplemented on purpose.", split over the
  same two lines as before ("A practice exercise left " on line 21, `+ "unimplemented on purpose."` on line 22), so
  no counted line was added or removed. No other change: the Javadoc and the test body are as they were.
- `.\demo.cmd counts` after the edit printed the same text as before it, byte for byte (`fc /b`): 2800 counted
  lines in 64 files, longest line 120 characters, largest class 110 lines, so `docs/NUMBERS.md` and its drift test
  in `ReadmeBlocksTest` still hold. Free memory was read before the run; the first reading was under the floor of
  this pass, and the run started only after two later readings were above it.
- `docs/evidence/acceptance.txt` criterion 1 quotes the old text as it was recorded on 2026-11-24, and is left so.

### P4. The workflow file pinned and hardened; S2 item 7 settled (2026-11-26)

- `.github/workflows/ci.yml`, as S2 item 7 asked before the first run:
  1. Each `uses:` is pinned to the full 40-character commit id of the newest full release tag in the major version
     the file named, with that tag in a comment:
     `actions/checkout@d23441a48e516b6c34aea4fa41551a30e30af803 # v6.1.0`,
     `actions/setup-java@b6effb05e454b25005698d916606bdc6ffcbf961 # v5.7.0` and
     `actions/upload-artifact@b7c566a772e6b6bfb58ed0dc250532a479d7789f # v6.0.0`.
  2. The checkout step has `persist-credentials: false`, so its token is not left in the clone's git config.
  3. The `build` job has `timeout-minutes: 30`. The default is 360 minutes, and a hung run would hold a runner for
     that long.
  4. The top-level `permissions:` block with `contents: read` was already there (B1) and is unchanged; no job needs
     more, upload-artifact included. The runner labels on line 15 are unchanged.
- How the ids were found: `git ls-remote https://github.com/actions/<name> "refs/tags/v*"` for each action, run on
  2026-11-26. None of the three chosen tags has a peeled `^{}` line in that listing, so each is a lightweight tag
  and its id is the commit id. The moving major tags peel to the same commits: `v6` of checkout, `v5` of
  setup-java and `v6` of upload-artifact each list the same id as the pinned full tag.
- Newer major versions exist and were not taken, because a new major is a change to try on a first run, not a pin:
  checkout `v7.0.1`, setup-java `v6.3.0` and upload-artifact `v7.0.2` were the newest tags listed that day.
- The workflow has still never run. README Limits says so, and that line changes only after a first green run.

### P5. The oracle's notes name their author; two README sentences (2026-11-26)

- `cases/NOTES.md` line 3 said each expected line "was derived by hand", which, read on its own, implies a person
  did it. It now says each was "worked out by the AI agent of the oracle step, without code, from the model
  documents only". Only that paragraph (lines 3 to 7) was rewrapped, and it still has five lines, so every line
  from line 8 on is where it was. No `kernel.txt`, `table.txt` or `expected.txt` changed.
- This edits the oracle's own record, so three earlier statements now hold for the oracle's commit, not the tip:
  1. The oracle's original line 3 stays in commit `ffd6576` (`git show ffd6576:cases/NOTES.md`).
  2. O2's SHA-256 record (each of the 49 committed blobs equal to the oracle's scratch file) and its "no file was
     edited after copy-back" match `ffd6576`. For `cases/NOTES.md` they no longer match the tip; the other 48 files
     are unchanged.
  3. `git log --oneline -- cases` now lists two commits, `ffd6576` and this pass's commit, where W1 and acceptance
     criterion 25 recorded `ffd6576` only. Honesty finding 5 under F1 ("`NOTES.md` is unchanged") is superseded by
     this entry.
- `README.md`, How the tests were checked: the disagreement log point now says that no `kernel.txt`, `table.txt` or
  `expected.txt` has changed since the oracle step's commit, instead of no file under `cases/`.
- `README.md`, Commands: "These timings are copied from that file by hand" implied a person as well. It now says an
  AI agent copied them from `docs/evidence/timings.txt`; still no test compares them with it.
- `CaseFactoryTest`, `ReadmeBlocksTest`, `ReadmeFirstScreenTest` and `AsciiSourceTest` run in the final build (P7).
  No drift test pins `cases/NOTES.md` or the two README sentences.

### P6. The open items, restated with their state on 2026-11-26

W1 ends with a list "left for the orchestrator", and D1 and the acceptance evidence name items left open. Their
state after this pass:

1. A timing drift test (M8, honesty finding 1 and D1): `docs/evidence/timings.txt` in `FixturePathCaseTest`'s list
   and a check in `ReadmeBlocksTest` that the README timings match it. Still not done. It needs Java lines, and the
   count is 2800 of the 2800 build limit. The README says an AI agent copied the timings and that no test compares
   them with the file.
2. A Limits line with a measured step-check time (code finding 1). Declined: spec 12's Limits list has no such line.
   S2 item 1 keeps the measured figures.
3. S2 item 6, `LineCounterTest` writing under the system temp folder. Declined, with the reason S2 gives; unchanged.
4. S2 item 7, the workflow's actions on major tags and the checkout token. Done in P4.
5. Honesty finding 4, the Linux runner label. Settled in P2: kept as an ordinary runner label.
6. Honesty finding 6, the author field of every commit. Unchanged. History is not rewritten, and no email address
   is written into the repo.

For Alex to decide, none of them done here: the README role line and its draft marker; whether the git history is
rewritten or squashed before any push, since it still holds the build plan and the wording P1 and P2 changed, and
since commit ids in this file and the evidence would then break; a first run of the workflow, on a private copy
first, before the README Limits line about it changes; and the counts line about drills (P2).

### P7. Checks after the pass (2026-11-26)

- Run in the repo after P1 to P5 were committed, one run at a time, `MAVEN_OPTS` `-Xmx512m`:
  1. `.\mvnw.cmd -B "-DargLine=-Xmx512m" verify`: BUILD SUCCESS, 261 tests, 0 failures, 0 errors, 1 skipped
     (`ProhibitRouteTest`), the same as before the pass. `StructureTest`, `ReadmeBlocksTest`,
     `ReadmeFirstScreenTest`, `CaseFactoryTest` (110 tests), `AsciiSourceTest` and `FixturePathCaseTest` passed.
  2. `.\demo.cmd`: exit 0. Its output has the same SHA-256 as the output saved before the pass.
  3. `.\demo.cmd counts`: the same bytes as before the pass (`fc /b`), 2800 counted lines in 64 files.
- The publish wording check, a company-name check and a check for both dashes, with the patterns typed on the
  command line only, over every tracked file: no match apart from the ordinary words P2 lists and the record of
  the removed file in P1. Every file this pass touched holds printable ASCII only. Each new commit message was read
  back with `git log --format=%B` and checked the same way.
- `git remote -v` prints nothing, and no tag was added or moved.
- Free memory was read before every Maven, demo and java run of this pass, against a floor of 1,536 MB: 3247, 3337
  and 3324 MB before the first three runs; 1273 MB before the P3 counts run, under the floor, so it waited, then
  2354 and 2798 MB, after which it ran (the two re-checks came 37 and 72 seconds after the low reading, sooner than
  the two minutes the pass allows); then 3131, 3181 and 3171 MB. Every reading is in `C:\scratch\round4-memory.log`,
  outside the repo. The final `.\mvnw.cmd -B verify` ran after this entry was written.

### Published (2026-11-30)

- Alex decided on 2026-11-30 to publish the repo now and to learn it later. The README role line is confirmed as
  written and its draft lead-in is removed. History, tags, branches and the author email are left as they are;
  only `main` is pushed, to github.com/aleks-drozy, as a private copy first.
- The workflow's first run on GitHub Actions passed on both legs, Ubuntu and Windows, and the repo was then made
  public. The README line that said the workflow had not run now says so.
