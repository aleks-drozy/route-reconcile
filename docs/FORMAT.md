# Route Reconcile: file formats

The tool reads two input files per case, `kernel.txt` and `table.txt`, and its tests read a third, `expected.txt`.
All three are this repo's own text formats. The kernel format is modelled on the words `ip route` uses, but it is
not `ip route` output: the tool does not read real `ip route` output, netlink or any switch. The table format is
invented. `MODEL.md` says what the contents mean.

## 1. Rules for all three files

- UTF-8, with ASCII content only. Every character of a line is a printable ASCII character, from the space (32) to
  the tilde (126). A tab or any other control character is refused.
- One item per line. A line ends with LF or with CR LF.
- A line whose first character is `#` is a comment and is ignored. A `#` anywhere else is not a comment.
- A blank line, empty or holding only spaces, is ignored.
- Every other line is a list of tokens separated by single spaces, with no space at the start or the end. Two spaces
  in a row are refused.
- Line numbers count every line of the file from 1, comments and blank lines included.
- The readers refuse a file larger than 1 MB (1,048,576 bytes) and a line longer than 400 characters, not counting
  the line ending.
- `kernel.txt` and `table.txt` must each be a regular file and not a symbolic link. The readers check the file
  itself with `LinkOption.NOFOLLOW_LINKS` and refuse a link there. Links and junctions in the folder path above the
  file are followed, so a case folder that is itself a link or a junction is read.
- These checks are made before the file is opened. A file replaced by a named pipe between the checks and the open
  (possible on Linux or macOS, by someone who can write into the case folder during the run) makes the read wait.
- A file that starts with a UTF-8 byte-order mark is refused: the mark is character code 65279 at column 1 of line
  1, which is not printable ASCII. Save the file without one. Windows PowerShell 5.1 writes the mark when
  `Set-Content` or `Out-File` is given `-Encoding utf8`.

### Tokens

- **Number:** decimal digits only, with no sign and no leading zero (a single `0` is allowed).
- **ADDRESS:** an IPv4 address `a.b.c.d`, four numbers from 0 to 255 separated by dots, such as `192.0.2.1`. An
  IPv6 address is refused.
- **PREFIX:** `a.b.c.d/n`, an ADDRESS and a length n from 0 to 32, or the word `default`, meaning `0.0.0.0/0`. The
  host bits must be clear (`MODEL.md` section 1). A prefix with host bits set is refused, and the message names the
  nearest valid prefix: the same length with the host bits cleared, so `192.0.2.1/24` names `192.0.2.0/24`. A
  missing or bad length, such as `192.0.2.0`, `192.0.2.0/33` or `192.0.2.0/`, is refused.
- **NAME:** a device name, 1 to 15 characters, each a letter, a digit, `.`, `-` or `_`. The limit is this format's
  own.

## 2. Kernel route file, `kernel.txt`

In a committed case, the first line is a comment of the form `# story: <one plain line>`.

Each route line takes one of three shapes. Square brackets mark an optional part; the brackets are not written.

```
[blackhole|unreachable] PREFIX [metric N]
PREFIX via ADDRESS dev NAME [metric N]
PREFIX nexthop via ADDRESS dev NAME nexthop via ADDRESS dev NAME [nexthop via ADDRESS dev NAME ...] [metric N]
```

- A line with no type word is a `unicast` route. The word `unicast` itself is not written.
- A unicast route has either exactly one `via ADDRESS dev NAME`, or two or more `nexthop via ADDRESS dev NAME`
  clauses, all on one line. `ip route` prints the next hops of a multipath route on separate lines; this format does
  not.
- `blackhole` and `unreachable` routes take no next hop.
- The words come in the order shown. `metric N`, if present, is written once, at the end of the line. N is from 0
  to 4294967295. A route without `metric` has metric 0, this format's own default.
- Within one route, two next hops with the same address and the same device are a duplicate and are refused. Two
  next hops with the same address on different devices are different next hops.

Everything else is refused. That includes:

- a prefix with host bits set, a bad length, or an IPv6 address;
- the route types `local`, `broadcast`, `multicast`, `throw`, `nat` and `prohibit` (`prohibit` is left to be
  written by hand, `MODEL.md` section 2);
- a route with `dev` but no `via` (a connected route);
- the words `proto`, `scope`, `src`, `table` and `weight`, and any other unknown word;
- a unicast route with a single `nexthop` clause, or with no next hop;
- a duplicate next hop within one route;
- two routes with the same prefix and the same metric, whatever their types. The refusal is reported on the line
  of the later route, and its message names the line of the earlier one. Only the kernel reader makes this check.
- a file with no route line at all.

Two routes with the same prefix and different metrics are accepted; `MODEL.md` section 4 keeps the lowest metric.

## 3. Forwarding table file, `table.txt`

```
capacity N
PREFIX forward via ADDRESS dev NAME [via ADDRESS dev NAME ...]
PREFIX drop
PREFIX trap
```

- The first line that is not a comment or blank is `capacity N`, with N from 1 to 100000.
- Each later line is one entry: a prefix and its action. `forward` takes one or more `via ADDRESS dev NAME`
  clauses, in any order.
- A table with a capacity line and no entries is accepted: it is an empty table.

Refused:

- a missing capacity line, reported on the first line that is not a comment or blank; a second `capacity` line;
- a duplicate prefix (`default` and `0.0.0.0/0` are the same prefix);
- more entries than the capacity, reported on the first entry line past the capacity;
- `forward` with no next hop, or with a duplicate next hop;
- an unknown action or any unknown word;
- a prefix with host bits set, a bad length, or an IPv6 address;
- a file with no line that is not a comment or blank.

## 4. How a refusal is reported

- A refusal names the file (`kernel.txt` or `table.txt`, its name inside the case folder) and the line number.
- A refusal about the whole file has line 0: a file over 1 MB, a path that is not a regular file, a symbolic link,
  a file with no line that is not a comment or blank, a path that does not exist, or a file that cannot be read.
- A file can break more than one rule. Only the first fault found is reported, in the order `ASSUMPTIONS.md` entry
  14 gives.
- The command line prints `<case folder as given, with forward slashes>/<file> line <n>: <message>`, or
  `<case folder>/<file>: <message>` when the line is 0, and exits with code 2.
- `kernel.txt` is read before `table.txt`, and the first refusal ends the run.

## 5. Case folders

A committed case is a folder `cases/<name>/` holding `kernel.txt`, `table.txt` and `expected.txt`. Case names use
lower-case letters, digits and hyphens. `cases/NOTES.md` holds the working for every expected line. An AI agent,
given only the model documents, the saved sources and a brief, and no code, wrote `cases/` and `cases/NOTES.md` in a
folder of its own (`DECISIONS.md` O1 and O2).

## 6. Expected results, `expected.txt`

Written only by the separate oracle step, from the model documents, never by the code. Its lines:

```
range FIRST LAST kernel ANSWER table ANSWER
prefix PREFIX MISSING|EXTRA|DIFFERENT
step N ADD|CHANGE|DELETE PREFIX [ANSWER]
peak P capacity C
refused peak P capacity C
```

- `range`: one line per disagreement range (`MODEL.md` 6.3). FIRST and LAST are its first and last addresses as
  `a.b.c.d`, even when the range is one prefix. Then the kernel's answer and the table's answer.
- ANSWER is the described form of `MODEL.md` section 3: `forward via A dev D [via A dev D ...]`, with next hops
  sorted by address and then device, or `drop`, `trap` or `none`.
- `prefix`: one line per prefix difference (`MODEL.md` 6.1), with its kind.
- `step`: one line per plan step (`MODEL.md` section 7), numbered from 1. `ADD` and `CHANGE` carry the kernel's
  answer, the answer the table gets. `DELETE` carries no answer.
- `peak`: the peak table use and the table's capacity, for a plan that fits.
- `refused`: the peak table use and the table's capacity, for a plan that does not fit.
- The lines come in this order: every `range` line, sorted by FIRST; then every `prefix` line, sorted by first
  address and then length; then every `step` line, by N; then one `peak` line or one `refused` line.
- A refused case has its `range` and `prefix` lines and one `refused` line, and no `step` or `peak` line.
- A case that is not refused has exactly one `peak` line, also when its plan is empty. A case where both sides agree
  therefore holds only its `peak` line.
- Prefixes are written `a.b.c.d/n`, so the default route is `0.0.0.0/0`.
- Comment and blank lines follow section 1. There is no line width limit; only the printed grid and plan have one.

## 7. Refusal cases, `src/test/resources/bad/<name>/`

Test-only malformed input, never a committed case:

- Each folder holds a `kernel.txt`, a `table.txt` and a `refusal.txt`. Exactly one of the two input files is
  malformed, and line 1 of each input file is `# test-only malformed input`.
- `refusal.txt` holds one line, `<file> <line> <text>`: the file the refusal names, its line number, and text that
  must appear in the refusal message.
