package app.superflow;

import java.util.List;

/** The non-persistent pipe tip at the continuous finger position. */
final class DragVisual {
    final int color;
    final float x, y;
    final boolean shortenHead;

    private DragVisual(int color, double x, double y, boolean shortenHead) {
        this.color = color; this.x = (float) x; this.y = (float) y; this.shortenHead = shortenHead;
    }

    static DragVisual at(Game game, double fingerX, double fingerY) {
        int color = game.dragColor();
        if (color < 0 || !Double.isFinite(fingerX) || !Double.isFinite(fingerY)) return null;
        List<Integer> path = game.paths.get(color);
        if (path.isEmpty()) return null;
        int n = game.puzzle.size, head = path.get(path.size() - 1);
        fingerX = project(fingerX, n); fingerY = project(fingerY, n);
        // A blocked or distant finger position must not draw through obstacles.
        if ((int) fingerY * n + (int) fingerX != head) return null;
        double cx = head % n + .5, cy = head / n + .5;
        double dx = fingerX - cx, dy = fingerY - cy;
        // Complete the incoming segment smoothly before turning to another axis
        // when a diagonal touch enters a cell before reaching its center.
        if (path.size() > 1) {
            int previous = path.get(path.size() - 2);
            if (dx * (head % n - previous % n) < -.001)
                return along(game, color, path, head, cx, cy, dx, dy, true);
            if (dy * (head / n - previous / n) < -.001)
                return along(game, color, path, head, cx, cy, dx, dy, false);
        }
        boolean horizontal = Math.abs(dx) >= Math.abs(dy);
        DragVisual primary = along(game, color, path, head, cx, cy, dx, dy, horizontal);
        return primary != null ? primary : along(game, color, path, head, cx, cy, dx, dy, !horizontal);
    }

    private static DragVisual along(Game game, int color, List<Integer> path, int head,
                                    double cx, double cy, double dx, double dy, boolean horizontal) {
        double delta = horizontal ? dx : dy;
        if (Math.abs(delta) < .001) return null;
        int n = game.puzzle.size, row = head / n, col = head % n;
        int step = delta > 0 ? 1 : -1;
        if (horizontal) col += step; else row += step;
        if (row < 0 || col < 0 || row >= n || col >= n) return null;
        int toward = row * n + col;
        // On entering a new cell, the committed head is ahead of the finger.
        // Shorten its incoming segment until the finger reaches the cell center.
        boolean shorten = path.size() > 1 && path.get(path.size() - 2) == toward;
        if (!shorten && !game.dragPreviewAllowed(toward)) return null;
        return new DragVisual(color, cx + (horizontal ? delta : 0), cy + (horizontal ? 0 : delta), shorten);
    }

    private static double project(double value, int n) {
        return Math.max(0, Math.min(Math.nextDown((double) n), value));
    }
}
