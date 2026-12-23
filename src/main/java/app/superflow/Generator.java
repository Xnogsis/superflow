package app.superflow;

import java.util.*;

final class Generator {
    // Certified starting seeds after four mixing rounds, indexed by size,
    // pair count and grade. Bound on-device search even on slow phones.
    private static final int[][][] RESERVE = {
        {{4, 7, 9, 10, 23}, {22, 54, 231, 242, 255}, {20, 49, 51, 55, 82}}, // 5 x 5, 3 pairs
        {{3, 4, 8, 11, 15}, {14, 47, 55, 58, 84}, {26, 57, 65, 82, 89}}, // 5 x 5, 4 pairs
        {{0, 3, 8, 9, 13}, {108, 142, 237}, {22}}, // 5 x 5, 5 pairs
        {{3, 12, 14, 39, 41}, {4, 15, 22, 34, 71}, {21, 35, 38, 43, 51}}, // 6 x 6, 4 pairs
        {{0, 2, 5, 9, 11}, {16, 25, 32, 43, 66}, {1, 13, 19, 34, 50}}, // 6 x 6, 5 pairs
        {{2, 6, 11, 12, 14}, {17, 20, 27, 59, 102}, {103, 283, 285, 303, 358}}, // 6 x 6, 6 pairs
        {{2, 10, 26, 31, 62}, {18, 32, 40, 77, 132}, {8, 11, 17, 19, 34}}, // 7 x 7, 5 pairs
        {{3, 9, 15, 18, 24}, {23, 25, 31, 37, 40}, {5, 14, 46, 87, 97}}, // 7 x 7, 6 pairs
        {{3, 6, 16, 17, 20}, {4, 79, 96, 105, 107}, {167, 168, 220, 294, 342}}, // 7 x 7, 7 pairs
        {{3, 17, 35, 42, 56}, {11, 14, 29, 34, 52}, {40, 50, 62, 67, 83}}, // 8 x 8, 6 pairs
        {{3, 13, 17, 20, 21}, {9, 19, 22, 44, 55}, {10, 27, 29, 34, 39}}, // 8 x 8, 7 pairs
        {{8, 28, 29, 32, 35}, {2, 10, 21, 53, 74}, {17, 33, 95, 143, 224}}, // 8 x 8, 8 pairs
        {{45, 50, 58, 67, 91}, {20, 37, 88, 96, 111}, {10, 14, 15, 39, 47}}, // 9 x 9, 7 pairs
        {{9, 15, 27, 33, 43}, {5, 8, 14, 24, 26}, {1, 3, 10, 30, 34}}, // 9 x 9, 8 pairs
        {{6, 7, 22, 30, 33}, {16, 20, 31, 36, 41}, {83, 98, 150, 203, 244}}, // 9 x 9, 9 pairs
        {{331, 436, 856, 873, 891}, {656, 961, 1022, 1234, 1307}, {68, 288, 603, 826, 1294}}, // 10 x 10, 8 pairs
        {{19, 34, 89, 98, 103}, {12, 31, 87, 116, 142}, {10, 47, 61, 156, 261}}, // 10 x 10, 9 pairs
        {{25, 36, 51, 138, 159}, {10, 13, 20, 31, 43}, {34, 115, 135, 137, 152}}, // 10 x 10, 10 pairs
    };

    static Generator generate(int size, int pairs, int mode, long seed) {
        if (size < 5 || size > 10 || pairs < size - 2 || pairs > size || mode < 0 || mode > 2)
            throw new IllegalArgumentException();
        Generator generator = new Generator(size, pairs, seed);
        for (int i = 0; i < 500 && generator.solver.work < 120000; i++) {
            if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException();
            if (generator.candidate() && generator.grade(generator.solver.difficulty()) == mode)
                return generator;
        }
        int[] seeds = RESERVE[(size - 5) * 3 + pairs - size + 2][mode];
        int start = seeds[generator.random.nextInt(seeds.length)];
        generator = new Generator(size, pairs, start);
        for (int i = 0; i < 3; i++) generator.mix();
        if (!generator.candidate() || generator.grade(generator.solver.difficulty()) != mode)
            throw new IllegalStateException("Invalid reserve puzzle");
        // Explore nearby partitions without losing the certified fallback.
        Generator variant = new Generator(size, pairs, seed);
        for (int trial = 0; trial < 32 && variant.solver.work < 120000; trial++) {
            if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException();
            variant.paths.clear();
            for (List<Integer> path : generator.paths) variant.paths.add(new ArrayList<>(path));
            int steps = 3 + variant.random.nextInt(18);
            for (int i = 0; i < steps; i++) variant.mutate();
            if (variant.partition() && !Arrays.equals(generator.terminal, variant.terminal)
                    && variant.solver.unique(variant.terminal) && variant.grade(variant.solver.difficulty()) == mode)
                return variant;
        }
        return generator;
    }

    final Solver solver;
    final Random random;
    final int size, pairs;
    final int[] terminal;
    final List<List<Integer>> paths = new ArrayList<>();

    Generator(int size, int pairs, long seed) {
        this.size = size;
        this.pairs = pairs;
        solver = new Solver(size, pairs);
        random = new Random(seed);
        terminal = new int[size * size];
        for (int i = 0; i < size; i++) {
            List<Integer> row = new ArrayList<>();
            for (int j = 0; j < size; j++) row.add(i * size + j);
            paths.add(row);
        }
    }

    private boolean adjacent(int a, int b) {
        for (int n : solver.neighbors[a]) if (n == b) return true;
        return false;
    }

    private void mutate() {
        List<Integer> path = paths.get(random.nextInt(paths.size()));
        if (random.nextBoolean()) Collections.reverse(path);
        if (paths.size() < pairs && path.size() >= 6) {
            List<Integer> tail = path.subList(3 + random.nextInt(path.size() - 5), path.size());
            paths.add(new ArrayList<>(tail));
            tail.clear();
            return;
        }
        int[] neighbors = solver.neighbors[path.get(path.size() - 1)];
        int cell = neighbors[random.nextInt(neighbors.length)];
        if (path.contains(cell)) return;
        List<Integer> other = null;
        for (List<Integer> line : paths) if (line.contains(cell)) other = line;
        if (random.nextBoolean()) Collections.reverse(other);
        int index = other.indexOf(cell);
        if (index == 0 && paths.size() <= pairs) return;
        if (index == 1) return;
        // Move the tail at an adjacent tile, rejecting any new self-contact.
        for (int i = index; i < other.size(); i++) {
            for (int j = 0; j < path.size(); j++) {
                if (i == index && j == path.size() - 1) continue;
                if (adjacent(path.get(j), other.get(i))) return;
            }
        }
        path.addAll(other.subList(index, other.size()));
        other.subList(index, other.size()).clear();
        if (other.isEmpty()) paths.remove(other);
    }

    void mix() {
        for (int i = 0; i < 200; i++) mutate();
    }

    int grade(int turns) {
        int[] hard = {2, 5, 14, 45, 140, 350};
        int threshold = hard[size - 5];
        if (turns >= threshold) return 2;
        if (turns >= Math.max(1, threshold / 6)) return 1;
        return 0;
    }

    boolean candidate() {
        mix();
        return partition() && solver.unique(terminal);
    }

    private boolean partition() {
        if (paths.size() != pairs) return false;
        Arrays.fill(terminal, -1);
        for (int i = 0; i < pairs; i++) {
            List<Integer> path = paths.get(i);
            if (path.size() < 3) return false;
            terminal[path.get(0)] = terminal[path.get(path.size() - 1)] = i;
        }
        return true;
    }
}
