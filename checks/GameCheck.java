package app.superflow;

import java.util.*;

public class GameCheck {
    public static void main(String[] args) {
        int total = 0;
        for (int size = 5; size <= 10; size++) {
            for (int pairs = 3; pairs <= Math.min(10, size * size / 3); pairs++) {
                for (int difficulty = 0; difficulty < 3; difficulty++) {
                    for (int seed = 0; seed < 10; seed++) {
                        Puzzle puzzle = new Puzzle(size, pairs, difficulty, seed % 2 == 0, seed);
                        Game game = new Game(puzzle);
                        for (List<Integer> route : puzzle.solution) {
                            List<Integer> path = new ArrayList<>(route);
                            if (seed % 3 == 0) Collections.reverse(path);
                            game.begin(path.get(0));
                            for (int cell : path) game.extend(cell);
                            game.finish(false);
                        }
                        assert game.won() && game.moves == pairs;
                        game.undo();
                        assert !game.won();
                        game.hint();
                        assert game.won();
                        total++;
                    }
                }
            }
        }
        System.out.println(total + " puzzles solved");
    }
}
