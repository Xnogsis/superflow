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

    // Certified advanced reserve: {base seed (four mixing rounds), mutation seed}.
    // -1 means the unchanged base; each pool entry passes its exact tier gate.
    // Pools have distinct endpoint geometries modulo rotations, mirrors and color labels.
    private static final int[][][][] ADVANCED_RESERVE = {
        {{{1932, 33}, {1039, 37}, {1932, 44}, {1039, 69}, {1932, 19}, {771, -1}, {1158, 23}, {1039, 68}}, {{768, 44}, {1158, 82}, {1039, 52}, {1158, 19}, {1158, 54}, {1158, 29}, {768, 4}, {1158, 21}}}, // 8x8, 6 pairs
        {{{1273, 68}, {1522, -1}, {538, 55}, {885, -1}, {393, 38}, {538, -1}, {538, 58}, {292, 1}}, {{134, 5}, {134, 81}, {1522, 30}, {1273, 35}, {134, 29}, {134, 36}, {134, -1}, {1273, 51}}}, // 8x8, 7 pairs
        {{{1087, 78}, {1087, 116}, {1224, 66}, {1087, 76}, {1224, 101}, {1224, 114}, {1087, 110}, {1087, 4}}, {{1087, 24}, {1087, 75}, {1087, 56}, {1087, 33}, {1087, 113}, {1224, 18}, {1087, 47}, {1087, -1}}}, // 8x8, 8 pairs
        {{{1839, 57}, {1669, 73}, {1839, 5}, {1274, -1}, {1436, -1}, {1669, 60}, {308, 33}, {1795, 74}}, {{1752, 23}, {1795, 16}, {1839, 2}, {1752, 43}, {1752, 54}, {1839, 6}, {1752, 67}, {1752, 84}}}, // 9x9, 7 pairs
        {{{1335, 2}, {1770, -1}, {821, 71}, {1661, 49}, {940, 47}, {821, 84}, {940, 13}, {745, 34}}, {{940, -1}, {940, 42}, {940, 25}, {940, 1}, {940, 82}, {940, 26}, {821, 43}, {1661, 0}}}, // 9x9, 8 pairs
        {{{493, 77}, {1604, 21}, {493, 79}, {493, 85}, {1637, 7}, {1637, 5}, {1578, 49}, {493, 10}}, {{1637, -1}, {1637, 66}, {773, 52}, {1637, 26}, {1637, 69}, {493, 44}, {1637, 84}, {773, 23}}}, // 9x9, 9 pairs
        {{{68, 84}, {68, 54}, {68, 25}, {68, 36}, {1902, 41}, {1902, 48}, {68, 33}, {1462, 67}}, {{68, 0}, {68, 5}, {68, -1}, {68, 13}, {68, 17}, {68, 31}, {68, 40}, {68, 58}}}, // 10x10, 8 pairs
        {{{303, 11}, {510, 63}, {1739, -1}, {1739, 4}, {1739, 18}, {1739, 19}, {1531, 56}, {510, 13}}, {{485, 23}, {485, 14}, {485, 76}, {1739, 30}, {485, 47}, {485, 8}, {303, -1}, {303, 58}}}, // 10x10, 9 pairs
        {{{1558, 34}, {339, 82}, {1559, 3}, {1010, 35}, {1559, 87}, {1558, 74}, {1574, -1}, {1574, 6}}, {{1558, 17}, {731, 1}, {1558, 61}, {1558, 40}, {731, -1}, {731, 38}, {731, 42}, {1010, 42}}}, // 10x10, 10 pairs
    };

    private static int advancedIndex(int size, int pairs) {
        return (size - 8) * 3 + pairs - size + 2;
    }

    // Calibrated per size/pair configuration on 2,000 initial candidates each,
    // plus reserve mutations. Expert sits above measured ordinary Hard medians;
    // Master is a distinct raw-search range, with stronger human deduction gates.
    static int expertThreshold(int size, int pairs) {
        return new int[]{170, 120, 90, 500, 420, 280, 900, 850, 850}[advancedIndex(size, pairs)];
    }

    static int masterThreshold(int size, int pairs) {
        return new int[]{320, 220, 135, 900, 700, 420, 1400, 1500, 1500}[advancedIndex(size, pairs)];
    }

    // Pure tier classifier for measured endpoints. A raw search cost alone never qualifies.
    static int advancedGrade(int size, int pairs, int wrongTurns, HumanDifficulty human) {
        int area = size * size;
        if (wrongTurns >= masterThreshold(size, pairs)) {
            int minimum = size == 10 && pairs == 10 ? 85 : 75;
            return human.probeCells * 100 >= area * minimum && human.probePairs * 100 >= pairs * minimum ? 4 : -1;
        }
        int minimum = size == 10 ? 70 : 65;
        return wrongTurns >= expertThreshold(size, pairs) && human.probeCells * 100 >= area * minimum
                && human.probePairs * 100 >= pairs * minimum ? 3 : -1;
    }

    private int advancedGrade() {
        if (!solver.unique(terminal)) return -1;
        int wrong = solver.difficulty();
        if (solver.solutions != 1 || solver.visits > 30000 || wrong < expertThreshold(size, pairs)) return -1;
        return advancedGrade(size, pairs, wrong, HumanDifficulty.assess(size, terminal));
    }

    static int advancedReserveCount(int size, int pairs, int mode) {
        return ADVANCED_RESERVE[(size - 8) * 3 + pairs - size + 2][mode - 3].length;
    }

    // Package-visible for checking every certified fallback, not just sampled user seeds.
    static Generator advancedReserve(int size, int pairs, int mode, int index) {
        if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException();
        int[] entry = ADVANCED_RESERVE[(size - 8) * 3 + pairs - size + 2][mode - 3][index];
        Generator reserve = new Generator(size, pairs, entry[0]);
        for (int i = 0; i < 4; i++) reserve.mix();
        if (!reserve.partition()) throw new IllegalStateException("Invalid advanced base");
        if (entry[1] >= 0) reserve = mutateAdvanced(reserve, entry[1]);
        if (!reserve.partition() || reserve.advancedGrade() != mode)
            throw new IllegalStateException("Invalid advanced reserve");
        return reserve;
    }

    private static Generator advanced(int size, int pairs, int mode, long seed) {
        // Mix all seed bits before choosing a reserve: adjacent campaign seeds
        // otherwise select highly correlated first choices in java.util.Random.
        long mixed = seed;
        mixed = (mixed ^ (mixed >>> 30)) * 0xbf58476d1ce4e5b9L;
        mixed = (mixed ^ (mixed >>> 27)) * 0x94d049bb133111ebL;
        Random choice = new Random(mixed ^ (mixed >>> 31));
        Generator reserve = advancedReserve(size, pairs, mode, choice.nextInt(advancedReserveCount(size, pairs, mode)));
        // Try seed-dependent new geometries and transformed layouts. Do not relax the
        // requested tier if none qualifies within the fixed work/attempt budget.
        int work = reserve.solver.work;
        for (int attempt = 0; attempt < 12 && work < 100000; attempt++) {
            if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException();
            Generator candidate = mutateAdvanced(reserve, choice.nextLong());
            if (!candidate.partition() || sameEndpoints(candidate.terminal, reserve.terminal)) continue;
            int grade = candidate.advancedGrade();
            work += candidate.solver.work;
            if (grade == mode) return candidate;
        }
        // Rotate or mirror and re-color the certified board using the seed, but only
        // if the bounded uniqueness/search checks still classify that exact layout.
        // (Human deductions are invariant under symmetry, raw search order isn't.)
        if (work < 100000) {
            Generator transformed = transformAdvanced(reserve, choice.nextLong());
            if (transformed.partition() && transformed.advancedGrade() == mode) return transformed;
        }
        return reserve;
    }

    private static Generator mutateAdvanced(Generator base, long seed) {
        Generator variant = new Generator(base.size, base.pairs, seed);
        variant.paths.clear();
        for (List<Integer> path : base.paths) variant.paths.add(new ArrayList<>(path));
        int steps = 3 + variant.random.nextInt(20);
        for (int i = 0; i < steps; i++) variant.mutate();
        return variant;
    }

    private static boolean sameEndpoints(int[] a, int[] b) {
        // Ignore a mere color-label permutation in the candidate mutation.
        for (int cell = 0; cell < a.length; cell++) {
            if ((a[cell] < 0) != (b[cell] < 0)) return false;
            if (a[cell] >= 0) {
                for (int other = cell + 1; other < a.length; other++) {
                    if ((a[other] == a[cell]) != (b[other] == b[cell])) return false;
                }
            }
        }
        return true;
    }

    private static Generator transformAdvanced(Generator base, long seed) {
        Generator transformed = new Generator(base.size, base.pairs, seed);
        int symmetry = transformed.random.nextInt(8), n = base.size;
        transformed.paths.clear();
        for (List<Integer> path : base.paths) {
            List<Integer> route = new ArrayList<>();
            for (int cell : path) {
                int row = cell / n, col = cell % n;
                if ((symmetry & 4) != 0) col = n - 1 - col;
                for (int i = 0; i < (symmetry & 3); i++) {
                    int old = row; row = col; col = n - 1 - old;
                }
                route.add(row * n + col);
            }
            transformed.paths.add(route);
        }
        Collections.shuffle(transformed.paths, transformed.random);
        return transformed;
    }

    static Generator generate(int size, int pairs, int mode, long seed) {
        if (mode == PlayRequest.MAX) return SparseGenerator.generateAdvanced(size,pairs,seed);
        if (SparseGenerator.supports(size, pairs, mode)) return SparseGenerator.generate(size, pairs, mode, seed);
        if (size < 5 || size > 10 || pairs < size - 2 || pairs > size || mode < 0 || mode > 4 || (mode > 2 && size < 8))
            throw new IllegalArgumentException();
        if (mode > 2) return advanced(size, pairs, mode, seed);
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
