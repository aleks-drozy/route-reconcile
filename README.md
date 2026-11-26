# Route Reconcile

Compares a model of Linux kernel routes with an invented switch table, shows where traffic would go differently, and plans the fixes.

<!-- sample:start -->
```text
two-uplinks: where the kernel and the switch table send traffic differently
addresses    kernel sends it                           table sends it
10.0.1.0/24  via 192.0.2.4 eth4 (/24)                  via 192.0.2.3 eth3 (/23)
             /24 missing from the table, the /23 carries it
10.0.2.0/25  drop (/25)                                via 192.0.2.1 eth1, 192.0.2.2 eth2 (/0)
             /25 missing from the table, the /0 carries it
10.0.3.0/24  via 192.0.2.3 eth3, 192.0.2.4 eth4 (/24)  via 192.0.2.4 eth4 (/24)
             equal-cost set is missing 1 next hop
10.0.4.0/22  trap (/22)                                drop (/22)
             unreachable programmed as drop
10.0.8.0/24  via 192.0.2.1 eth1, 192.0.2.2 eth2 (/0)   via 192.0.2.4 eth4 (/24)
             /24 in the table is not in the kernel

plan: adds and changes longest prefix first, then deletes shortest first; peak 7 of 8
  1  add     10.0.2.0/25  drop
  2  add     10.0.1.0/24  via 192.0.2.4 eth4
  3  change  10.0.3.0/24  via 192.0.2.3 eth3, 192.0.2.4 eth4
  4  change  10.0.4.0/22  trap
  5  delete  10.0.8.0/24
```
<!-- sample:end -->

After 5 steps both tables send every address the same way, no address took a third path, and a second plan is empty.

The switch table here is an invented model: its file format, actions and capacity rule belong to this repo. The tool reads its own text files, not real ip route output, netlink or any switch.

Commissioned by Alex. Researched, chosen, designed, written and tested by AI agents. <!-- Role line: a draft for Alex to confirm or rewrite before any push. -->

Run it with `.\demo.cmd` on Windows or `./demo.sh` elsewhere. Tested on JDK 26 only; the demo scripts ask for JDK 22 or newer, and the build compiles at release level 21.

## How it works

Each case is a folder with two text files. `kernel.txt` holds routes of the Linux main table in this repo's own
format, modelled on the words `ip route` uses: unicast routes with one next hop or an equal-cost set, and `blackhole`
and `unreachable` routes, each with an optional metric. `table.txt` is a dump of an invented switch forwarding table:
a capacity line, then one entry per prefix with one of three actions, `forward` to a set of next hops, `drop` or
`trap`. Of the kernel routes for one prefix only the lowest metric counts. `blackhole` becomes `drop` and
`unreachable` becomes `trap`, both mappings this model's own choice.

An answer is what a lookup returns: forward to a set of next hops, drop, trap, or no route. Both sides are looked up
by longest match: of the prefixes that contain an address, the longest gives the answer. Two answers are equal when
the action is the same and, for forward, the next hops are the same set in any order. In the grid each cell is the
answer and the length of the prefix that gave it, so `via 192.0.2.3 eth3 (/23)` means the table's /23 matched.

The tool makes two comparisons. The prefix comparison lists every prefix that is missing from the table, extra in
it, or in both with different answers, and it drives the plan. The traffic comparison finds the ranges of addresses
that would go a different way, and it drives the grid, with the reason under each range. They answer different
questions. In `cases/harmless-extra` the table holds a leftover /25 with the same answer as the /24 that covers it:
the grid prints `every address goes the same way on both sides`, and the plan still deletes the /25. The grid's
first entry above is the other way round: a /24 never reached the table, nothing is dropped, and its addresses
quietly follow the /23 to another next hop.

The tool does not look up every IPv4 address. It looks up a set of probes: `0.0.0.0`, and for every prefix on either
side its first address, its last address and the address after it. The first and after-last addresses cut the
address space into intervals that no prefix starts or ends inside, so every address in an interval has the same
matches on both sides as the probe at its start. The probes therefore stand for every address, at every step of a
plan as well, and `ExhaustiveUniverseTest` checks this by brute force (below).

The plan turns each prefix difference into one step: add, change or delete. Adds and changes go first, longest
prefix first, then deletes, shortest prefix first. This order is the repo's own design. With the table changing one
entry at a time, it keeps every address on its old path or its new one at every step: `docs/MODEL.md` section 7.5
gives the argument for this model, and the step check tests it after every step. Deleting first, or adding a short
prefix before a longer one inside it, can send addresses down a third path for a while. Peak use, the table size
after the last add and before the first delete, is the number of distinct prefixes in either table. When it is more
than the table's capacity, the plan is refused with both numbers and exit code 1. It is never reordered to fit.

More in [docs/MODEL.md](docs/MODEL.md) (the model and its arguments), [docs/FORMAT.md](docs/FORMAT.md) (the file
formats and how input is refused) and [docs/ASSUMPTIONS.md](docs/ASSUMPTIONS.md) (every choice, each labelled as the
model's own or as taken from a cited source).

## How the tests were checked

- **Expected results from a separate author.** An AI agent given only the three model documents, saved copies of
  the cited sources and a brief, in a folder with no code, wrote the 16 case folders under `cases/` with their
  `expected.txt` files, and its working for every expected line in [cases/NOTES.md](cases/NOTES.md).
  `CaseFactoryTest` holds the tool to those files both ways: every expected line is produced, and no other line is.
- **The step check and the two naive orders it catches.** After every step of a plan, every probe must have its old
  answer or its new one. The real plan gives no violation on any committed case. The same steps in two naive orders
  are committed contrasts that must fail: deletes first on `cases/split-into-halves` sends the old /24's addresses
  down the default route, and adds shortest first on `cases/nested-adds` sends the /16's addresses to the /8's
  router. `StepCheckTest` checks the step and the address the check names for each.
- **The trie against a linear scan.** Lookups go through a binary trie with one address bit per level.
  `TrieAgainstLinearScanTest` compares it with a plain scan that applies RFC 1812 rules 1 and 2 to a list, on every
  probe of every case and in seeded runs of puts and removes: no disagreement found in 200 seeded runs, all of them
  using randomness.
- **The exhaustive /20 universes.** `ExhaustiveUniverseTest` draws seeded table pairs inside 10.20.0.0/20 and
  192.0.0.0/20, below and above 128.0.0.0, and looks up all 4,096 addresses of each one by one, without the probes.
  The addresses whose answers differ are the union of the reported ranges, every address has its old or its new
  answer after every plan step, and every address agrees after the plan. It also runs the same steps in the two naive
  orders and checks that the steps where some address takes a third path are the steps the step check names. For
  each universe: no violation found in 100 seeded runs, all of them using randomness. The drawn prefixes lie inside
  the universe, apart from a default route, so no shorter covering prefix is drawn. The words "every address" in this
  README rest on this test.
- **Convergence.** `ConvergenceTest` applies the plan of every case that is not refused, and of seeded pairs in the
  same two universes, and checks that no prefix difference and no range is left, so a second plan is empty. For each
  universe: no violation found in 100 seeded runs, all of them using randomness.
- **The disagreement log.** When a case fails, `DECISIONS.md` logs the case, the line, both values, the text relied
  on and which side changed, and an expected line is never edited just to make a test pass. None has been logged so
  far: no `kernel.txt`, `table.txt` or `expected.txt` has changed since the oracle step's commit.

## Commands

Run from the repo root as `.\demo.cmd <command>` on Windows or `./demo.sh <command>` elsewhere.

- No command, or `demo`: the grid and plan of `cases/two-uplinks`, the result sentence, a disclaimer line and a hint.
- `reconcile <case-dir>`: the grid and plan of one case folder, then the result sentence when the plan fits.
- `sample`: the block and the result sentence at the top of this README. `ReadmeBlocksTest` fails the build when the
  README differs from them.
- `counts`: the text of [docs/NUMBERS.md](docs/NUMBERS.md), the Java line counts and one row per case with its
  ranges, prefix differences, plan steps, step violations, peak and capacity. `ReadmeBlocksTest` fails the build
  when that file differs.

Exit codes:

- 0: success, with or without disagreements.
- 1: the plan was refused because the table is too small. `reconcile cases\table-too-small` ends with
  `plan refused: needs 3 entries at its peak; the table holds 2`.
- 2: a usage or input error. A refused input line is printed as `<case folder>/<file> line <n>: <message>`.
- 3: from the demo scripts, when the JDK check or the compile fails.

Timings from [docs/evidence/timings.txt](docs/evidence/timings.txt), measured with `Measure-Command` in a fresh clone
on one Windows 11 machine with JDK 26.0.1:

- the first run, which compiles the main sources once into `target/demo-classes`: 2.636 s;
- the median of the three runs after it: 0.385 s, beside a median of 0.601 s for a one-line `java Hello.java`
  baseline, which the source launcher compiles in memory on every run.

The demo uses no Maven and no network, and it compiles again only when a main source file is added, removed or
changed. An AI agent copied these timings from that file; no test compares them with it.

## Limits

- IPv4 and the main routing table only.
- No local, connected or broadcast routes, no VRFs (virtual routing and forwarding instances) and no policy routing.
- Real `ip route` output, netlink and switches are not read.
- Equal-cost sets are compared as sets, with no weights and no hashing.
- The table is assumed to change one entry at a time, each change atomic.
- A plan that needs more room than the table has is refused, not solved.
- Printed lines stay within 100 characters for the committed cases only, which `GridPrinterTest` checks. A long set
  of next hops can pass that.
- Built and run on JDK 26 only.
- The workflow file `.github/workflows/ci.yml` has not been run.

## Next step (not built)

Read a stated subset of real `ip -4 route show` output for the main table, limited to the route types and options
this model already has, and add a second table source that, like `TableReader.read`, returns a `ForwardingTable`, so
the reconciler and the planner stay as they are.

## Licence and sources

MIT, see [LICENSE](LICENSE).

Each source was read on 2026-11-24 from a copy saved that day, and is cited by section or by name only. No text from
any of them is copied into this repo.

- RFC 1812, Requirements for IP Version 4 Routers, section 5.2.4.3. Of its five pruning rules, lookups apply rule 1
  (Basic Match) and rule 2 (Longest Match), and rule 4 (Best Metric) is applied once per prefix. Rules 3 and 5 are
  not modelled.
- RFC 4632, section 5.1, item 1: forwarding follows the longest matching prefix.
- ip-route(8), the iproute2 manual page, by route type and option name: `unicast`, `blackhole`, `unreachable`,
  `prohibit`, `local`, `metric`, `nexthop`, `weight` and `table`. Its text is under GPL-2.0 and is not copied.
- RFC 5737: the documentation blocks 192.0.2.0/24, 198.51.100.0/24 and 203.0.113.0/24, used in the cases.
- The IANA IPv4 special-purpose address registry: 10.0.0.0/8 as Private-Use (RFC 1918).

The table format, the trap mapping, the capacity rule, the probe set and the plan order are this repo's own and come
from none of these sources.
