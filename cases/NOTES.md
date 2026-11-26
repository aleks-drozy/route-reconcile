# Working for the committed cases

Each case in this folder, and each line of its `expected.txt`, was worked out by the AI agent of the oracle step,
without code, from the model documents only: `docs/MODEL.md`, `docs/FORMAT.md` and `docs/ASSUMPTIONS.md` in the
repo, together with the saved copies of the sources they cite (ip-route(8) by route type and option name, RFC 1812
section 5.2.4.3, RFC 4632 section 5.1 item 1, RFC 5737). No code was read or run to produce them. They were
written separately from the code, so the tests have something to hold the code to.

## Shorthand

- `F1`, `F2`, `F3`, `F4`: the answer `forward via 192.0.2.n dev ethn` for n from 1 to 4. For example `F2` is
  `forward via 192.0.2.2 dev eth2`. Any other answer is written out or named inside its case.
- A match is written `prefix: answer`. A `-` means no prefix contains the address, so the answer is `none`.
- Probe set (MODEL 6.2): `0.0.0.0`, then for every prefix in either table its first address, its last address and
  the address after it (nothing after `255.255.255.255`). Each probe is listed once, in unsigned order.
- Intervals: `0.0.0.0` with every first address and every after-address cut the address space into intervals. All
  addresses of one interval have the same match on each side. A range is a maximal run of neighbouring intervals
  with the same match on each side and different answers. In every case below each range is one interval.
- Why rules are numbered as in MODEL 6.4. The first rule that applies gives the text.
- Plan order (MODEL 7.2): ADD and CHANGE together, longest prefix first, equal lengths by first address; then
  DELETE, shortest prefix first, equal lengths by first address.
- Peak (MODEL 7.3): the number of distinct prefixes in either table. The plan fits when the peak is at most the
  capacity.

## Budgets kept by every case

- Next hops only 192.0.2.1 to 192.0.2.5, devices only eth1 to eth4.
- Destination prefixes only inside 10.0.0.0/8, 198.51.100.0/24 or 203.0.113.0/24, or 0.0.0.0/0. None inside
  192.0.2.0/24.
- At most two next hops in a set, except `equal-cost-order`, which has one set of three.
- Line 1 of every `kernel.txt` is a `# story:` comment. No other comment lines and no blank lines are used.
- Every table holds no more entries than its capacity, and no kernel file has two routes with one prefix and one
  metric.

## two-uplinks

Story: the switch has two uplinks, 192.0.2.1 on eth1 and 192.0.2.2 on eth2, sharing the default route as an
equal-cost pair. Inside 10.0.0.0/16 the table is behind the kernel in five places: the /24 10.0.1.0 under the /23
never arrived, the blackhole 10.0.2.0/25 was never written, the pair for 10.0.3.0/24 lost 192.0.2.3 on eth3, the
unreachable 10.0.4.0/22 went in as a drop, and the retired 10.0.8.0/24 is still there. The plan fits.

All prefixes are inside 10.0.0.0/16, apart from the default route 0.0.0.0/0, which both sides hold with the same
answer.

Labels: `U` is `forward via 192.0.2.1 dev eth1 via 192.0.2.2 dev eth2`; `E34` is
`forward via 192.0.2.3 dev eth3 via 192.0.2.4 dev eth4`.

Desired table (six routes, all metric 0, one per prefix):

| prefix | kernel route | answer |
|---|---|---|
| 0.0.0.0/0 | unicast, two next hops | U |
| 10.0.0.0/23 | unicast | F3 |
| 10.0.1.0/24 | unicast | F4 |
| 10.0.2.0/25 | blackhole | drop |
| 10.0.3.0/24 | unicast, two next hops | E34 |
| 10.0.4.0/22 | unreachable | trap |

Switch table, capacity 8, five entries:

| prefix | answer |
|---|---|
| 0.0.0.0/0 | U |
| 10.0.0.0/23 | F3 |
| 10.0.3.0/24 | F4 |
| 10.0.4.0/22 | drop |
| 10.0.8.0/24 | F4 |

Prefix spans:

| prefix | first | last | after |
|---|---|---|---|
| 0.0.0.0/0 | 0.0.0.0 | 255.255.255.255 | none |
| 10.0.0.0/23 | 10.0.0.0 | 10.0.1.255 | 10.0.2.0 |
| 10.0.1.0/24 | 10.0.1.0 | 10.0.1.255 | 10.0.2.0 |
| 10.0.2.0/25 | 10.0.2.0 | 10.0.2.127 | 10.0.2.128 |
| 10.0.3.0/24 | 10.0.3.0 | 10.0.3.255 | 10.0.4.0 |
| 10.0.4.0/22 | 10.0.4.0 | 10.0.7.255 | 10.0.8.0 |
| 10.0.8.0/24 | 10.0.8.0 | 10.0.8.255 | 10.0.9.0 |

Probes and lookups (15 probes):

| probe | kernel | table | answers |
|---|---|---|---|
| 0.0.0.0 | 0.0.0.0/0: U | 0.0.0.0/0: U | same |
| 10.0.0.0 | 10.0.0.0/23: F3 | 10.0.0.0/23: F3 | same |
| 10.0.1.0 | 10.0.1.0/24: F4 | 10.0.0.0/23: F3 | differ |
| 10.0.1.255 | 10.0.1.0/24: F4 | 10.0.0.0/23: F3 | differ |
| 10.0.2.0 | 10.0.2.0/25: drop | 0.0.0.0/0: U | differ |
| 10.0.2.127 | 10.0.2.0/25: drop | 0.0.0.0/0: U | differ |
| 10.0.2.128 | 0.0.0.0/0: U | 0.0.0.0/0: U | same |
| 10.0.3.0 | 10.0.3.0/24: E34 | 10.0.3.0/24: F4 | differ |
| 10.0.3.255 | 10.0.3.0/24: E34 | 10.0.3.0/24: F4 | differ |
| 10.0.4.0 | 10.0.4.0/22: trap | 10.0.4.0/22: drop | differ |
| 10.0.7.255 | 10.0.4.0/22: trap | 10.0.4.0/22: drop | differ |
| 10.0.8.0 | 0.0.0.0/0: U | 10.0.8.0/24: F4 | differ |
| 10.0.8.255 | 0.0.0.0/0: U | 10.0.8.0/24: F4 | differ |
| 10.0.9.0 | 0.0.0.0/0: U | 0.0.0.0/0: U | same |
| 255.255.255.255 | 0.0.0.0/0: U | 0.0.0.0/0: U | same |

Intervals: 0.0.0.0 to 9.255.255.255 (agree), 10.0.0.0 to 10.0.0.255 (agree), 10.0.1.0 to 10.0.1.255 (range 1),
10.0.2.0 to 10.0.2.127 (range 2), 10.0.2.128 to 10.0.2.255 (agree), 10.0.3.0 to 10.0.3.255 (range 3), 10.0.4.0 to
10.0.7.255 (range 4), 10.0.8.0 to 10.0.8.255 (range 5), 10.0.9.0 to 255.255.255.255 (agree).

Ranges:

1. 10.0.1.0 to 10.0.1.255, prints as 10.0.1.0/24. K is 10.0.1.0/24 (F4), T is 10.0.0.0/23 (F3). T exists, K exists,
   K is longer: rule 3, `/24 missing from the table, the /23 carries it`.
2. 10.0.2.0 to 10.0.2.127, prints as 10.0.2.0/25. K is 10.0.2.0/25 (drop), T is 0.0.0.0/0 (U). The table's default
   covers it, so rule 1 does not apply: rule 3, `/25 missing from the table, the /0 carries it`.
3. 10.0.3.0 to 10.0.3.255, prints as 10.0.3.0/24. Same prefix, both forward. The table set {192.0.2.4 eth4} is a
   strict subset of {192.0.2.3 eth3, 192.0.2.4 eth4}, lacking one hop: rule 5,
   `equal-cost set is missing 1 next hop`.
4. 10.0.4.0 to 10.0.7.255, prints as 10.0.4.0/22. Same prefix, trap against drop, from an unreachable route: rule
   7, `unreachable programmed as drop`.
5. 10.0.8.0 to 10.0.8.255, prints as 10.0.8.0/24. K is 0.0.0.0/0 (U), T is 10.0.8.0/24 (F4), T is longer: rule 4,
   `/24 in the table is not in the kernel`.

The first address where the two sides part is 10.0.1.0, inside range 1, the /24 that never reached the table, so
that range opens the grid. Each of the five ranges covers one input prefix and nothing more.

Prefix differences, by first address then length:

- 10.0.1.0/24 MISSING
- 10.0.2.0/25 MISSING
- 10.0.3.0/24 DIFFERENT (E34 against F4)
- 10.0.4.0/22 DIFFERENT (trap against drop)
- 10.0.8.0/24 EXTRA

0.0.0.0/0 and 10.0.0.0/23 are on both sides with equal answers and are not listed.

Plan:

- ADD and CHANGE: 10.0.2.0/25 is the only /25, so it goes first (step 1, ADD, drop). The two /24s follow by first
  address, 10.0.1.0 before 10.0.3.0 (step 2, ADD 10.0.1.0/24 F4; step 3, CHANGE 10.0.3.0/24 E34). The /22 is last
  (step 4, CHANGE 10.0.4.0/22 trap).
- DELETE: step 5, DELETE 10.0.8.0/24.

Step check of this plan: the old answer of each probe is its table column above, the new answer its kernel column.
Step 1 moves 10.0.2.0 and 10.0.2.127 to drop, step 2 moves 10.0.1.0 and 10.0.1.255 to F4, step 3 moves 10.0.3.0
and 10.0.3.255 to E34, step 4 moves 10.0.4.0 and 10.0.7.255 to trap, and step 5 hands 10.0.8.0 and 10.0.8.255 back
to the default, U. Each move goes from old to new, and every other probe keeps an answer that is old and new at
once, so no probe takes a third path. A second plan after step 5 is empty.

Peak: 0.0.0.0/0, 10.0.0.0/23, 10.0.1.0/24, 10.0.2.0/25, 10.0.3.0/24, 10.0.4.0/22 and 10.0.8.0/24, so 7 (five
entries plus two adds). Capacity 8. It fits: `peak 7 capacity 8`.

Budget: 6 kernel routes and 5 table entries (each at most 8), 5 ranges (at most 5), 5 steps (at most 6), peak 7
within capacity 8.

Print layout, worked out from the fixed layout:

- Address column: the longest range text is 11 characters (all five are prefixes of 11), plus 2, so 13.
- Kernel column: the longest kernel cell is `via 192.0.2.3 eth3, 192.0.2.4 eth4 (/24)`, 40 characters, plus 2, so 42.
- Entry lines are 13 + 42 + the table cell: 79, 94, 79, 65 and 79. The widest is the 10.0.2.0/25 line, whose table
  cell `via 192.0.2.1 eth1, 192.0.2.2 eth2 (/0)` is 39 characters: 13 + 42 + 39 = 94. No line needs the fallback.
- Why lines are 13 + the text: 59, 58, 49, 43 and 50.
- Title line 75, header line 13 + 42 + 14 = 69, plan header (`peak 7 of 8`) 85.
- Step lines are 3 + 2 + 8 + 13 (prefixes of 11 padded by 2) + the answer: 30, 44, 60 and 30. The delete line ends
  at its prefix: 3 + 2 + 8 + 11 = 24.
- Widest grid line: 94 characters. Widest step line: 60 characters (step 3). Both are at most 100.

- Range count: 5
- Step count: 5
- Longest printed prefix: 10.0.1.0/24, 11 characters (all five printed prefixes have 11)
- README block length: 2 + 2 x 5 + 1 + 1 + 5 = 19 lines

## in-sync

Story: the switch table already holds every kernel route with the same answer.

Label: `E34` is `forward via 192.0.2.3 dev eth3 via 192.0.2.4 dev eth4`.

Desired table (five routes, metric 0):

| prefix | kernel route | answer |
|---|---|---|
| 0.0.0.0/0 | unicast | F1 |
| 10.1.0.0/16 | unicast | F2 |
| 10.1.255.0/24 | blackhole | drop |
| 198.51.100.0/24 | unicast, two next hops | E34 |
| 203.0.113.0/24 | unreachable | trap |

Switch table, capacity 8: the same five prefixes with the same five answers.

Probes and lookups (12 probes). Both sides hold the same prefixes with equal answers, so each probe gets the same
match on both sides:

| probe | kernel and table |
|---|---|
| 0.0.0.0 | 0.0.0.0/0: F1 |
| 10.1.0.0 | 10.1.0.0/16: F2 |
| 10.1.255.0 | 10.1.255.0/24: drop |
| 10.1.255.255 | 10.1.255.0/24: drop |
| 10.2.0.0 | 0.0.0.0/0: F1 |
| 198.51.100.0 | 198.51.100.0/24: E34 |
| 198.51.100.255 | 198.51.100.0/24: E34 |
| 198.51.101.0 | 0.0.0.0/0: F1 |
| 203.0.113.0 | 203.0.113.0/24: trap |
| 203.0.113.255 | 203.0.113.0/24: trap |
| 203.0.114.0 | 0.0.0.0/0: F1 |
| 255.255.255.255 | 0.0.0.0/0: F1 |

Ranges: none. Prefix differences: none. Plan: empty.

Peak: the table's own size, 5 (also the number of distinct prefixes). Capacity 8. `peak 5 capacity 8` is the only
line.

## quiet-misroute

Story: the upper /25 of a /24 never reached the table, so its addresses quietly follow the /24.

Desired table: 10.2.0.0/24 F1; 10.2.0.128/25 F2.

Switch table, capacity 4: 10.2.0.0/24 F1.

Probes and lookups:

| probe | kernel | table | answers |
|---|---|---|---|
| 0.0.0.0 | - | - | same (none) |
| 10.2.0.0 | 10.2.0.0/24: F1 | 10.2.0.0/24: F1 | same |
| 10.2.0.128 | 10.2.0.128/25: F2 | 10.2.0.0/24: F1 | differ |
| 10.2.0.255 | 10.2.0.128/25: F2 | 10.2.0.0/24: F1 | differ |
| 10.2.1.0 | - | - | same (none) |

Range: 10.2.0.128 to 10.2.0.255. K is the /25, T the /24: rule 3,
`/25 missing from the table, the /24 carries it`.

Prefix differences: 10.2.0.128/25 MISSING.

Plan: step 1, ADD 10.2.0.128/25 F2.

Peak 2 (10.2.0.0/24 and 10.2.0.128/25), capacity 4: fits.

Contrast: `kernel.txt` lists the /24 before the /25, and the /24 also sorts first. A lookup that takes the first
containing prefix, in either order, gives 10.2.0.0/24: F1 on the kernel side for 10.2.0.128, equal to the table,
so it finds no range at all, where longest match finds one.

## harmless-extra

Story: a leftover /25 in the table forwards its addresses just as the covering /24 does.

Desired table: 10.3.0.0/24 F1.

Switch table, capacity 4: 10.3.0.0/24 F1; 10.3.0.0/25 F1.

Probes and lookups:

| probe | kernel | table | answers |
|---|---|---|---|
| 0.0.0.0 | - | - | same (none) |
| 10.3.0.0 | 10.3.0.0/24: F1 | 10.3.0.0/25: F1 | same |
| 10.3.0.127 | 10.3.0.0/24: F1 | 10.3.0.0/25: F1 | same |
| 10.3.0.128 | 10.3.0.0/24: F1 | 10.3.0.0/24: F1 | same |
| 10.3.0.255 | 10.3.0.0/24: F1 | 10.3.0.0/24: F1 | same |
| 10.3.1.0 | - | - | same (none) |

Ranges: none. In the lower half the table matches a different prefix, but the answers are equal, and a range needs
different answers (MODEL 6.3).

Prefix differences: 10.3.0.0/25 EXTRA.

Plan: step 1, DELETE 10.3.0.0/25.

Peak 2 (no ADD, so the starting table of two entries; also two distinct prefixes), capacity 4: fits.

Contrast: a comparison of traffic alone finds nothing and would plan nothing; the prefix comparison still deletes
the /25.

## lowest-metric

Story: the kernel has a preferred route and a backup for one /16, and the table was given the backup.

Kernel routes for 10.4.0.0/16: line 2, F2 at metric 20; line 3, F1 at metric 100. The lowest metric, 20, is kept,
so the desired table is 10.4.0.0/16 F2. The metrics compare as numbers (as text, "100" would sort before "20"). The
kept route is the earlier line, so a reader that let the later line replace the earlier would also keep the wrong
one.

Switch table, capacity 2: 10.4.0.0/16 F1.

Probes and lookups:

| probe | kernel | table | answers |
|---|---|---|---|
| 0.0.0.0 | - | - | same (none) |
| 10.4.0.0 | 10.4.0.0/16: F2 | 10.4.0.0/16: F1 | differ |
| 10.4.255.255 | 10.4.0.0/16: F2 | 10.4.0.0/16: F1 | differ |
| 10.5.0.0 | - | - | same (none) |

Range: 10.4.0.0 to 10.4.255.255. Same prefix, both forward, {192.0.2.1 eth1} is not a subset of
{192.0.2.2 eth2}: rule 6, `next hops differ`.

Prefix differences: 10.4.0.0/16 DIFFERENT.

Plan: step 1, CHANGE 10.4.0.0/16 F2.

Peak 1, capacity 2: fits.

Contrast: keeping metric 100 gives F1, equal to the table, so there would be no range, no prefix difference and an
empty plan.

## equal-cost-order

Story: both sides agree on two multipath routes but write their next hops in a different sequence.

Labels: `E123` is `forward via 192.0.2.1 dev eth1 via 192.0.2.2 dev eth2 via 192.0.2.3 dev eth3`; `D` is
`forward via 192.0.2.4 dev eth3 via 192.0.2.4 dev eth4`.

Written order:

- 10.5.0.0/16. Kernel order: .3 eth3, .1 eth1, .2 eth2. Table order: .2 eth2, .3 eth3, .1 eth1. As sets both are
  E123.
- 203.0.113.0/24. Kernel order: .4 eth4, .4 eth3. Table order: .4 eth3, .4 eth4. One gateway on two devices is two
  different next hops, and both are on each side. As sets both are D.

Desired table: 10.5.0.0/16 E123; 203.0.113.0/24 D. Switch table, capacity 2: the same two.

Probes and lookups:

| probe | kernel | table | answers |
|---|---|---|---|
| 0.0.0.0 | - | - | same (none) |
| 10.5.0.0 | 10.5.0.0/16: E123 | 10.5.0.0/16: E123 | same |
| 10.5.255.255 | 10.5.0.0/16: E123 | 10.5.0.0/16: E123 | same |
| 10.6.0.0 | - | - | same (none) |
| 203.0.113.0 | 203.0.113.0/24: D | 203.0.113.0/24: D | same |
| 203.0.113.255 | 203.0.113.0/24: D | 203.0.113.0/24: D | same |
| 203.0.114.0 | - | - | same (none) |

Ranges: none. Prefix differences: none. Plan: empty.

Peak: the table's own size, 2. Capacity 2: a peak equal to the capacity fits. `peak 2 capacity 2`.

Contrast: comparing the written lists in order finds both prefixes different. Neither side is written in sorted
order, so sorting only one side would still find them different.

## blackhole-vs-unreachable

Story: a blackhole went into the table as a trap and an unreachable went in as a drop.

Desired table: 10.6.1.0/24 drop (blackhole); 10.6.2.0/24 trap (unreachable).

Switch table, capacity 4: 10.6.1.0/24 trap; 10.6.2.0/24 drop.

Probes and lookups:

| probe | kernel | table | answers |
|---|---|---|---|
| 0.0.0.0 | - | - | same (none) |
| 10.6.1.0 | 10.6.1.0/24: drop | 10.6.1.0/24: trap | differ |
| 10.6.1.255 | 10.6.1.0/24: drop | 10.6.1.0/24: trap | differ |
| 10.6.2.0 | 10.6.2.0/24: trap | 10.6.2.0/24: drop | differ |
| 10.6.2.255 | 10.6.2.0/24: trap | 10.6.2.0/24: drop | differ |
| 10.6.3.0 | - | - | same (none) |

Ranges:

1. 10.6.1.0 to 10.6.1.255. Same prefix, drop against trap, from a blackhole route: rule 7,
   `blackhole programmed as trap`.
2. 10.6.2.0 to 10.6.2.255. Same prefix, trap against drop, from an unreachable route: rule 7,
   `unreachable programmed as drop`.

Prefix differences: 10.6.1.0/24 DIFFERENT; 10.6.2.0/24 DIFFERENT.

Plan: two CHANGEs of length 24, by first address: step 1, CHANGE 10.6.1.0/24 drop; step 2, CHANGE 10.6.2.0/24 trap.

Peak 2, capacity 4: fits.

Contrast: if unreachable were also mapped to drop, 10.6.2.0/24 would be drop on both sides, so the second range and
the second prefix difference would vanish and only one of the two faults would show.

## split-into-halves

Story: the kernel now splits a /24 into its two /25 halves on the same router, and the default leads to a different
router.

Desired table: 0.0.0.0/0 F1; 10.7.0.0/25 F2; 10.7.0.128/25 F2.

Switch table, capacity 4: 0.0.0.0/0 F1; 10.7.0.0/24 F2.

Probes and lookups:

| probe | kernel | table | answers |
|---|---|---|---|
| 0.0.0.0 | 0.0.0.0/0: F1 | 0.0.0.0/0: F1 | same |
| 10.7.0.0 | 10.7.0.0/25: F2 | 10.7.0.0/24: F2 | same |
| 10.7.0.127 | 10.7.0.0/25: F2 | 10.7.0.0/24: F2 | same |
| 10.7.0.128 | 10.7.0.128/25: F2 | 10.7.0.0/24: F2 | same |
| 10.7.0.255 | 10.7.0.128/25: F2 | 10.7.0.0/24: F2 | same |
| 10.7.1.0 | 0.0.0.0/0: F1 | 0.0.0.0/0: F1 | same |
| 255.255.255.255 | 0.0.0.0/0: F1 | 0.0.0.0/0: F1 | same |

Ranges: none (the matched prefixes differ inside 10.7.0.0/24, the answers do not).

Prefix differences, by first address then length: 10.7.0.0/24 EXTRA; 10.7.0.0/25 MISSING; 10.7.0.128/25 MISSING.

Plan: two ADDs of length 25, by first address: step 1, ADD 10.7.0.0/25 F2; step 2, ADD 10.7.0.128/25 F2. Then
step 3, DELETE 10.7.0.0/24.

Peak 4 (0.0.0.0/0, 10.7.0.0/24 and the two /25s), capacity 4: fits, with no room to spare.

Step check of this plan. Every probe has the same old and new answer: F2 inside 10.7.0.0/24, F1 outside.

- After step 1 the table is 0.0.0.0/0, 10.7.0.0/24, 10.7.0.0/25. 10.7.0.0 and 10.7.0.127 match the /25 (F2),
  10.7.0.128 and 10.7.0.255 the /24 (F2), the rest the default (F1).
- After step 2, 10.7.0.128 and 10.7.0.255 match the new /25 (F2).
- After step 3 the table is 0.0.0.0/0 and the two /25s: F2 inside, F1 outside.

No probe takes a third path.

Deletes first: step 1 would be DELETE 10.7.0.0/24, leaving only 0.0.0.0/0. At that step address 10.7.0.0 answers
F1 (`forward via 192.0.2.1 dev eth1`), while its old and its new answer are both F2. Third path at step 1, address
10.7.0.0 (10.7.0.127, 10.7.0.128 and 10.7.0.255 do the same).

## nested-adds

Story: the kernel gained a /8 and a /16 nested in it, on two separate routers, while the table holds only the
default.

Desired table: 0.0.0.0/0 F1; 10.0.0.0/8 F2; 10.8.0.0/16 F3.

Switch table, capacity 4: 0.0.0.0/0 F1.

Probes and lookups:

| probe | kernel | table | answers |
|---|---|---|---|
| 0.0.0.0 | 0.0.0.0/0: F1 | 0.0.0.0/0: F1 | same |
| 10.0.0.0 | 10.0.0.0/8: F2 | 0.0.0.0/0: F1 | differ |
| 10.8.0.0 | 10.8.0.0/16: F3 | 0.0.0.0/0: F1 | differ |
| 10.8.255.255 | 10.8.0.0/16: F3 | 0.0.0.0/0: F1 | differ |
| 10.9.0.0 | 10.0.0.0/8: F2 | 0.0.0.0/0: F1 | differ |
| 10.255.255.255 | 10.0.0.0/8: F2 | 0.0.0.0/0: F1 | differ |
| 11.0.0.0 | 0.0.0.0/0: F1 | 0.0.0.0/0: F1 | same |
| 255.255.255.255 | 0.0.0.0/0: F1 | 0.0.0.0/0: F1 | same |

Intervals: 0.0.0.0 to 9.255.255.255 (agree), 10.0.0.0 to 10.7.255.255, 10.8.0.0 to 10.8.255.255, 10.9.0.0 to
10.255.255.255, 11.0.0.0 to 255.255.255.255 (agree). The kernel match changes at 10.8.0.0 and again at 10.9.0.0, so
the /8's addresses give two ranges, not one.

Ranges:

1. 10.0.0.0 to 10.7.255.255. K /8, T /0: rule 3, `/8 missing from the table, the /0 carries it`. It holds 2^19
   addresses from a /13 boundary, so the grid prints it as 10.0.0.0/13, a prefix in neither input.
2. 10.8.0.0 to 10.8.255.255. K /16, T /0: rule 3, `/16 missing from the table, the /0 carries it`.
3. 10.9.0.0 to 10.255.255.255. K /8, T /0: rule 3, `/8 missing from the table, the /0 carries it`. It holds
   247 x 65536 addresses, not a power of two, so the grid prints `10.9.0.0-10.255.255.255`.

Prefix differences: 10.0.0.0/8 MISSING; 10.8.0.0/16 MISSING.

Plan: longest first, so step 1, ADD 10.8.0.0/16 F3; step 2, ADD 10.0.0.0/8 F2.

Peak 3, capacity 4: fits.

Step check of this plan. Old answers: F1 for every probe. New answers: F2 for 10.0.0.0, 10.9.0.0 and
10.255.255.255; F3 for 10.8.0.0 and 10.8.255.255; F1 for the rest.

- After step 1, 10.8.0.0 and 10.8.255.255 answer F3 (new); 10.0.0.0, 10.9.0.0 and 10.255.255.255 still answer F1
  (old).
- After step 2 every probe has its new answer.

No probe takes a third path.

Adds shortest first: step 1 would be ADD 10.0.0.0/8. At that step address 10.8.0.0 matches the /8 and answers F2
(`forward via 192.0.2.2 dev eth2`), while its old answer is F1 and its new answer F3. Third path at step 1, address
10.8.0.0 (10.8.255.255 does the same).

## table-too-small

Story: a new /24 replaces an old one in a table of two entries, and adding before deleting needs a third.

Desired table: 0.0.0.0/0 F1; 10.9.1.0/24 F2.

Switch table, capacity 2, two entries: 0.0.0.0/0 F1; 10.9.2.0/24 F3.

Probes and lookups:

| probe | kernel | table | answers |
|---|---|---|---|
| 0.0.0.0 | 0.0.0.0/0: F1 | 0.0.0.0/0: F1 | same |
| 10.9.1.0 | 10.9.1.0/24: F2 | 0.0.0.0/0: F1 | differ |
| 10.9.1.255 | 10.9.1.0/24: F2 | 0.0.0.0/0: F1 | differ |
| 10.9.2.0 | 0.0.0.0/0: F1 | 10.9.2.0/24: F3 | differ |
| 10.9.2.255 | 0.0.0.0/0: F1 | 10.9.2.0/24: F3 | differ |
| 10.9.3.0 | 0.0.0.0/0: F1 | 0.0.0.0/0: F1 | same |
| 255.255.255.255 | 0.0.0.0/0: F1 | 0.0.0.0/0: F1 | same |

Ranges:

1. 10.9.1.0 to 10.9.1.255. K /24, T /0: rule 3, `/24 missing from the table, the /0 carries it`.
2. 10.9.2.0 to 10.9.2.255. K /0, T /24: rule 4, `/24 in the table is not in the kernel`.

Prefix differences: 10.9.1.0/24 MISSING; 10.9.2.0/24 EXTRA.

Plan as ordered: ADD 10.9.1.0/24, then DELETE 10.9.2.0/24. After the add the table would hold three entries.

Peak 3 (0.0.0.0/0, 10.9.1.0/24, 10.9.2.0/24), capacity 2. The peak is greater, so the plan is refused:
`refused peak 3 capacity 2`, with no step and no peak line. Deleting first would fit in two entries, but a refused
plan is never reordered.

Contrast: the peak is one more than the capacity, so with capacity 3 the same plan fits (`peak 3 capacity 3`).

## default-only

Story: kernel and table each have just a default route, aimed at two different routers.

`kernel.txt` writes the prefix as `0.0.0.0/0` and `table.txt` writes it as `default`; both are 0.0.0.0/0.

Desired table: 0.0.0.0/0 F1. Switch table, capacity 1: 0.0.0.0/0 F2.

Probes: 0.0.0.0 (both as the fixed probe and as the first address) and 255.255.255.255 (the last address). The /0
ends at 255.255.255.255, so it adds no address after it.

| probe | kernel | table | answers |
|---|---|---|---|
| 0.0.0.0 | 0.0.0.0/0: F1 | 0.0.0.0/0: F2 | differ |
| 255.255.255.255 | 0.0.0.0/0: F1 | 0.0.0.0/0: F2 | differ |

Range: 0.0.0.0 to 255.255.255.255, the whole space, printed as 0.0.0.0/0. Same prefix, both forward, neither set
inside the other: rule 6, `next hops differ`.

Prefix differences: 0.0.0.0/0 DIFFERENT.

Plan: step 1, CHANGE 0.0.0.0/0 F1.

Peak 1, capacity 1: fits.

## host-routes

Story: host routes sit on the first and last address of a /24, and the table lacks the last one.

Desired table: 10.10.0.0/24 F1; 10.10.0.0/32 F2; 10.10.0.255/32 F3.

Switch table, capacity 4: 10.10.0.0/24 F1; 10.10.0.0/32 F2.

Prefix spans: 10.10.0.0/24 runs 10.10.0.0 to 10.10.0.255, after 10.10.1.0. 10.10.0.0/32 is the one address
10.10.0.0, after 10.10.0.1. 10.10.0.255/32 is the one address 10.10.0.255, after 10.10.1.0.

Probes and lookups:

| probe | kernel | table | answers |
|---|---|---|---|
| 0.0.0.0 | - | - | same (none) |
| 10.10.0.0 | 10.10.0.0/32: F2 | 10.10.0.0/32: F2 | same |
| 10.10.0.1 | 10.10.0.0/24: F1 | 10.10.0.0/24: F1 | same |
| 10.10.0.255 | 10.10.0.255/32: F3 | 10.10.0.0/24: F1 | differ |
| 10.10.1.0 | - | - | same (none) |

Intervals: 0.0.0.0 to 10.9.255.255 (none), 10.10.0.0 alone (agree), 10.10.0.1 to 10.10.0.254 (agree), 10.10.0.255
alone (differ), 10.10.1.0 to 255.255.255.255 (none).

Range: 10.10.0.255 to 10.10.0.255, one address, so FIRST and LAST are the same. K /32, T /24: rule 3,
`/32 missing from the table, the /24 carries it`.

Prefix differences: 10.10.0.255/32 MISSING.

Plan: step 1, ADD 10.10.0.255/32 F3.

Peak 3, capacity 4: fits.

## low-and-high

Story: routes in 10.0.0.0/8 and in two documentation blocks differ, so every sorted list mixes low and high
addresses. Both input files list the high blocks first.

Desired table: 10.11.0.0/24 F1; 198.51.100.0/24 F2; 203.0.113.0/24 F3.

Switch table, capacity 6, four entries: 10.11.1.0/25 F4; 198.51.100.0/24 F4; 203.0.113.0/24 F3;
203.0.113.128/25 F4.

Probes and lookups (13 probes):

| probe | kernel | table | answers |
|---|---|---|---|
| 0.0.0.0 | - | - | same (none) |
| 10.11.0.0 | 10.11.0.0/24: F1 | - | differ |
| 10.11.0.255 | 10.11.0.0/24: F1 | - | differ |
| 10.11.1.0 | - | 10.11.1.0/25: F4 | differ |
| 10.11.1.127 | - | 10.11.1.0/25: F4 | differ |
| 10.11.1.128 | - | - | same (none) |
| 198.51.100.0 | 198.51.100.0/24: F2 | 198.51.100.0/24: F4 | differ |
| 198.51.100.255 | 198.51.100.0/24: F2 | 198.51.100.0/24: F4 | differ |
| 198.51.101.0 | - | - | same (none) |
| 203.0.113.0 | 203.0.113.0/24: F3 | 203.0.113.0/24: F3 | same |
| 203.0.113.128 | 203.0.113.0/24: F3 | 203.0.113.128/25: F4 | differ |
| 203.0.113.255 | 203.0.113.0/24: F3 | 203.0.113.128/25: F4 | differ |
| 203.0.114.0 | - | - | same (none) |

Ranges:

1. 10.11.0.0 to 10.11.0.255. No T, kernel answer F1: rule 1, `not in the table`.
2. 10.11.1.0 to 10.11.1.127. T exists, no K: rule 2, `not in the kernel`.
3. 198.51.100.0 to 198.51.100.255. Same prefix, F2 against F4: rule 6, `next hops differ`.
4. 203.0.113.128 to 203.0.113.255. K /24, T /25: rule 4, `/25 in the table is not in the kernel`.

Prefix differences: 10.11.0.0/24 MISSING; 10.11.1.0/25 EXTRA; 198.51.100.0/24 DIFFERENT; 203.0.113.128/25 EXTRA.

Plan:

- ADD and CHANGE are both /24, so first address alone decides: step 1, ADD 10.11.0.0/24 F1; step 2, CHANGE
  198.51.100.0/24 F2.
- The DELETEs are both /25, so first address alone decides again: step 3, DELETE 10.11.1.0/25; step 4, DELETE
  203.0.113.128/25.

Peak 5 (10.11.0.0/24, 10.11.1.0/25, 198.51.100.0/24, 203.0.113.0/24, 203.0.113.128/25), capacity 6: fits.

Contrast: read as signed 32-bit numbers, 198.51.100.0 and 203.0.113.x have the top bit set and are negative, so a
signed sort puts them before every 10.x address. The 10.x lines would then come last among the ranges, among the
prefix lines, in the ADD and CHANGE pair and in the DELETE pair.

## adjacent-runs (extra case)

Added to pin down the run rule of MODEL 6.3: a run ends where a matched prefix changes even when both answers stay
the same.

Story: two neighbouring /24s to one router are missing under a default, and they stay two ranges.

Desired table: 0.0.0.0/0 F1; 10.12.0.0/24 F2; 10.12.1.0/24 F2.

Switch table, capacity 4: 0.0.0.0/0 F1.

Probes and lookups:

| probe | kernel | table | answers |
|---|---|---|---|
| 0.0.0.0 | 0.0.0.0/0: F1 | 0.0.0.0/0: F1 | same |
| 10.12.0.0 | 10.12.0.0/24: F2 | 0.0.0.0/0: F1 | differ |
| 10.12.0.255 | 10.12.0.0/24: F2 | 0.0.0.0/0: F1 | differ |
| 10.12.1.0 | 10.12.1.0/24: F2 | 0.0.0.0/0: F1 | differ |
| 10.12.1.255 | 10.12.1.0/24: F2 | 0.0.0.0/0: F1 | differ |
| 10.12.2.0 | 0.0.0.0/0: F1 | 0.0.0.0/0: F1 | same |
| 255.255.255.255 | 0.0.0.0/0: F1 | 0.0.0.0/0: F1 | same |

Ranges: 10.12.0.0 to 10.12.0.255 and 10.12.1.0 to 10.12.1.255, each with rule 3,
`/24 missing from the table, the /0 carries it`. Both have the answers F2 and F1, but the kernel match changes at
10.12.1.0, so they are two ranges. Joining runs by answer alone would give one range, 10.12.0.0 to 10.12.1.255.

Prefix differences: 10.12.0.0/24 MISSING; 10.12.1.0/24 MISSING.

Plan: two ADDs of length 24, by first address: step 1, ADD 10.12.0.0/24 F2; step 2, ADD 10.12.1.0/24 F2.

Peak 3, capacity 4: fits.

## partial-cover (extra case)

Added for a range that starts inside a prefix and is not itself a prefix, so the grid prints it as `first-last`.

Story: a /22 points at the wrong router in the table, except where a leftover /24 happens to agree with the kernel.

Desired table: 10.13.0.0/22 F3.

Switch table, capacity 4: 10.13.0.0/22 F4; 10.13.0.0/24 F3.

Probes and lookups:

| probe | kernel | table | answers |
|---|---|---|---|
| 0.0.0.0 | - | - | same (none) |
| 10.13.0.0 | 10.13.0.0/22: F3 | 10.13.0.0/24: F3 | same |
| 10.13.0.255 | 10.13.0.0/22: F3 | 10.13.0.0/24: F3 | same |
| 10.13.1.0 | 10.13.0.0/22: F3 | 10.13.0.0/22: F4 | differ |
| 10.13.3.255 | 10.13.0.0/22: F3 | 10.13.0.0/22: F4 | differ |
| 10.13.4.0 | - | - | same (none) |

Range: 10.13.1.0 to 10.13.3.255, 768 addresses, not a power of two, so the grid prints `10.13.1.0-10.13.3.255`.
Same prefix, F3 against F4: rule 6, `next hops differ`.

Prefix differences, by first address then length: 10.13.0.0/22 DIFFERENT; 10.13.0.0/24 EXTRA.

Plan: step 1, CHANGE 10.13.0.0/22 F3; step 2, DELETE 10.13.0.0/24.

Peak 2, capacity 4: fits.

Step check: old answers F3 for 10.13.0.0 and 10.13.0.255, F4 for 10.13.1.0 and 10.13.3.255; new answers F3 for all
four. After step 1 all four answer F3; after step 2 they still do. No third path.

## two-devices (extra case)

Added for one gateway on two devices: two different next hops (FORMAT 2), sorted by device name when the address
is the same (MODEL 3).

Story: one router is reached over two links, and the table kept only the link on eth2.

Labels: `P` is `forward via 192.0.2.5 dev eth1 via 192.0.2.5 dev eth2`; `Q` is `forward via 192.0.2.5 dev eth2`.
The kernel writes eth2 first and eth1 second; the described form puts eth1 first.

Desired table: 10.14.0.0/16 P. Switch table, capacity 2: 10.14.0.0/16 Q.

Probes and lookups:

| probe | kernel | table | answers |
|---|---|---|---|
| 0.0.0.0 | - | - | same (none) |
| 10.14.0.0 | 10.14.0.0/16: P | 10.14.0.0/16: Q | differ |
| 10.14.255.255 | 10.14.0.0/16: P | 10.14.0.0/16: Q | differ |
| 10.15.0.0 | - | - | same (none) |

Range: 10.14.0.0 to 10.14.255.255. Same prefix, both forward, {192.0.2.5 eth2} is a strict subset of
{192.0.2.5 eth1, 192.0.2.5 eth2}, lacking one hop: rule 5, `equal-cost set is missing 1 next hop`.

Prefix differences: 10.14.0.0/16 DIFFERENT.

Plan: step 1, CHANGE 10.14.0.0/16 P.

Peak 1, capacity 2: fits.

A comparison of gateway addresses alone would see {192.0.2.5} on both sides and report nothing.

## Where each why rule is reached

| rule | text | case | range |
|---|---|---|---|
| 1 | `not in the table` | low-and-high | 10.11.0.0 to 10.11.0.255 |
| 2 | `not in the kernel` | low-and-high | 10.11.1.0 to 10.11.1.127 |
| 3 | `/25 missing from the table, the /24 carries it` | quiet-misroute | 10.2.0.128 to 10.2.0.255 |
| 4 | `/24 in the table is not in the kernel` | two-uplinks | 10.0.8.0 to 10.0.8.255 |
| 5 | `equal-cost set is missing 1 next hop` | two-uplinks | 10.0.3.0 to 10.0.3.255 |
| 6 | `next hops differ` | lowest-metric | 10.4.0.0 to 10.4.255.255 |
| 7 | `blackhole programmed as trap` | blackhole-vs-unreachable | 10.6.1.0 to 10.6.1.255 |
| 7 | `unreachable programmed as drop` | blackhole-vs-unreachable | 10.6.2.0 to 10.6.2.255 |

Other places each rule appears:

- Rule 3: two-uplinks 10.0.1.0 to 10.0.1.255 (`/24`, `/23`) and 10.0.2.0 to 10.0.2.127 (`/25`, `/0`); all three
  nested-adds ranges; table-too-small 10.9.1.0 to 10.9.1.255; host-routes 10.10.0.255; both adjacent-runs ranges.
- Rule 4: table-too-small 10.9.2.0 to 10.9.2.255; low-and-high 203.0.113.128 to 203.0.113.255.
- Rule 5: two-devices 10.14.0.0 to 10.14.255.255.
- Rule 6: default-only 0.0.0.0 to 255.255.255.255; low-and-high 198.51.100.0 to 198.51.100.255; partial-cover
  10.13.1.0 to 10.13.3.255.
- Rule 7: two-uplinks 10.0.4.0 to 10.0.7.255.

The plural form of rule 5 (`missing <n> next hops`, n of 2 or more) is not reached: outside equal-cost-order no set
has more than two next hops, and a forward set is never empty, so a strict subset always lacks exactly one.

## Readings taken

1. `default` in `table.txt`. FORMAT section 1 defines PREFIX to include the word `default`, and section 3 builds
   every entry from PREFIX and names `default` among its duplicate checks. Read as accepted in the table as well as
   in the kernel file, always meaning 0.0.0.0/0. Only default-only writes it in a table; every other table writes
   `0.0.0.0/0`.
2. Peak with no ADD (harmless-extra) and with an empty plan (in-sync, equal-cost-order). Read as the starting table
   size. In each of these cases that equals the number of distinct prefixes in either table, so no expected line
   depends on the choice.
3. The first-match lookup in the quiet-misroute contrast. The documents do not say which order such a lookup would
   walk. The case lists the /24 before the /25 in `kernel.txt`, and the /24 also sorts first, so file order and
   sorted order give the same first match.
4. The demo case's prefix area. Its prefixes stay inside 10.0.0.0/16, and the default route 0.0.0.0/0 is read as
   allowed beside them, since a table holding a default route is expected there. The default prints only as `(/0)`
   in a cell, never as a range or a step.
5. Width counting for the demo grid. A grid line is read as any line from the title to the last why line; a printed
   prefix as a range written in the address column or a prefix in a step line (cells print only `(/n)`). The kind in
   a step line is read as a field of 8 characters including the word itself, and a delete line ends at its prefix.
6. No other point needed a choice: lowest metric, longest match, set comparison, the run rule, the why order, the
   plan order with its tie rule, peak against capacity, and the line order of `expected.txt` are each stated once
   in the model documents and were applied as written.
