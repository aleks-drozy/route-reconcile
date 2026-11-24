# Numbers

Printed by the `counts` command of `demo.cmd` and `demo.sh`. ReadmeBlocksTest fails the build when this file differs.

```text
Java lines (non-blank, non-comment, src/main, src/test and tools): 2800 in 64 files (cap 3000)
Drill headroom: 200 lines held back for Alex's drills
Build limit: 2800 lines (cap less drill headroom)
Longest line: 120 characters at src/test/java/routes/AsciiOutputTest.java:14 (limit 120)
Largest class: 110 lines in src/main/java/routes/report/LineCounter.java (limit 200)
```

Every case under `cases/`, as `reconcile` runs it:

| case | disagreement ranges | prefix differences | plan steps | step violations | peak | capacity |
|---|---|---|---|---|---|---|
| adjacent-runs | 2 | 2 | 2 | 0 | 3 | 4 |
| blackhole-vs-unreachable | 2 | 2 | 2 | 0 | 2 | 4 |
| default-only | 1 | 1 | 1 | 0 | 1 | 1 |
| equal-cost-order | 0 | 0 | 0 | 0 | 2 | 2 |
| harmless-extra | 0 | 1 | 1 | 0 | 2 | 4 |
| host-routes | 1 | 1 | 1 | 0 | 3 | 4 |
| in-sync | 0 | 0 | 0 | 0 | 5 | 8 |
| low-and-high | 4 | 4 | 4 | 0 | 5 | 6 |
| lowest-metric | 1 | 1 | 1 | 0 | 1 | 2 |
| nested-adds | 3 | 2 | 2 | 0 | 3 | 4 |
| partial-cover | 1 | 2 | 2 | 0 | 2 | 4 |
| quiet-misroute | 1 | 1 | 1 | 0 | 2 | 4 |
| split-into-halves | 0 | 3 | 3 | 0 | 4 | 4 |
| table-too-small | 2 | 2 | refused | not checked | 3 | 2 |
| two-devices | 1 | 1 | 1 | 0 | 1 | 2 |
| two-uplinks | 5 | 5 | 5 | 0 | 7 | 8 |
