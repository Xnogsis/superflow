package app.superflow;

import java.util.*;

final class Puzzle {
    final int size, pairs;
    final int[] terminal;
    final List<List<Integer>> solution;

    Puzzle(int size, int pairs, int difficulty, long seed) {
        this.size = size;
        this.pairs = pairs;
        Generator generated = Generator.generate(size, pairs, difficulty, seed);
        terminal = generated.terminal;
        solution = generated.paths;
    }

    int distance(int a, int b) {
        return Math.abs(a / size - b / size) + Math.abs(a % size - b % size);
    }
}
