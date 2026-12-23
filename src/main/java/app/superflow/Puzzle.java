package app.superflow;

import java.util.*;

final class Puzzle {
    final int size, pairs;
    final int[] terminal, relay;
    final List<List<Integer>> solution = new ArrayList<>();

    Puzzle(int size, int pairs, int difficulty, boolean relays, long seed) {
        if (size < 5 || size > 10 || pairs < 3 || pairs > Math.min(10, size * size / 3)
                || difficulty < 0 || difficulty > 2) throw new IllegalArgumentException();
        this.size = size;
        this.pairs = pairs;
        int area = size * size;
        terminal = new int[area];
        relay = new int[area];
        Arrays.fill(terminal, -1);
        Arrays.fill(relay, -1);
        Random random = new Random(seed);
        int[] walk = new int[area];
        for (int i = 0; i < area; i++) {
            int row = i / size;
            walk[i] = row * size + (row % 2 == 0 ? i % size : size - 1 - i % size);
        }

        int best = Integer.MIN_VALUE;
        int[] lengths = new int[pairs];
        for (int trial = 0; trial < 96; trial++) {
            // Backbite moves preserve a single path covering every square.
            for (int step = 0; step < area; step++) {
                int start = random.nextBoolean() ? 0 : area - 1;
                int direction = random.nextInt(4);
                int neighbor = walk[start] + (direction < 2 ? 1 : size) * (direction % 2 == 0 ? 1 : -1);
                if (neighbor < 0 || neighbor >= area || distance(walk[start], neighbor) != 1) continue;
                int stride = start == 0 ? 1 : -1;
                int index = start;
                while (walk[index] != neighbor) index += stride;
                int end = index - stride;
                while (start * stride < end * stride) {
                    int tmp = walk[start];
                    walk[start] = walk[end];
                    walk[end] = tmp;
                    start += stride;
                    end -= stride;
                }
            }
            Arrays.fill(lengths, 3);
            for (int i = pairs * 3; i < area; i++) lengths[random.nextInt(pairs)]++;
            int score = 0;
            int offset = 0;
            for (int length : lengths) {
                int last = offset + length - 1;
                int gap = distance(walk[offset], walk[last]);
                int bends = 0;
                for (int i = offset + 1; i < last; i++) {
                    if (walk[i + 1] - walk[i] != walk[i] - walk[i - 1]) bends++;
                }
                if (gap == 1) score -= 100;
                int complexity = bends + length - 1 - gap;
                score -= Math.abs(complexity * 4 - (length - 2) * (difficulty * 2 + 1));
                offset += length;
            }
            if (score <= best) continue;
            best = score;
            solution.clear();
            offset = 0;
            for (int length : lengths) {
                List<Integer> path = new ArrayList<>();
                for (int i = 0; i < length; i++) path.add(walk[offset++]);
                solution.add(path);
            }
        }
        Collections.shuffle(solution, random);
        for (int i = 0; i < pairs; i++) {
            List<Integer> path = solution.get(i);
            terminal[path.get(0)] = terminal[path.get(path.size() - 1)] = i;
            if (relays) relay[path.get(path.size() / 2)] = i;
        }
    }

    int distance(int a, int b) {
        return Math.abs(a / size - b / size) + Math.abs(a % size - b % size);
    }
}
