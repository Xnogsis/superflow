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
        assertValid(game);
    }

    private static void assertValid(Game game) {
        Set<Integer> used = new HashSet<>();
        for (int color = 0; color < game.paths.size(); color++) {
            List<Integer> route = game.paths.get(color);
            for (int i = 0; i < route.size(); i++) {
                int cell = route.get(i);
                assert cell >= 0 && cell < game.puzzle.terminal.length;
                assert used.add(cell) : "Repeated or overlapping cell " + cell;
                int terminal = game.puzzle.terminal[cell];
                assert terminal < 0 || terminal == color : "Foreign endpoint " + cell;
                assert terminal < 0 || i == 0 || i == route.size() - 1;
                assert i == 0 || game.puzzle.distance(route.get(i - 1), cell) == 1;
            }
        }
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
        // Real Board.trace entry path: cross a single blocked sample and catch
        // up around the lower side without altering the blocking pipe.
        game = game();
        route(game, 9, 8, 7, 12);
        route(game, 0, 1, 6, 11);
        game.begin(11);
        DragTracker.trace(game, 1.5, 2.5, 3.5, 2.5);
        expect(game, 0, 0, 1, 6, 11, 16, 17, 18, 13);
        expect(game, 1, 9, 8, 7, 12);
        game.finish(false);
        game.undo();
        expect(game, 0, 0, 1, 6, 11);
        expect(game, 1, 9, 8, 7, 12);

        // Multiple blocked samples hold the head; a reachable later sample
        // resumes the same drag, and cancellation restores the pre-swipe path.
        game = game();
        route(game, 9, 8, 7, 12, 13);
        route(game, 0, 1, 6, 11);
        game.begin(11);
        DragTracker.trace(game, 1.5, 2.5, 4.5, 2.5);
        expect(game, 0, 0, 1, 6, 11);
        DragTracker.trace(game, 4.5, 2.5, 3.5, 3.5);
        expect(game, 0, 0, 1, 6, 11, 16, 17, 18);
        expect(game, 1, 9, 8, 7, 12, 13);
        game.finish(true);
        expect(game, 0, 0, 1, 6, 11);
        expect(game, 1, 9, 8, 7, 12, 13);

        // A drag continues along a projected exterior edge and then re-enters
        // the board without a new gesture; reversing along it retraces the line.
        game = game();
        game.begin(0);
        DragTracker.trace(game, .5, .5, .5, -2.0);
        DragTracker.trace(game, .5, -2.0, 3.5, -3.0);
        expect(game, 0, 0, 1, 2, 3);
        DragTracker.trace(game, 3.5, -3.0, 3.5, 1.5);
        expect(game, 0, 0, 1, 2, 3, 8);
        DragTracker.trace(game, 3.5, 1.5, 3.5, -1.0);
        DragTracker.trace(game, 3.5, -1.0, 1.5, -1.0);
        expect(game, 0, 0, 1);
        game.finish(true);
        expect(game, 0);

        // Reaching the far outside edge can finish at the intended same-color
        // dot, but never jump through that dot or continue into another pipe.
        game = game();
        game.begin(0);
        DragTracker.trace(game, .5, .5, 9, -.5);
        expect(game, 0, 0, 1, 2, 3, 4);
        DragTracker.trace(game, 9, -.5, 9, 3.5);
        expect(game, 0, 0, 1, 2, 3, 4);
        assert game.connected(0);
        game.finish(false);
        game.undo();
        expect(game, 0);

        // A solid barrier has no valid route. The original gesture nevertheless
        // recovers as soon as it returns to a reachable open square.
        game = game();
        route(game, 9, 8, 7, 12, 17, 22, 21, 20); // Stop before another dot.
        route(game, 0, 1, 6, 11);
        game.begin(11);
        DragTracker.trace(game, 1.5, 2.5, 3.5, 2.5);
        expect(game, 0, 0, 1, 6, 11);
        DragTracker.trace(game, 3.5, 2.5, 1.5, 3.5);
        expect(game, 0, 0, 1, 6, 11, 16);
        game.finish(false);
        game.undo();
        expect(game, 0, 0, 1, 6, 11);

        // Stress the exact projected sample entry point with deterministic
        // reversals and long off-board excursions; no swipe may cut another pipe.
        game = game();
        route(game, 9, 8, 7, 12, 17);
        game.begin(0);
        game.dragTo(23, true); // Distant target cannot auto-route a puzzle.
        expect(game, 0, 0);
        Random random = new Random(122);
        double fromX = .5, fromY = .5;
        for (int i = 0; i < 200; i++) {
            double toX = random.nextDouble() * 9 - 2;
            double toY = random.nextDouble() * 9 - 2;
            DragTracker.trace(game, fromX, fromY, toX, toY);
            expect(game, 1, 9, 8, 7, 12, 17);
            fromX = toX;
            fromY = toY;
        }
        game.finish(true);
        expect(game, 0);
        expect(game, 1, 9, 8, 7, 12, 17);

        System.out.println("Drag checks passed");
    }
}
