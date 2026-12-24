package app.superflow;

import java.util.*;

public class GameCheck {
    static int checked;

    static int check(int size, int pairs, int mode, long seed) {
        Puzzle puzzle = new Puzzle(size, pairs, mode, seed);
        Puzzle restored = new Puzzle(size, pairs, puzzle.solution);
        assert Arrays.equals(restored.terminal, puzzle.terminal);
        Solver solver = new Solver(size, pairs);
        assert solver.unique(puzzle.terminal);
        int cost = solver.difficulty();
        assert new Generator(size, pairs, seed).grade(cost) == mode;
        Game game = new Game(puzzle);
        for (List<Integer> route : puzzle.solution) {
            List<Integer> path = new ArrayList<>(route);
            if (seed % 2 == 0) Collections.reverse(path);
            game.begin(path.get(0));
            for (int cell : path) game.extend(cell);
            game.finish(false);
        }
        assert game.won() && game.moves == pairs;
        game.undo();
        assert !game.won();
        int color = game.hintColor();
        int[] nudge = game.nudge(color);
        assert puzzle.distance(nudge[0], nudge[1]) == 1;
        assert puzzle.solution.get(color).containsAll(Arrays.asList(nudge[0], nudge[1]));
        assert !game.won();
        game.reveal(color);
        assert game.won();
        checked++;
        return cost;
    }

    public static void main(String[] args) {
        // The reported 10x10 has a 40-cell solution.
        int[] old = new int[100];
        Arrays.fill(old, -1);
        int[] endpoints = {39, 46, 20, 25, 26, 29, 75, 97, 47, 67, 90, 96, 30, 80, 68, 76};
        for (int i = 0; i < endpoints.length; i++) old[endpoints[i]] = i / 2;
        assert !new Solver(10, 8).unique(old);
        System.out.println("Reported seed, Hard: " + check(10, 8, 2, 355199904) + " failed branches");
        for (int n = 5; n <= 10; n++) {
            for (int k = n - 2; k <= n; k++) {
                for (int grade = 0; grade < 3; grade++) {
                    int sum = 0;
                    for (int seed = 0; seed < 5; seed++) sum += check(n, k, grade, seed);
                    System.out.printf("%dx%d %d pairs mode %d: %.1f failed branches%n", n, n, k, grade, sum / 5.0);
                }
            }
        }
        for (int level = 1; level <= 60; level++) {
            int size = 5 + (level - 1) / 10;
            int mode = (level - 1) % 10 / 4;
            check(size, size - mode, mode, level);
        }
        System.out.println(checked + " boards verified");
    }
}
