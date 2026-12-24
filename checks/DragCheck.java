package app.superflow;

import java.util.*;

/** Regression checks exercise the same dragTo path used by Board touch samples. */
public class DragCheck {
    private static Game game() {
        List<List<Integer>> solution = new ArrayList<>();
        for (int row = 0; row < 5; row++) {
            List<Integer> line = new ArrayList<>();
            for (int col = 0; col < 5; col++) line.add(5 * row + col);
            solution.add(line);
        }
        return new Game(new Puzzle(5, 5, solution));
    }

    private static void route(Game game, int... cells) {
        game.begin(cells[0]);
        for (int i = 1; i < cells.length; i++) game.extend(cells[i]);
        game.finish(false);
    }

    private static void expect(Game game, int color, Integer... cells) {
        assert game.paths.get(color).equals(Arrays.asList(cells)) : game.paths.get(color);
    }

    public static void main(String[] args) {
        Game game = game();
        route(game, 9, 8, 7);
        route(game, 0, 1, 6);
        game.begin(6);
        game.dragTo(7, true); // A sample on the blocking pipe must not cut it.
        expect(game, 0, 0, 1, 6);
        game.dragTo(12, true); // Horizontal bend blocked; use vertical bend.
        expect(game, 0, 0, 1, 6, 11, 12);
        expect(game, 1, 9, 8, 7);
        game.dragTo(6, true); // Diagonal backtracking follows the prior bend.
        expect(game, 0, 0, 1, 6);
        game.dragTo(12, true);
        game.finish(false);
        game.undo();
        expect(game, 0, 0, 1, 6);
        expect(game, 1, 9, 8, 7);

        game = game();
        route(game, 10, 11);
        game.begin(0);
        game.dragTo(1, true);
        game.dragTo(6, false);
        game.dragTo(12, false); // Vertical preferred but blocked: horizontal bend.
        expect(game, 0, 0, 1, 6, 7, 12);
        expect(game, 2, 10, 11);
        game.finish(false);

        game = game();
        route(game, 9, 8, 7);
        route(game, 10, 11);
        game.begin(0);
        game.dragTo(1, true);
        game.dragTo(6, false);
        game.dragTo(12, true); // Both bends blocked, stay put.
        game.dragTo(8, true); // Longer jumps cannot tunnel through the obstacle.
        game.dragTo(-1, true);
        game.dragTo(25, true);
        expect(game, 0, 0, 1, 6);
        expect(game, 1, 9, 8, 7);
        expect(game, 2, 10, 11);
        game.finish(false);

        game = game();
        route(game, 9, 8, 7);
        game.begin(0);
        game.dragTo(1, true);
        game.dragTo(7, true); // Destination occupied by another pipe.
        expect(game, 0, 0, 1);
        expect(game, 1, 9, 8, 7);
        game.dragTo(5, true); // Other color endpoint.
        expect(game, 0, 0, 1);

        game = game();
        route(game, 0, 1, 2, 3, 8);
        game.begin(8);
        game.dragTo(4, true); // Diagonal to matching endpoint.
        expect(game, 0, 0, 1, 2, 3, 4);
        assert game.connected(0);
        game.dragTo(9, false); // Cannot continue through endpoint or cut another dot.
        expect(game, 0, 0, 1, 2, 3, 4);
        game.finish(false);
        assert game.connected(0);
        System.out.println("Drag checks passed");
    }
}
