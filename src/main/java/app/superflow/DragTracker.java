package app.superflow;

/** Exact grid-crossing traversal with a sticky 0.12-cell boundary in each axis. */
final class DragTracker {
    static final double HYSTERESIS = .12;
    private static final double EPS = 1e-8;
    private int row = -1, col = -1, axis, motionAxis;
    private double lastX, lastY, intentX, intentY, rawX, rawY;
    private final double[] cuts = new double[4];
    // Timestamped input intent controls the visible tip, never the exact DDA
    // crossings or saved path. Speeds are measured in grid cells per second.
    private boolean timed;
    private long sampleTime;
    private int visualAxis;
    private double velocityX, velocityY, travelX, travelY;

    void reset() {
        row = col = -1; axis = motionAxis = visualAxis = 0;
        timed = false; sampleTime = 0;
        velocityX = velocityY = travelX = travelY = 0;
    }
    void beginTimed(long eventTime) { timed=true; sampleTime=eventTime; }
    boolean prefersHorizontal() { return axis != 2; }
    // Use the actual projected tile rather than the hysteretic lane on release.
    int releaseCell(int size) { return row < 0 ? -1 : (int) lastY * size + (int) lastX; }
    boolean turningToward(boolean horizontal) {
        return (timed ? visualAxis : motionAxis) == (horizontal ? 1 : 2);
    }

    private static double unit(double v) { return Math.max(0,Math.min(1,v)); }
    private double speed() { return Math.hypot(velocityX,velocityY); }
    private double fast() { return unit((speed()-2)/8); }

    // Resist noisy diagonal axis switches at slow speed but respond quickly
    // to deliberate sweeps. Net travel, not event count, establishes intent.
    boolean visualHorizontal(double dx,double dy) {
        double margin=timed?.18:.14;
        if(Math.abs(Math.abs(dx)-Math.abs(dy))<margin)
            return timed&&visualAxis!=0?visualAxis==1:prefersHorizontal();
        return Math.abs(dx)>Math.abs(dy);
    }

    private void observe(double dx,double dy,long now) {
        if(now>sampleTime){
            long elapsed=now-sampleTime;
            double alpha=-Math.expm1(-elapsed/40.0);
            velocityX+=(dx*1000/elapsed-velocityX)*alpha;
            velocityY+=(dy*1000/elapsed-velocityY)*alpha;
            sampleTime=now;
        }
        travelX+=dx; travelY+=dy;
        double fast=fast(), ax=Math.abs(travelX), ay=Math.abs(travelY);
        double minimum=.105-.060*fast, ratio=1.55-.30*fast;
        if(Math.max(ax,ay)>=minimum && (ax>ratio*ay || ay>ratio*ax)){
            visualAxis=ax>ay?1:2;
            travelX=travelY=0;
        }else if(Math.max(ax,ay)>.28){
            // A balanced diagonal is ambiguous rather than an axis change.
            travelX*=.5; travelY*=.5;
        }
    }

    // Gentle, speed-sensitive attraction toward a legal matching end dot.
    // It fades in/out within the current cell and is exactly zero at the DDA
    // transition. A reversal or transverse swipe receives no attraction.
    double endpointLead(double along,double across,boolean horizontal) {
        if(!timed || !turningToward(horizontal))return along;
        double direction=Math.signum(along);
        double forward=(horizontal?velocityX:velocityY)*direction;
        if(forward<=0)return along;
        double a=Math.abs(along), t=(a-.18)/(.5+HYSTERESIS-.18);
        if(t<=0||t>=1)return along;
        double weight=unit(1-Math.abs(across)/.28)*unit(forward/.9)*unit(1-speed()/14);
        return direction*(a+.085*4*t*(1-t)*weight);
    }

    static double project(double value, int size) {
        return Math.max(0, Math.min(Math.nextDown((double) size), value));
    }

    static void trace(Game game, double fromX, double fromY, double toX, double toY) {
        game.gesture.advance(game, fromX, fromY, toX, toY);
    }

    static void traceTimed(Game game,double fromX,double fromY,double toX,double toY,long eventTime) {
        DragTracker tracker=game.gesture;
        if(game.dragColor()<0 || !Double.isFinite(fromX)||!Double.isFinite(fromY)
                ||!Double.isFinite(toX)||!Double.isFinite(toY))return;
        if(!tracker.timed)tracker.beginTimed(eventTime);
        int n=game.puzzle.size;
        tracker.advance(game,fromX,fromY,toX,toY);
        // Use projected coordinates so an outward motion at a board edge
        // cannot dominate the visual direction along the reachable edge.
        tracker.observe(project(toX,n)-project(fromX,n),project(toY,n)-project(fromY,n),eventTime);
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
