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

## Max tier (mode 5, custom only)

Max is separate from the existing Expert/Master modes and their saved seeds.
It is currently offered only for 8×8/4, 8×8/5, 9×9/5 and 10×10/5. A candidate must
have at least 65% mandatory detour, a longest route covering at least 33% of
the grid, and at least 30% endpoint-free rectangular area. Its residual after
the existing deterministic deduction/probe closure must cover at least 70% of
cells and 75% of pairs. These are structural proxies, not human solve-time measurements. Not every
single metric must increase across tiers: for example the 9×9 Max bank has a
shorter median longest route (34% vs 39%) but a larger mandatory detour
(68% vs 57%) than Master.

MaxGeneratorCheck verifies each certified reserve, novel D4/color-independent
geometry, replay determinism, bounded generation, the stricter gating, and
gameplay. MaxRequestCheck verifies exact mode-5 save keys and recent geometry
ranking. Random/Next Max tries at most four seeds, prefers one absent from the
eight most recent canonical layouts in that configuration, and falls back to the
least recently seen sampled layout if necessary. Explicit seed/Continue replay
the selected board exactly. Older Expert/Master and dense/Campaign/Daily
requests retain their original generation and save keys.

New reserve routes were independently generated from Superflow's own
partitions, not copied from a third-party puzzle pack. To verify offline with
the independent SAT checker (Python dependency documented in that script),
run `PYTHONPATH=checks python checks/max_sat_certify.py`.
