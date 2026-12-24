# Sparse-puzzle generation and verification

Sparse is an additional family within Expert and Master. The dense generator,
campaign identities, daily puzzles and old saved layouts are unchanged. Only
configurations with at least three certified distinct geometries are selectable.

The offline tools `SparsePoolSearch`, `DenseMixSearch` and `NeighborSearch`
explore long-route partitions, clustered endpoint geometries and local variations.
The exact sparse solver certifies one full cover, rather than rejecting shorter
incomplete routes. The scorer uses mandatory detour, maximum endpoint-free
rectangle, fixed-point region/cut/parity/connectivity deductions, and one-edge
contradiction probes. It is a difficulty proxy, not measured human solve time.

Compile and run the pure Java checks with assertions enabled:

```sh
mkdir -p /tmp/superflow-checks
javac -d /tmp/superflow-checks $(find src/main/java -name '*.java' ! -name MainActivity.java ! -name Board.java) checks/*.java
java -ea -cp /tmp/superflow-checks app.superflow.SparseSolverCheck
java -ea -cp /tmp/superflow-checks app.superflow.SparseDifficultyCheck
java -ea -cp /tmp/superflow-checks app.superflow.SparseRequestCheck
python checks/sparse_sat_certify.py
java -ea -cp /tmp/superflow-checks app.superflow.SparsePoolCheck --sat-certified
```

An independent SAT check (requires the development-only `python-sat`
package) certifies that none of the reserves has a second complete cover. Run this before passing
`--sat-certified`, which allows the Java verifier to time out on previously
certified offline reserves without treating that timeout as a proof:
`python checks/sparse_sat_certify.py`.

The 8×8 four-pair Master example uses seed 0. Other seeds choose a certified
reserve, apply symmetry/recoloring, and attempt bounded local mutation; a
mutated board is used only after exact uniqueness and tier certification.
