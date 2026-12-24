package app.superflow;

/** Convert an active swipe to closely spaced cells, including outside-grid motion. */
final class DragTracker {
    private static double project(double value, int size) {
        return Math.max(0, Math.min(Math.nextDown((double) size), value));
    }

    static void trace(Game game, double fromX, double fromY, double toX, double toY) {
        int n = game.puzzle.size;
        // Project both ends before interpolation: swiping along the outside edge
        // moves along the nearest board edge; re-entering continues the same drag.
        fromX = project(fromX, n);
        fromY = project(fromY, n);
        toX = project(toX, n);
        toY = project(toY, n);
        double dx = toX - fromX, dy = toY - fromY;
        int steps = (int) (Math.max(Math.abs(dx), Math.abs(dy)) * 4) + 1;
        int lastCell = -1;
        for (int i = 1; i <= steps; i++) {
            int col = (int) project(fromX + dx * i / steps, n);
            int row = (int) project(fromY + dy * i / steps, n);
            int cell = row * n + col;
            if (cell != lastCell) game.dragTo(cell, Math.abs(dx) >= Math.abs(dy));
            lastCell = cell;
        }
    }
}
