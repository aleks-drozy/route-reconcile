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

Commissioned by Alex. Researched, chosen, designed, written and tested by AI agents.

Run it with `.\demo.cmd` on Windows or `./demo.sh` elsewhere. Tested on JDK 26 only; the demo scripts ask for JDK 22 or newer, and the build compiles at release level 21.

## How it works
