package app.superflow;

/** Visual-only catch-up for sudden multi-cell additions after tiny touch motion. */
final class DragInk {
    private static final long DURATION_MS = 42;
    private double displayed, startLength;
    private long started;
    private boolean initialized, animating;
    void reset() { initialized=false; animating=false; displayed=0; }
    double length(){return displayed;}
    boolean animating(){return animating;}

    double update(double desired, boolean prefix, boolean sharedTip, boolean multiCell,
                  double fingerMotion, long now) {
        if (!initialized || !prefix || !sharedTip || desired < displayed || fingerMotion > .25) {
            initialized=true; animating=false;
            return displayed=desired;
        }
        if (!animating && multiCell && desired-displayed > .35) {
            started=now;
            startLength=displayed;
            animating=true;
        }
        if (!animating) return displayed=desired;
        double t=Math.max(0,Math.min(1,(now-started)/(double)DURATION_MS));
        displayed=Math.min(desired,Math.max(displayed,startLength+(desired-startLength)*t));
        if(t==1 || desired-displayed<.005) {
            animating=false;
            displayed=desired;
        }
        return displayed;
    }
}
