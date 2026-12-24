package app.superflow;

import java.util.*;

final class Game {
    final Puzzle puzzle;
    List<List<Integer>> paths = new ArrayList<>();
    final Deque<List<List<Integer>>> history = new ArrayDeque<>();
    private List<List<Integer>> before;
    private int active = -1;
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

    // Touch dragging treats other pipes as obstacles. The two possible one-cell
    // bends let a diagonal finger sample follow an available orthogonal corner.
    // Longer jumps are never inferred; the View samples movement along the swipe.
    void dragTo(int cell, boolean horizontalFirst) {
        if (active < 0 || cell < 0 || cell >= puzzle.terminal.length) return;
        List<Integer> path = paths.get(active);
        int head = path.get(path.size() - 1);
        if (cell == head || !dragCellFree(cell)) return;
        if (puzzle.distance(head, cell) == 1) {
            extend(cell);
            return;
        }
        int n = puzzle.size;
        if (Math.abs(head / n - cell / n) != 1 || Math.abs(head % n - cell % n) != 1) return;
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
