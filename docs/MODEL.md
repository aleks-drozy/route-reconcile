# Route Reconcile: the model

Route Reconcile: a model of Linux kernel routes against an invented switch table.

This file says what the model does and why. `FORMAT.md` gives the three file formats and how a refusal is
reported. `ASSUMPTIONS.md` lists every choice the model makes, each labelled either as the model's own choice or as
taken from a cited source.

The switch side is an invented table model. Its file format, its three actions and its capacity rule belong to this
repo and describe no vendor's hardware or software. The tool reads its own documented text format, modelled on the
words `ip route` uses. It does not read real `ip route` output, netlink or any switch.

## Sources

Each was read on 2026-11-24 from a copy saved that day. They are cited by option name or section number only. No
text from any of them is copied into this repo.

- ip-route(8), the iproute2 manual page for `ip route` (GPL-2.0, not copied): the route types `unicast`,
  `blackhole`, `unreachable`, `prohibit` and `local`, and the options `metric` (also spelled `preference`),
  `nexthop`, `weight` and `table`.
- RFC 1812, Requirements for IP Version 4 Routers, section 5.2.4.3 (Next Hop Address): its five pruning rules.
- RFC 4632, Classless Inter-domain Routing, section 5.1, item 1: forwarding follows the longest matching prefix.
- RFC 5737: the three IPv4 blocks reserved for documentation, 192.0.2.0/24, 198.51.100.0/24 and 203.0.113.0/24.
- The IANA IPv4 special-purpose address registry: 10.0.0.0/8 is listed as Private-Use (RFC 1918).

## 1. Addresses and prefixes

- IPv4 only. An address is a whole number from 0 (`0.0.0.0`) to 4294967295 (`255.255.255.255`), held and compared
  as an unsigned value. So `10.0.0.0` sorts before `128.0.0.0`, and `128.0.0.0` before `198.51.100.0` and
  `203.0.113.0`, in every sorted list the tool writes.
- A prefix is a first address and a length from 0 to 32, with its host bits clear: every bit after the first
  `length` bits of the first address is zero. It covers every address from its first address to its last address,
  which is the first address plus 2^(32 - length), minus 1.
- A prefix contains an address when the address lies between the prefix's first and last addresses. That is the
  same as the address and the prefix agreeing on their first `length` bits.
- The address after a prefix is its last address plus 1. A prefix that ends at `255.255.255.255`, such as
  `0.0.0.0/0` or `255.255.255.255/32`, has no address after it.
- Prefixes sort by first address, then by length, shorter first: `10.0.0.0/8`, `10.0.0.0/16`, `10.1.0.0/16`,
  `198.51.100.0/24`.
- Two different prefixes of the same length never overlap.
- Output always writes a prefix as `a.b.c.d/n`. The input word `default` is read as `0.0.0.0/0`, and it is written
  out as `0.0.0.0/0`.

## 2. Kernel route types and table actions

The kernel side is a list of routes in the main table. The table side is an invented forwarding table with three
actions: `forward` to a set of next hops, `drop` and `trap`.

| Kernel route type | Table action | Source or status |
|---|---|---|
| `unicast`, with one next hop or an equal-cost set | `forward` to that next-hop set | ip-route(8), route type `unicast` and option `nexthop` |
| `blackhole` | `drop` | ip-route(8), route type `blackhole`: the kernel discards the packet and sends nothing back |
| `unreachable` | `trap`: the switch hands the packet to the CPU, where the kernel's own route answers with an ICMP host unreachable message | ip-route(8), route type `unreachable`, says the kernel discards the packet and sends that ICMP message. Mapping it to `trap` is the model's own choice. |
| `prohibit` | `trap`, once written | Left for Alex to write by hand. Until then the reader refuses it. |
| `local`, `broadcast`, `multicast`, `throw`, `nat`, and any route with only `dev` (a connected route) | refused as input | Out of scope. ip-route(8), option `table`, puts local, broadcast and nat routes in the local table by default, and its description of route tables says the kernel maintains that table itself. A listing of the main table does not show it. |

A next hop is the pair (gateway address, device name). Two next hops are equal only when both parts are equal. An
equal-cost set is compared as a set: the order it is written in does not matter, and a duplicate next hop is
refused. Weights are not modelled, although ip-route(8) has a `weight` option for each `nexthop`.

## 3. Answers

An answer is what a lookup returns. There are four:

- `forward`, with a set of one or more next hops;
- `drop`;
- `trap`;
- `none`, when no prefix matches the address.

Two answers are equal when they are the same action and, for `forward`, the same set of next hops.

A match is the matched prefix, or no prefix at all, together with the answer it gives. When no prefix matches, the
answer is `none`.

Each answer has two written forms. In both, the next hops of a `forward` answer are sorted by gateway address
(unsigned order) and then by device name (character by character, in ASCII order).

| Answer | Described form (`expected.txt`, per-prefix list) | Shown form (printed grid and plan) |
|---|---|---|
| `forward` | `forward via A dev D`, then ` via A dev D` for each further next hop | `via A D`, then `, A D` for each further next hop |
| `drop` | `drop` | `drop` |
| `trap` | `trap` | `trap` |
| `none` | `none` | `no route` |

So a two-hop set is described as `forward via 192.0.2.1 dev eth1 via 192.0.2.2 dev eth2` and shown as
`via 192.0.2.1 eth1, 192.0.2.2 eth2`.

## 4. The desired table: one answer per kernel prefix

Before any lookup, the kernel's routes are reduced to one answer per prefix, the desired table:

1. For each prefix, of all kernel routes for that prefix, only the one with the lowest metric is kept. A route
   written without a metric has metric 0.
2. Its type is mapped to an answer as in section 2: `unicast` to `forward` with its next-hop set, `blackhole` to
   `drop`, `unreachable` to `trap`.

Two kernel routes with the same prefix and the same metric are refused by the reader, whatever their types
(`FORMAT.md`), so step 1 never meets a tie. The desired table has no capacity; only the switch table has one.

## 5. Lookup, and how the model uses RFC 1812

RFC 1812 section 5.2.4.3 lists five pruning rules a router applies to its candidate routes to choose a next hop:
(1) Basic Match, (2) Longest Match, (3) Weak TOS, (4) Best Metric and (5) Vendor Policy. The rules are applied in
that order. Every rule except rule 3 is mandatory for a router there; rule 3 is optional, because a router only
should, not must, consider the type of service. If no candidate is left, the RFC has the packet discarded as
unreachable. RFC 4632 section 5.1, item 1, states the same longest-match basis for forwarding.

How the model uses each rule:

- **Rules 1 and 2.** A lookup applies rule 1 (Basic Match: keep the prefixes that contain the address), then rule 2
  (Longest Match: of those, keep the longest). On either side, the matched prefix is the longest prefix that
  contains the address.
- **Rule 4.** Best Metric is applied once per prefix, before any lookup: of the kernel routes for one prefix, only
  the lowest metric is kept (section 4). After rule 2, every remaining candidate has the same prefix, so this is the
  same as applying rule 4 at that point. The model treats every route as one routing domain and reads a lower metric
  as better, as ip-route(8) says for `metric`.
- **Rule 3.** Weak TOS is optional in RFC 1812 and is not modelled.
- **Rule 5.** Vendor Policy is not modelled. A tie it would have to settle, the same prefix at the same metric, is
  refused as input instead.
- **No match.** When no prefix contains the address, the answer is `none`. RFC 1812 has such a packet discarded as
  unreachable; the model reports `none` and models no ICMP reply.
- **Equal-cost sets.** A `forward` answer is the whole next-hop set. No hashing or load splitting is modelled.

The desired table and the switch table are looked up the same way.

## 6. Two comparisons: prefixes and traffic

The prefix comparison and the traffic comparison answer different questions. An extra table entry can send no
traffic differently, for example a /25 with the same answer as the /24 that covers it. One missing /25 can send 128
addresses down the wrong path. The tool reports both: the prefix differences drive the plan, and the traffic ranges
drive the grid.

### 6.1 Prefix differences

Every prefix in the desired table or in the switch table is compared:

- `MISSING`: the prefix is in the desired table only.
- `EXTRA`: the prefix is in the switch table only.
- `DIFFERENT`: the prefix is in both, with different answers.

A prefix in both with equal answers is not listed. The list is sorted by first address, then by length.

### 6.2 The probe set, and why it reaches every address

The probe set is `0.0.0.0`, plus, for every prefix in either table, its first address, its last address and the
address after its last. A prefix that ends at `255.255.255.255` contributes no address after it.

Why looking up the probes looks up every address:

1. Take the first addresses and the after-last addresses of every prefix in both tables, add `0.0.0.0`, and sort
   them. Consecutive points split the whole address space into intervals.
2. No prefix starts or ends strictly inside an interval. So every address in one interval is contained in the same
   prefixes, on both sides, and gets the same matched prefix and the same answer on each side.
3. Each interval starts at one of the probe points. So looking up the probe points looks up one address of every
   interval, and therefore stands for every address.
4. Every table that appears while a plan is applied holds only prefixes from the two inputs, so the same intervals
   hold at every step of the plan.

The last-address probes are not needed for this argument. They let a test confirm that every probe inside one
interval returns the same pair of answers.

### 6.3 Disagreement ranges

A disagreement range is a maximal run of consecutive addresses that all have the same kernel match and the same
table match (the same matched prefix, or none, and the same answer on each side), and whose kernel answer and table
answer differ.

- A run also ends where either side's matched prefix changes, even when both answers stay the same. So each range
  has one match on each side and one why text.
- Ranges are listed by first address.
- In the printed grid, a range whose addresses are those of one prefix (its size is a power of two and its first
  address has the host bits of that size clear) is written as that prefix, whether or not that prefix is in either
  input. Any other range is written as `first-last`, for example `10.0.0.128-10.0.1.255`.
- In `expected.txt` a range is always written as its first and last address (`FORMAT.md`).

### 6.4 The why text of a range

Each range gets one line of why text. The kernel's matched prefix is K and the table's is T. The first rule that
applies, in this order, gives the text:

1. There is no T, and the kernel answer is not `none`: `not in the table`.
2. There is no K: `not in the kernel`.
3. K is longer than T: `/<length of K> missing from the table, the /<length of T> carries it`. This is the quiet
   misroute: the more specific route never reached the table, and its traffic follows a shorter prefix.
4. T is longer than K: `/<length of T> in the table is not in the kernel`.
5. K and T are the same prefix, both answers are `forward`, and the table's next-hop set is a strict subset of the
   kernel's: `equal-cost set is missing <n> next hop` when n is 1, `equal-cost set is missing <n> next hops`
   otherwise, where n is the number of kernel next hops the table lacks.
6. K and T are the same prefix and both answers are `forward`, in any other way: `next hops differ`.
7. K and T are the same prefix and the actions differ: `<kernel word> programmed as <table action>`. The kernel
   word is the type of the kernel route the answer came from: `unicast` for `forward`, `blackhole` for `drop`,
   `unreachable` for `trap`. The table action is `forward`, `drop` or `trap`. For example `unreachable programmed
   as drop` or `unicast programmed as trap`.

Rule 1 applies only when the table has no matching prefix at all. When the table holds a covering prefix, such as a
default route, a kernel prefix missing from the table gets rule 3. If there is no K and no T, both answers are
`none` and there is no range. Every address of one range has the same matched prefixes on both sides (6.3), so each
range has exactly one why text.

## 7. The plan

### 7.1 Operations

Each prefix difference becomes one operation:

- `ADD` for a `MISSING` prefix, with the kernel's answer.
- `CHANGE` for a `DIFFERENT` prefix, with the kernel's answer (the table's previous answer is kept with it).
- `DELETE` for an `EXTRA` prefix.

### 7.2 Order

The order is the repo's own design, attributed to no RFC and no vendor:

1. All `ADD` and `CHANGE` operations together, longest prefix first. Operations whose prefixes have the same length
   are ordered by first address, in unsigned order.
2. Then all `DELETE` operations, shortest prefix first. Operations whose prefixes have the same length are ordered
   by first address, in unsigned order.

Steps are numbered from 1. Two prefixes of the same length never overlap, so the tie rule changes only the printed
order, never where any address goes.

### 7.3 Apply, peak use and refusal

The model assumes the switch table applies one entry at a time, and that each single change is atomic: a lookup
sees the table either before or after it. Real hardware may move entries; that is not modelled.

- Applying `ADD` puts the prefix with its answer into the table, `CHANGE` replaces the prefix's answer, and
  `DELETE` removes the prefix. The table keeps its capacity.
- Peak table use is the number of entries after the last `ADD` and before the first `DELETE`. That is the number of
  distinct prefixes in either table. A case with an empty plan still has a peak: the table's own size.
- When the peak is greater than the table's capacity, the plan is refused, with both numbers. A peak equal to the
  capacity fits. A refused plan is never reordered to fit, and no entry is quietly left out.
- Planning is the only place that compares peak use with capacity. Applying operations never checks capacity, so
  any order of operations can be applied the same way for comparison.

### 7.4 The step check

For every probe address, the old answer is its answer in the starting switch table, and the new answer is its
answer in the desired table. After every step of a plan, every probe is looked up in the table as it stands. If a
probe's answer then is neither its old answer nor its new answer, the address has taken a third path at that step,
and the check reports the step, the address and the three answers. By 6.2 the probes stand for every address at
every step.

The steps' own prefixes join the probe set, so a step on a prefix from neither table is checked too, at that
prefix's own first, last and after-last addresses. A step changes the match only of addresses inside its own prefix,
so after each step the check looks up again only the probes inside that prefix, and every other probe keeps the
answer it had after the step before. A probe on a third path is reported after every step until its answer is its
old or its new one again.

### 7.5 Why no address takes a third path

This is an argument for this model, not a claim about hardware. Take any address `a`, its old answer (from the
starting table) and its new answer (from the desired table). Suppose that at some step the longest prefix in the
table that contains `a` is `L`.

While adds and changes run, every old prefix is still present.

- If `L` was added, every longer new prefix containing `a` was added before it (longest first). So `L` is the
  longest new prefix containing `a`, its answer is the new one, and `a` gets its new answer.
- If `L` is an old prefix, it is the longest old prefix containing `a`. If it has not been changed yet, `a` gets
  its old answer. If it has been changed, every longer new prefix was added before it, so `L` is also the longest
  new prefix containing `a`, and `a` gets its new answer.

While deletes run, every new prefix is present with its new answer.

- If `L` is a new prefix, it is the longest new prefix containing `a`, so `a` gets its new answer.
- If `L` is still waiting to be deleted, every longer old prefix that will be deleted is still present (shortest
  first), and every longer prefix that is in both tables is present. So `L` is the longest old prefix containing
  `a`, and `a` gets its old answer.

So at every step every address has its old answer or its new answer.

### 7.6 Two orders this rules out

- **Deletes first** fails when a /24 is replaced by two /25s with the same next hop, under a default route to
  another router. Once the /24 is deleted, its addresses follow the default route, which is neither their old path
  nor their new one.
- **Adds shortest first** fails when a new /8 and a new /16 inside it, each to a different router, are added under
  a default route. Once the /8 is added and before the /16 is, an address in the /16 goes to the /8's router.

### 7.7 After the plan

Applying the whole plan adds every `MISSING` prefix, changes every `DIFFERENT` prefix to the kernel's answer and
removes every `EXTRA` prefix. The switch table then holds the desired table's prefixes with the desired answers, so
there is no prefix difference and no disagreement range, and planning again gives an empty plan.
