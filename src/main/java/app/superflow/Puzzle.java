package app.superflow;

import java.util.*;

final class Puzzle {
    final int size, pairs;
    final int[] terminal;
    final List<List<Integer>> solution;

    Puzzle(int size, int pairs, int difficulty, long seed) {
        this(size, pairs, Generator.generate(size, pairs, difficulty, seed).paths);
    }

    Puzzle(int size, int pairs, List<List<Integer>> solution) {
        this.size = size;
        this.pairs = pairs;
        this.solution = solution;
        terminal = new int[size * size];
        Arrays.fill(terminal, -1);
        boolean[] seen = new boolean[terminal.length];
        int count = 0;
        if (solution.size() != pairs) throw new IllegalArgumentException();
        for (int color = 0; color < pairs; color++) {
            List<Integer> path = solution.get(color);
            if (path.size() < 2) throw new IllegalArgumentException();
            int last = path.get(0);
            for (int i = 0; i < path.size(); i++) {
                int cell = path.get(i);
                if (cell < 0 || cell >= seen.length || seen[cell]
                        || (i > 0 && distance(cell, last) != 1)) throw new IllegalArgumentException();
                seen[cell] = true;
                count++;
                last = cell;
            }
            terminal[path.get(0)] = terminal[last] = color;
        }
        if (count != terminal.length) throw new IllegalArgumentException();
    }

    int distance(int a, int b) {
        return Math.abs(a / size - b / size) + Math.abs(a % size - b % size);
    }
}
