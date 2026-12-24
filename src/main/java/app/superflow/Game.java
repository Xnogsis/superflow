package app.superflow;

import java.util.*;

final class Game {
    final Puzzle puzzle;
    final DragTracker gesture = new DragTracker();
    List<List<Integer>> paths = new ArrayList<>();
    final Deque<List<List<Integer>>> history = new ArrayDeque<>();
    private List<List<Integer>> before;
    private int active = -1;
    private boolean lastDragForward;
    int moves;

    Game(Puzzle puzzle) {
        this.puzzle = puzzle;
        for (int i = 0; i < puzzle.pairs; i++) paths.add(new ArrayList<>());
    }

    private void snapshot() {
        before = new ArrayList<>();
        for (List<Integer> path : paths) before.add(new ArrayList<>(path));
    }

    void begin(int cell) {
        gesture.reset();
        lastDragForward = false;
        if (won()) return;
        active = puzzle.terminal[cell];
        if (active < 0) {
            for (int i = 0; i < paths.size(); i++) {
                if (paths.get(i).contains(cell)) active = i;
            }
        }
        if (active < 0) return;
        snapshot();
        List<Integer> path = paths.get(active);
        if (puzzle.terminal[cell] >= 0) {
            path.clear();
            path.add(cell);
        } else {
            path.subList(path.indexOf(cell) + 1, path.size()).clear();
        }
    }

    void extend(int cell) {
        if (active < 0) return;
        List<Integer> path = paths.get(active);
        int last = path.get(path.size() - 1);
        if (puzzle.distance(last, cell) != 1) return;
        if (path.contains(cell)) {
            path.subList(path.indexOf(cell) + 1, path.size()).clear();
            return;
        }
        if (connected(active)) return;
        if (puzzle.terminal[cell] >= 0 && puzzle.terminal[cell] != active) return;
        for (List<Integer> other : paths) {
            int index = other.indexOf(cell);
            if (index >= 0) other.subList(index, other.size()).clear();
        }
        path.add(cell);
    }

    // Touch dragging treats other pipes as obstacles. Follow adjacent samples,
    // choose an available diagonal bend, or catch up locally after the finger
    // crossed a blocked cell. Never infer a distant or unbounded route.
    private static final int DRAG_MAX_GAP = 4;
    private static final int DRAG_MAX_STEPS = 6;

    void dragTo(int cell, boolean horizontalFirst) {
        if (active < 0 || cell < 0 || cell >= puzzle.terminal.length) return;
        List<Integer> path = paths.get(active);
        if (path.isEmpty()) return;
        int oldHead = path.get(path.size() - 1), oldSize = path.size();
        boolean alreadyOnPath = path.contains(cell);
        dragStep(cell, horizontalFirst);
        int newHead = path.get(path.size() - 1);
        // Keep the last meaningful motion, not the last raw sample: UP often
        // repeats the current head. An explicit backtrack never re-completes.
        if (oldHead != newHead || oldSize != path.size())
            lastDragForward = !alreadyOnPath && newHead == cell;
    }

    /** Called only on gesture release, before feedback and finish(false). */
    boolean completeAdjacentEndpoint() {
        if (active < 0 || before == null || !lastDragForward || connected(active) || before.equals(paths)) return false;
        List<Integer> path = paths.get(active);
        if (path.size() < 2) return false;
        int head = path.get(path.size() - 1), n = puzzle.size;
        int[] next = {head >= n ? head - n : -1, head % n > 0 ? head - 1 : -1,
                head % n < n - 1 ? head + 1 : -1, head < n * (n - 1) ? head + n : -1};
        int release = gesture.releaseCell(n);
        // A release beside the matching endpoint finishes the connection,
        // even if other neighboring cells are free. During the gesture the
        // player may still drag past the dot or take a longer route.
        for (int cell : next) {
            if (cell < 0 || puzzle.terminal[cell] != active || !dragPreviewAllowed(cell)) continue;
            // Hysteresis can retain the old head after the finger deliberately
            // crosses into a different tile. Do not override that intention.
            if (release != head && release != cell) return false;
            extend(cell);
            lastDragForward = false;
            return connected(active);
        }
        return false;
    }

    private void dragStep(int cell, boolean horizontalFirst) {
        if (active < 0 || cell < 0 || cell >= puzzle.terminal.length) return;
        List<Integer> path = paths.get(active);
        int head = path.get(path.size() - 1);
        if (cell == head || !dragCellFree(cell)) return;
        if (puzzle.distance(head, cell) == 1) {
            extend(cell);
            return;
        }
        int n = puzzle.size;
        if (Math.abs(head / n - cell / n) != 1 || Math.abs(head % n - cell % n) != 1) {
            catchUp(path, head, cell, horizontalFirst);
            return;
        }
        int horizontal = head / n * n + cell % n;
        int vertical = cell / n * n + head % n;
        int first = horizontalFirst ? horizontal : vertical;
        int second = horizontalFirst ? vertical : horizontal;
        // Retracing an immediately preceding bend should unwind the path rather
        // than adding an unnecessary detour on the opposite side of a corner.
        if (path.size() >= 2 && path.get(path.size() - 2) == second) {
            int swap = first;
            first = second;
            second = swap;
        }
        int bend = canBend(path, first) ? first : canBend(path, second) ? second : -1;
        if (bend < 0) return;
        extend(bend);
        extend(cell);
    }

    private void catchUp(List<Integer> path, int head, int target, boolean horizontalFirst) {
        int gap = puzzle.distance(head, target);
        if (gap > DRAG_MAX_GAP) return;
        // Re-entering our own recent trail retraces it, without cutting through
        // the board or adding a loop. Other cells require an actual clear route.
        int index = path.indexOf(target);
        if (index >= 0) {
            if (path.size() - 1 - index <= DRAG_MAX_STEPS) {
                while (path.size() > index + 1) extend(path.get(path.size() - 2));
            }
            return;
        }
        if (connected(active)) return;
        int limit = Math.min(DRAG_MAX_STEPS, gap + 2);
        int n = puzzle.size;
        int[] previous = new int[n * n];
        int[] depth = new int[n * n];
        int[] queue = new int[n * n];
        Arrays.fill(previous, -1);
        previous[head] = head;
        queue[0] = head;
        int count = 1;
        for (int i = 0; i < count && previous[target] == -1; i++) {
            int from = queue[i];
            if (depth[from] >= limit) continue;
            // Prefer heading toward the finger; use its movement axis to break
            // ties. BFS still guarantees a shortest, local non-crossing route.
            int row = from / n, col = from % n;
            int h = col < target % n ? 1 : -1;
            int v = row < target / n ? 1 : -1;
            int[][] offsets = horizontalFirst
                    ? new int[][]{{0, h}, {v, 0}, {-v, 0}, {0, -h}}
                    : new int[][]{{v, 0}, {0, h}, {0, -h}, {-v, 0}};
            for (int[] offset : offsets) {
                int r = row + offset[0], c = col + offset[1];
                if (r < 0 || c < 0 || r >= n || c >= n) continue;
                int next = r * n + c;
                if (previous[next] != -1 || !dragCellFree(next) || path.contains(next)
                        || (next != target && puzzle.terminal[next] >= 0)) continue;
                if (depth[from] + 1 + puzzle.distance(next, target) > limit) continue;
                previous[next] = from;
                depth[next] = depth[from] + 1;
                queue[count++] = next;
                if (next == target) break;
            }
        }
        if (previous[target] == -1) return;
        int[] route = new int[depth[target]];
        for (int at = target, i = route.length - 1; i >= 0; i--, at = previous[at]) route[i] = at;
        for (int step : route) extend(step);
    }

    int dragColor() { return active; }

    boolean dragPreviewAllowed(int cell) {
        return active >= 0 && cell >= 0 && cell < puzzle.terminal.length
                && !connected(active) && dragCellFree(cell) && !paths.get(active).contains(cell);
    }

    private boolean dragCellFree(int cell) {
        if (puzzle.terminal[cell] >= 0 && puzzle.terminal[cell] != active) return false;
        for (int color = 0; color < paths.size(); color++) {
            if (color != active && paths.get(color).contains(cell)) return false;
        }
        return true;
    }

    private boolean canBend(List<Integer> path, int cell) {
        if (!dragCellFree(cell)) return false;
        // Backtracking through our own pipe is valid, including its starting dot.
        if (path.contains(cell)) return true;
        // A matching end dot is allowed as the swipe target, not as an
        // intermediate bend: the pipe would finish before reaching the finger.
        return !connected(active) && puzzle.terminal[cell] < 0;
    }

    void finish(boolean cancel) {
        gesture.reset();
        lastDragForward = false;
        if (before == null) return;
        active = -1;
        for (List<Integer> path : paths) if (path.size() == 1) path.clear();
        if (cancel) paths = before;
        else if (!before.equals(paths)) {
            history.push(before);
            if (history.size() > 100) history.removeLast();
            moves++;
        }
        before = null;
    }

    void undo() {
        if (!history.isEmpty()) {
            paths = history.pop();
            moves--;
        }
    }

    int hintColor() {
        for (int i = 0; i < paths.size(); i++) {
            List<Integer> target = puzzle.solution.get(i);
            if (!connected(i) || paths.get(i).size() != target.size()
                    || !paths.get(i).containsAll(target)) return i;
        }
        return -1;
    }

    int[] nudge(int color) {
        List<Integer> target = puzzle.solution.get(color);
        List<Integer> path = paths.get(color);
        boolean reverse = !path.isEmpty() && path.get(0).equals(target.get(target.size() - 1));
        int head = reverse ? target.size() - 1 : 0;
        int step = reverse ? -1 : 1;
        for (int i = 1; i < Math.min(path.size(), target.size() - 1); i++) {
            if (!path.get(i).equals(target.get(head + step))) break;
            head += step;
        }
        return new int[]{target.get(head), target.get(head + step)};
    }

    void reveal(int color) {
        List<Integer> target = puzzle.solution.get(color);
        snapshot();
        for (List<Integer> path : paths) {
            if (!Collections.disjoint(path, target)) path.clear();
        }
        paths.set(color, new ArrayList<>(target));
        finish(false);
    }

    boolean connected(int color) {
        List<Integer> path = paths.get(color);
        return path.size() > 1 && puzzle.terminal[path.get(path.size() - 1)] == color;
    }

    int links() {
        int count = 0;
        for (int i = 0; i < paths.size(); i++) if (connected(i)) count++;
        return count;
    }

    int filled() {
        int count = 2 * puzzle.pairs;
        for (List<Integer> path : paths) {
            for (int cell : path) if (puzzle.terminal[cell] < 0) count++;
        }
        return count;
    }

    boolean won() {
        return links() == puzzle.pairs && filled() == puzzle.terminal.length;
    }
}
