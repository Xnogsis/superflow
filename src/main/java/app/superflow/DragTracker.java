package app.superflow;

/** Exact grid-crossing traversal with a sticky 0.12-cell boundary in each axis. */
final class DragTracker {
    static final double HYSTERESIS = .12;
    private static final double EPS = 1e-8;
    private int row = -1, col = -1, axis, motionAxis;
    private double lastX, lastY, intentX, intentY, rawX, rawY;
    private final double[] cuts = new double[4];

    void reset() { row = col = -1; axis = motionAxis = 0; }
    boolean prefersHorizontal() { return axis != 2; }
    // Use the actual projected tile rather than the hysteretic lane on release.
    int releaseCell(int size) { return row < 0 ? -1 : (int) lastY * size + (int) lastX; }
    boolean turningToward(boolean horizontal) { return motionAxis == (horizontal ? 1 : 2); }

    static double project(double value, int size) {
        return Math.max(0, Math.min(Math.nextDown((double) size), value));
    }

    static void trace(Game game, double fromX, double fromY, double toX, double toY) {
        game.gesture.advance(game, fromX, fromY, toX, toY);
    }

    private void advance(Game game, double fromX, double fromY, double toX, double toY) {
        if (game.dragColor() < 0 || !Double.isFinite(fromX) || !Double.isFinite(fromY)
                || !Double.isFinite(toX) || !Double.isFinite(toY)) return;
        int n = game.puzzle.size;
        if (row < 0) {
            rawX = fromX; rawY = fromY;
            lastX = intentX = project(fromX, n); lastY = intentY = project(fromY, n);
            col = (int) lastX; row = (int) lastY;
        }
        // Clamping an outside swipe bends its projection at the board edges.
        // Split at exact edge crossings so a fast event still traces the same
        // boundary path as many finely sampled events.
        double rawDx = toX - rawX, rawDy = toY - rawY;
        int count = 0;
        if (Math.abs(rawDx) > EPS) {
            double t = -rawX/rawDx;
            if (t > EPS && t < 1-EPS) cuts[count++] = t;
            t = (n-rawX)/rawDx;
            if (t > EPS && t < 1-EPS) cuts[count++] = t;
        }
        if (Math.abs(rawDy) > EPS) {
            double t = -rawY/rawDy;
            if (t > EPS && t < 1-EPS) cuts[count++] = t;
            t = (n-rawY)/rawDy;
            if (t > EPS && t < 1-EPS) cuts[count++] = t;
        }
        java.util.Arrays.sort(cuts,0,count);
        for (int i=0;i<count;i++)
            advanceProjected(game,n,project(rawX+rawDx*cuts[i],n),project(rawY+rawDy*cuts[i],n));
        advanceProjected(game,n,project(toX,n),project(toY,n));
        rawX=toX; rawY=toY;
    }

    private void advanceProjected(Game game,int n,double endX,double endY) {
        double x = lastX, y = lastY;
        double dx = endX - x, dy = endY - y;
        // Accumulate subpixel samples until motion is meaningful, rather than
        // requiring a minimum movement in each individual MotionEvent.
        double ix = endX - intentX, iy = endY - intentY;
        if (Math.max(Math.abs(ix), Math.abs(iy)) > .015) {
            if (Math.abs(ix) > 1.3*Math.abs(iy)) motionAxis = 1;
            else if (Math.abs(iy) > 1.3*Math.abs(ix)) motionAxis = 2;
            intentX = endX; intentY = endY;
        }
        int sx = dx > EPS ? 1 : dx < -EPS ? -1 : 0;
        int sy = dy > EPS ? 1 : dy < -EPS ? -1 : 0;
        // Each iteration crosses a row or column threshold; at most 2*n on a
        // straight segment. Lane state persists across historical MotionEvents.
        for (int i = 0; i < 2*n+2; i++) {
            double tx = sx == 1 && col < n-1 ? (col+1+HYSTERESIS-x)/dx
                    : sx == -1 && col > 0 ? (col-HYSTERESIS-x)/dx : Double.POSITIVE_INFINITY;
            double ty = sy == 1 && row < n-1 ? (row+1+HYSTERESIS-y)/dy
                    : sy == -1 && row > 0 ? (row-HYSTERESIS-y)/dy : Double.POSITIVE_INFINITY;
            double t = Math.min(tx, ty);
            if (t > 1+EPS || !Double.isFinite(t)) break;
            boolean crossX = tx <= t+EPS, crossY = ty <= t+EPS;
            boolean horizontal = crossX && (!crossY || (axis != 0 ? axis == 1 : Math.abs(dx) >= Math.abs(dy)));
            if(crossX) col += sx;
            if(crossY) row += sy;
            game.dragTo(row*n+col, horizontal);
            axis = horizontal ? 1 : 2;
        }
        lastX = endX; lastY = endY;
    }
}
