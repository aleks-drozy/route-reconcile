# Route Reconcile: assumptions

Every choice the model makes, with its label. A label is one of two:

- "Model choice, not stated in any cited source": the repo's own choice.
- "From <source and section>, applied as stated": taken from a cited source.

An entry that mixes both carries one label per part. The sources are listed in `MODEL.md`, all read on 2026-11-24
from copies saved that day and cited by option name or section number only. When a gap or an ambiguity is found, an
entry is added or clarified here and the change is logged in `DECISIONS.md`.

## 1. The invented table

**Model choice, not stated in any cited source.** The switch table's file format, its three actions (`forward`,
`drop`, `trap`) and its single capacity number are invented for this repo. They describe no vendor's hardware or
software.

## 2. Route types and their table actions

- **From ip-route(8), route types `unicast`, `blackhole`, `unreachable` and `prohibit`, applied as stated:** what
  each type does in the kernel. A unicast route sends packets along its next hops; blackhole discards them and sends
  nothing back; unreachable discards them and sends an ICMP host unreachable message; prohibit discards them and
  sends an ICMP administratively prohibited message.
- **Model choice, not stated in any cited source:** the table action for each type. Unicast maps to `forward`,
  blackhole to `drop`, and unreachable to `trap`, where the switch hands the packet to the CPU and the kernel's own
  route sends the ICMP message. Prohibit, once it is written by hand, also maps to `trap`, and until then is refused.
  So the table alone cannot tell unreachable from prohibit; in this model the kernel chooses the ICMP message.

## 3. Next hops and equal-cost sets

- **Model choice, not stated in any cited source:** a next hop is the pair (gateway address, device name), and two
  next hops are equal only when both parts are. An equal-cost set is compared as a set: order is ignored and a
  duplicate is refused. Weights are not modelled, although ip-route(8) has a `weight` option.

## 4. The lowest metric per prefix

- **From ip-route(8), option `metric` (also spelled `preference`), and RFC 1812 section 5.2.4.3, rule 4 (Best
  Metric), applied as stated, per prefix and with every route in one routing domain:** of the kernel routes for
  one prefix, the one with the lowest metric is the one to program. A lower metric is better.
- **Model choice, not stated in any cited source:** two kernel routes with the same prefix and the same metric are
  refused as input, whatever their types, and a route written without a metric has metric 0.

## 5. Lookup

- **From RFC 1812 section 5.2.4.3, applied as stated:** a lookup applies rule 1 (Basic Match) and then rule 2
  (Longest Match). Rule 3 (Weak TOS) is optional there and is not modelled. Rule 4 (Best Metric) is applied through
  entry 4. RFC 4632 section 5.1, item 1, states the same longest-match basis.
- **Model choice, not stated in any cited source:** rule 5 (Vendor Policy) is not modelled; the tie it would settle
  is refused by entry 4. When no prefix matches, the answer is `none`. RFC 1812 has such a packet discarded as
  unreachable; the model reports `none` and models no ICMP reply.

## 6. Equal answers

**Model choice, not stated in any cited source.** Two answers are equal when they are the same action and, for
`forward`, the same set of next hops. A `forward` answer is the whole set; no hashing or load splitting is modelled.

## 7. One entry at a time

**Model choice, not stated in any cited source.** The switch table applies one entry at a time, and each single
change is atomic: a lookup sees the table either before or after it. Entry moves inside real hardware are not
modelled.

## 8. Plan order and tie rule

**Model choice, not stated in any cited source.** This order is fixed before any expected result is written:

1. All `ADD` and `CHANGE` operations together, longest prefix first. Operations whose prefixes have the same length
   go in order of first address, compared as unsigned values.
2. Then all `DELETE` operations, shortest prefix first. Operations whose prefixes have the same length go in order
   of first address, compared as unsigned values.

Steps are numbered from 1. Two prefixes of the same length never overlap, so the tie rule changes only the printed
order, never where any address goes. `MODEL.md` section 7.5 gives the argument that, in this model, no address
takes a third path at any step under this order. The order is the repo's own and is attributed to no RFC and no
vendor.

## 9. Peak use and refusal

**Model choice, not stated in any cited source.** Peak table use is the number of entries after the last `ADD` and
before the first `DELETE`, which is the number of distinct prefixes in either table. A plan whose peak is greater
than the capacity is refused with both numbers; a peak equal to the capacity fits. A refused plan is never
reordered to fit and no entry is left out. Only planning compares peak use with capacity; applying operations never
checks it. A case with an empty plan still has a peak: the table's own size.

## 10. The probe set

**Model choice, not stated in any cited source.** The probe set is `0.0.0.0`, plus, for every prefix in either
table, its first address, its last address and the address after its last, left out when the last address is
`255.255.255.255`. `MODEL.md` section 6.2 gives the argument that the probes stand for every address, at every
step of a plan.

## 11. Disagreement ranges

**Model choice, not stated in any cited source.** A disagreement range is a maximal run of consecutive addresses
with the same kernel match and the same table match (matched prefix and answer on each side) whose two answers
differ. A run also splits where either matched prefix changes, even when both answers stay the same, so each range
has one match per side and one why text. Ranges are listed by first address. The printed grid writes a range as a
prefix when its addresses are those of one prefix, whether or not that prefix is in either input, and otherwise as
`first-last`. `expected.txt` always writes its first and last address.

## 12. Scope

**Model choice, not stated in any cited source.** IPv4 only, and one routing table, the main table. Local,
broadcast, multicast, throw, nat and connected routes are refused as input.

## 13. Input syntax details

**Model choice, not stated in any cited source.** Numbers are decimal digits with no sign and no leading zero.
A prefix needs its `/n`; `default` is accepted as an input spelling of `0.0.0.0/0`, and output always writes
`0.0.0.0/0`. The word `unicast` is not written. Comment lines start with `#` in their first character; blank lines
are empty or hold only spaces; tokens are separated by single spaces; a line may end with LF or CR LF. The size
limits are 1,048,576 bytes per file and 400 characters per line, not counting the line ending.

## 14. Where a refusal is reported

**Model choice, not stated in any cited source.** A same-prefix, same-metric pair is reported on the later route's
line and names the earlier line. A table with more entries than its capacity is reported on the first entry line
past the capacity. A missing capacity line is reported on the first line that is not a comment or blank. A refusal
about the whole file has line 0.

When a file breaks more than one rule, only the first fault found is reported, in this order: the whole-file checks
(a symbolic link; a path that does not exist or is not a regular file; over 1 MB; a file that cannot be read); then
the character, length and spacing rules of each line, from the top; then a file with no line that is not a comment
or blank; then the words of each line, from the top. On one line its own words come first, then a repeated prefix
(the table) or a same-prefix, same-metric pair (the kernel), then the capacity (the table).

## 15. Sort order of next hops

**Model choice, not stated in any cited source.** Next hops are sorted by gateway address, as unsigned values, and
then by device name, character by character in ASCII order. Every printed list of addresses, prefixes and ranges is
in unsigned order.

## 16. Addresses used in the committed cases

- **From RFC 5737 and the IANA IPv4 special-purpose address registry, applied as stated:** 192.0.2.0/24,
  198.51.100.0/24 and 203.0.113.0/24 are reserved for documentation, and 10.0.0.0/8 is Private-Use (RFC 1918).
- **Model choice, not stated in any cited source:** the committed cases use addresses only from these blocks and the
  default route.
