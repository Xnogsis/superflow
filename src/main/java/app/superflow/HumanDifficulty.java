package app.superflow;

import java.util.Arrays;

/** Estimates residual ambiguity after elementary and one-assumption Flow deductions.
 * It reads endpoints only, never the solution or the order in which DFS found it. */
final class HumanDifficulty {
    final int unresolvedCells, unresolvedEdges, unresolvedPairs;
    final int probeCells, probeEdges, probePairs;

    private HumanDifficulty(int[] local, int[] probe) {
        unresolvedCells = local[0]; unresolvedEdges = local[1]; unresolvedPairs = local[2];
        probeCells = probe[0]; probeEdges = probe[1]; probePairs = probe[2];
    }

    static HumanDifficulty assess(int size, int[] terminals) {
        Graph graph = new Graph(size, terminals);
        byte[] state = new byte[graph.a.length];
        if (!graph.close(state)) throw new IllegalArgumentException("Contradictory endpoints");
        int[] local = graph.residual(state);
        // One contradiction sweep at a time. Restart on a discovered forced edge so
        // deductions are reconsidered. No recursive assumptions or solution access.
        boolean changed;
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
                    if (!graph.close(state)) throw new IllegalArgumentException("Contradictory endpoints");
                    break;
                }
            }
        } while (changed);
        return new HumanDifficulty(local, graph.residual(state));
    }

    private static final class Graph {
        final int area;
        final int[] terminal, a, b, degree;
        final int[][] edges;
        final int[] parent, color, endCount;
        Graph(int size, int[] terminal) {
            this.terminal = terminal; area = size * size;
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
            } while (changed);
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
