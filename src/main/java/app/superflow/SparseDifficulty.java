package app.superflow;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;

/** Sparse-puzzle difficulty proxy. Reads only terminals. Uses local degree rules,
 * checkerboard cut balance, separated-pair cut capacity and reachability. */
final class SparseDifficulty {
    final int unresolvedCells, unresolvedEdges, unresolvedPairs;
    final int probeCells, probeEdges, probePairs;

    final int size, pairs, detourPercent, vacantAreaPercent, probeDecisions;
    private SparseDifficulty(int size, int pairs, int detour, int vacant, int[] local, int[] probe, int decisions) {
        this.size = size; this.pairs = pairs; detourPercent = detour; vacantAreaPercent = vacant; probeDecisions = decisions;
        unresolvedCells = local[0]; unresolvedEdges = local[1]; unresolvedPairs = local[2];
        probeCells = probe[0]; probeEdges = probe[1]; probePairs = probe[2];
    }

    static SparseDifficulty assess(int size, int[] terminals) {
        Graph graph = new Graph(size, terminals);
        byte[] state = new byte[graph.a.length];
        if (!graph.close(state)) throw new IllegalArgumentException("Contradictory endpoints");
        int[] local = graph.residual(state);
        // One contradiction sweep at a time. Restart on a discovered forced edge so
        // deductions are reconsidered. No recursive assumptions or solution access.
        boolean changed;
        int decisions = 0;
        do {
            changed = false;
            for (int edge = 0; edge < state.length; edge++) {
                if (state[edge] != 0) continue;
                if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException();
                byte[] test = state.clone();
                test[edge] = 1;
                if (!graph.close(test)) {
                    state[edge] = -1;
                    changed = true;
                } else {
                    test = state.clone();
                    test[edge] = -1;
                    if (!graph.close(test)) {
                        state[edge] = 1;
                        changed = true;
                    }
                }
                if (changed) {
                    decisions++;
                    if (!graph.close(state)) throw new IllegalArgumentException("Contradictory endpoints");
                    break;
                }
            }
        } while (changed);
        return new SparseDifficulty(size, graph.first.length, graph.detourPercent(), graph.vacantPercent(), local, graph.residual(state), decisions);
    }

    // Exclusive tiers. Structural floors require both detours and a blank region;
    // residual ambiguity is measured after strong one-edge contradiction closure.
    int grade(int ignoredSearchCost, int pairs) {
        int area = size * size;
        if (this.pairs != pairs || detourPercent < 40 || vacantAreaPercent < 15) return -1;
        if (detourPercent >= 55 && vacantAreaPercent >= 25
                && probeCells * 100 >= area * 50 && probePairs * 100 >= pairs * 50) return 4;
        if ((probeCells * 100 >= area * 20 && probePairs * 100 >= pairs * 25)
                || (unresolvedCells * 100 >= area * 50 && unresolvedPairs * 100 >= pairs * 50
                    && probeDecisions >= 3)) return 3;
        return -1;
    }

    private static final class Graph {
        final int area, size;
        final int[] first, second;
        final List<Cut> cuts = new ArrayList<>();
        final int[] queue, seen;
        int stamp;
        static final class Cut {
            final int[] boundary, sign;
            final int balance, demand, parity;
            Cut(int[] boundary, int[] sign, int balance, int demand, int parity) {
                this.boundary = boundary; this.sign = sign; this.balance = balance;
                this.demand = demand; this.parity = parity;
            }
        }
        final int[] terminal, a, b, degree;
        final int[][] edges;
        final int[] parent, color, endCount;
        Graph(int size, int[] terminal) {
            this.terminal = terminal; this.size = size; area = size * size;
            if (terminal.length != area) throw new IllegalArgumentException("wrong terminal count");
            int pairs = Arrays.stream(terminal).max().orElse(-1) + 1;
            first = new int[pairs]; second = new int[pairs];
            Arrays.fill(first, -1); Arrays.fill(second, -1);
            for (int c = 0; c < area; c++) {
                int p = terminal[c];
                if (p < 0) continue;
                if (first[p] < 0) first[p] = c;
                else if (second[p] < 0) second[p] = c;
                else throw new IllegalArgumentException("too many endpoints");
            }
            for (int p = 0; p < pairs; p++) if (first[p] < 0 || second[p] < 0)
                throw new IllegalArgumentException("missing endpoint");
            queue = new int[area]; seen = new int[area];
            int count = 2 * size * (size - 1);
            a = new int[count]; b = new int[count]; edges = new int[area][4]; degree = new int[area];
            parent = new int[area]; color = new int[area]; endCount = new int[area];
            for (int cell = 0, edge = 0; cell < area; cell++) {
                if (cell % size + 1 < size) {
                    a[edge] = cell; b[edge] = cell + 1;
                    edges[cell][degree[cell]++] = edge; edges[cell + 1][degree[cell + 1]++] = edge++;
                }
                if (cell / size + 1 < size) {
                    a[edge] = cell; b[edge] = cell + size;
                    edges[cell][degree[cell]++] = edge; edges[cell + size][degree[cell + size]++] = edge++;
                }
            }
            // D4-invariant cut family: full-width/height bands, corner rectangles,
            // and local 2x2 regions. Cuts use every crossing edge, not shortest paths.
            for (int r0 = 0; r0 < size; r0++) for (int r1 = r0; r1 < size; r1++)
                for (int c0 = 0; c0 < size; c0++) for (int c1 = c0; c1 < size; c1++) {
                    boolean band = (r0 == 0 && r1 == size - 1) || (c0 == 0 && c1 == size - 1);
                    boolean corner = (r0 == 0 || r1 == size - 1) && (c0 == 0 || c1 == size - 1);
                    boolean square = r1 == r0 + 1 && c1 == c0 + 1;
                    if (band || corner || square) addCut(r0, r1, c0, c1);
                }
        }
        private boolean inside(int c, int r0, int r1, int c0, int c1) {
            return c / size >= r0 && c / size <= r1 && c % size >= c0 && c % size <= c1;
        }
        private int sign(int c) { return ((c / size + c % size) & 1) == 0 ? 1 : -1; }
        private void addCut(int r0, int r1, int c0, int c1) {
            int balance = 0, terminals = 0, demand = 0;
            for (int r = r0; r <= r1; r++) for (int c = c0; c <= c1; c++) {
                int cell = r * size + c;
                int degree = terminal[cell] < 0 ? 2 : 1;
                balance += sign(cell) * degree;
                if (degree == 1) terminals++;
            }
            for (int p = 0; p < first.length; p++)
                if (inside(first[p], r0, r1, c0, c1) != inside(second[p], r0, r1, c0, c1)) demand++;
            int[] boundary = new int[a.length], signs = new int[a.length];
            int count = 0;
            for (int e = 0; e < a.length; e++) {
                boolean aa = inside(a[e], r0, r1, c0, c1), bb = inside(b[e], r0, r1, c0, c1);
                if (aa == bb) continue;
                boundary[count] = e;
                signs[count++] = sign(aa ? a[e] : b[e]);
            }
            if (count > 0) cuts.add(new Cut(Arrays.copyOf(boundary, count), Arrays.copyOf(signs, count),
                    balance, demand, terminals & 1));
        }
        int detourPercent() {
            int shortest = 0;
            for (int p = 0; p < first.length; p++) shortest += Math.abs(first[p] / size - second[p] / size)
                    + Math.abs(first[p] % size - second[p] % size);
            int length = area - first.length;
            return Math.max(0, (length - shortest) * 100 / length);
        }
        int vacantPercent() {
            int largest = 0;
            for (int r0 = 0; r0 < size; r0++) for (int r1 = r0; r1 < size; r1++)
                for (int c0 = 0; c0 < size; c0++) for (int c1 = c0; c1 < size; c1++) {
                    int cells = (r1 - r0 + 1) * (c1 - c0 + 1);
                    if (cells <= largest) continue;
                    boolean vacant = true;
                    for (int p = 0; p < first.length && vacant; p++)
                        vacant = !inside(first[p], r0, r1, c0, c1) && !inside(second[p], r0, r1, c0, c1);
                    if (vacant) largest = cells;
                }
            return largest * 100 / area;
        }
        // -1 forbidden, 0 unknown, 1 required. Degrees, no cycles, no linking foreign
        // terminals, no growing a component already connecting both matching endpoints.
        boolean close(byte[] state) {
            for (int cell = 0; cell < area; cell++) {
                parent[cell] = cell; color[cell] = terminal[cell]; endCount[cell] = terminal[cell] < 0 ? 0 : 1;
            }
            for (int edge = 0; edge < state.length; edge++) if (state[edge] == 1 && !join(edge)) return false;
            boolean changed;
            do {
                changed = false;
                for (int edge = 0; edge < state.length; edge++) {
                    if (state[edge] == 0 && !canJoin(edge)) { state[edge] = -1; changed = true; }
                }
                for (int cell = 0; cell < area; cell++) {
                    int required = terminal[cell] < 0 ? 2 : 1;
                    int fixed = 0, available = 0;
                    for (int i = 0; i < degree[cell]; i++) {
                        byte value = state[edges[cell][i]];
                        if (value == 1) fixed++;
                        if (value == 0) available++;
                    }
                    if (fixed > required || fixed + available < required) return false;
                    if (available == 0) continue;
                    int decision = fixed == required ? -1 : fixed + available == required ? 1 : 0;
                    if (decision == 0) continue;
                    for (int i = 0; i < degree[cell]; i++) {
                        int edge = edges[cell][i];
                        if (state[edge] != 0) continue;
                        if (decision == 1 && !join(edge)) return false;
                        state[edge] = (byte) decision; changed = true;
                    }
                }
                for (Cut cut : cuts) {
                    int result = closeCut(cut, state);
                    if (result < 0) return false;
                    if (result > 0) changed = true;
                }
                if (!reachable(state)) return false;
            } while (changed);
            return true;
        }
        private int closeCut(Cut cut, byte[] state) {
            int known = 0, unknown = 0, min = 0, max = 0;
            for (int i = 0; i < cut.boundary.length; i++) {
                int e = cut.boundary[i], sign = cut.sign[i];
                if (state[e] == 1) { known++; min += sign; max += sign; }
                else if (state[e] == 0) {
                    unknown++;
                    if (sign < 0) min--; else max++;
                }
            }
            if (cut.balance < min || cut.balance > max || known + unknown < cut.demand
                    || (unknown == 0 && (known & 1) != cut.parity)) return -1;
            int changed = 0;
            for (int i = 0; i < cut.boundary.length; i++) {
                int e = cut.boundary[i], sign = cut.sign[i];
                if (state[e] != 0) continue;
                int decision = 0;
                if (cut.balance == min) decision = sign < 0 ? 1 : -1;
                if (cut.balance == max) decision = sign > 0 ? 1 : -1;
                int other = known + unknown == cut.demand ? 1 :
                        unknown == 1 ? ((known & 1) == cut.parity ? -1 : 1) : 0;
                if (other != 0) {
                    if (decision != 0 && decision != other) return -1;
                    decision = other;
                }
                if (decision != 0) {
                    if (decision == 1 && !join(e)) return -1;
                    state[e] = (byte) decision; changed = 1;
                }
            }
            return changed;
        }
        private boolean reachable(byte[] state) {
            // A matching pair must connect in the optimistic graph of non-forbidden
            // edges, even after excluding components claimed by other colors.
            for (int p = 0; p < first.length; p++) {
                if (find(first[p]) == find(second[p])) continue;
                int id = ++stamp, count = 1;
                queue[0] = first[p]; seen[first[p]] = id;
                for (int q = 0; q < count && seen[second[p]] != id; q++) {
                    int cell = queue[q];
                    for (int j = 0; j < degree[cell]; j++) {
                        int e = edges[cell][j], n = a[e] == cell ? b[e] : a[e];
                        if (state[e] < 0 || seen[n] == id) continue;
                        int componentColor = color[find(n)];
                        if (componentColor >= 0 && componentColor != p) continue;
                        seen[n] = id; queue[count++] = n;
                    }
                }
                if (seen[second[p]] != id) return false;
            }
            // Any actual isolated region, regardless of shape, needs terminals
            // and balanced required degrees on the two checkerboard colors.
            // All remaining available edges lie within that region.
            int id = ++stamp;
            for (int c = 0; c < area; c++) {
                if (seen[c] == id) continue;
                int count = 1, balance = 0, terminals = 0;
                queue[0] = c; seen[c] = id;
                for (int q = 0; q < count; q++) {
                    int cell = queue[q], required = terminal[cell] < 0 ? 2 : 1;
                    if (required == 1) terminals++;
                    balance += sign(cell) * required;
                    for (int j = 0; j < degree[cell]; j++) {
                        int e = edges[cell][j], n = a[e] == cell ? b[e] : a[e];
                        if (state[e] >= 0 && seen[n] != id) { seen[n] = id; queue[count++] = n; }
                    }
                }
                if (terminals == 0 || balance != 0) return false;
            }
            return true;
        }
        int[] residual(byte[] state) {
            // Recompute components because closure tests mutate scratch union-find.
            if (!close(state)) throw new IllegalArgumentException("Contradictory endpoints");
            boolean[] unresolved = new boolean[area];
            int unknown = 0, cells = 0, ends = 0;
            for (int edge = 0; edge < state.length; edge++) if (state[edge] == 0) {
                unknown++; unresolved[a[edge]] = unresolved[b[edge]] = true;
            }
            for (int cell = 0; cell < area; cell++) {
                if (unresolved[cell]) cells++;
                if (terminal[cell] >= 0 && endCount[find(cell)] != 2) ends++;
            }
            return new int[]{cells, unknown, ends / 2};
        }
        private int find(int x) {
            while (parent[x] != x) { parent[x] = parent[parent[x]]; x = parent[x]; }
            return x;
        }
        private boolean canJoin(int edge) {
            int x = find(a[edge]), y = find(b[edge]);
            return x != y && endCount[x] < 2 && endCount[y] < 2
                    && (color[x] < 0 || color[y] < 0 || color[x] == color[y]);
        }
        private boolean join(int edge) {
            if (!canJoin(edge)) return false;
            int x = find(a[edge]), y = find(b[edge]);
            parent[y] = x;
            if (color[x] < 0) color[x] = color[y];
            endCount[x] += endCount[y];
            return true;
        }
    }
}
