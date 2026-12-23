package app.superflow;

import java.util.*;

// Search even when empty cells are allowed. A shortest connection of all pairs
// cannot touch itself sideways: cutting that loop would make it shorter.
final class Solver {
    final int[][] neighbors;
    private final int[] owner, ends, seen, queue;
    private final int[][] options;
    private int stamp, remaining;
    int solutions, work, visits;
    boolean shortcut;
    private boolean full;
    private final boolean[] tip;
    int wrongTurns;

    Solver(int size, int pairs) {
        int area = size * size;
        owner = new int[area];
        tip = new boolean[area];
        ends = new int[2 * pairs];
        seen = new int[area];
        queue = new int[area];
        neighbors = new int[area][];
        options = new int[area + 1][4];
        for (int i = 0; i < area; i++) {
            int count = 0;
            if (i >= size) queue[count++] = i - size;
            if (i % size > 0) queue[count++] = i - 1;
            if (i % size < size - 1) queue[count++] = i + 1;
            if (i + size < area) queue[count++] = i + size;
            neighbors[i] = Arrays.copyOf(queue, count);
        }
    }

    boolean unique(int[] terminals) {
        full = false;
        Arrays.fill(ends, -1);
        for (int i = 0; i < owner.length; i++) {
            int color = owner[i] = terminals[i];
            if (color >= 0) ends[color * 2 + (ends[color * 2] < 0 ? 0 : 1)] = i;
        }
        remaining = ends.length / 2;
        solutions = visits = 0;
        shortcut = false;
        search(0, owner.length - ends.length);
        return !shortcut && solutions == 1 && visits <= 30000;
    }

    // Rate the puzzle as a player would solve it, pruning stranded tiles.
    int difficulty() {
        full = true;
        wrongTurns = visits = solutions = 0;
        search(0, owner.length - ends.length);
        return wrongTurns;
    }

    private boolean stranded() {
        Arrays.fill(tip, false);
        for (int end : ends) if (end >= 0) tip[end] = true;
        for (int i = 0; i < owner.length; i++) {
            if (owner[i] >= 0) continue;
            int count = 0;
            for (int n : neighbors[i]) if (owner[n] < 0 || tip[n]) count++;
            if (count < 2) return true;
        }
        return false;
    }

    private boolean reachable(int from, int to) {
        stamp++;
        queue[0] = from;
        int count = 1;
        for (int i = 0; i < count; i++) {
            for (int cell : neighbors[queue[i]]) {
                if (cell == to) return true;
                if (owner[cell] < 0 && seen[cell] != stamp) {
                    seen[cell] = stamp;
                    queue[count++] = cell;
                }
            }
        }
        return false;
    }

    private void search(int depth, int empty) {
        work++;
        if (++visits > 30000) return;
        if (remaining == 0) {
            solutions++;
            if (empty > 0) shortcut = true;
            return;
        }
        int best = 5, selected = -1;
        int[] moves = options[depth];
        for (int i = 0; i < ends.length; i++) {
            int head = ends[i], goal = ends[i ^ 1];
            if (head < 0) continue;
            int count = 0;
            for (int cell : neighbors[head]) {
                if (cell == goal) {
                    ends[i] = ends[i ^ 1] = -1;
                    remaining--;
                    search(depth + 1, empty);
                    remaining++;
                    ends[i] = head;
                    ends[i ^ 1] = goal;
                    return;
                }
                if (owner[cell] >= 0) continue;
                boolean touches = false;
                for (int near : neighbors[cell]) {
                    if (near != head && near != goal && owner[near] == i / 2) touches = true;
                }
                if (!touches) queue[count++] = cell;
            }
            if (count == 0) return;
            if (count < best) {
                best = count;
                selected = i;
                System.arraycopy(queue, 0, moves, 0, count);
            }
        }
        if (best > 1) {
            if (full && stranded()) return;
            for (int i = 0; i < ends.length; i += 2) {
                if (ends[i] >= 0 && !reachable(ends[i], ends[i + 1])) return;
            }

        }
        int old = ends[selected];
        for (int i = 0; i < best; i++) {
            int cell = moves[i];
            owner[cell] = selected / 2;
            ends[selected] = cell;
            search(depth + 1, empty - 1);
            owner[cell] = -1;
            ends[selected] = old;
            if (shortcut || solutions > 1 || visits > 30000 || (full && solutions > 0)) return;
            if (best > 1) wrongTurns++;
        }
    }
}
