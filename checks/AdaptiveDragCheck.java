package app.superflow;
import java.util.*;

public class AdaptiveDragCheck {
    private static Game game(int n) { return DragVisualCheck.game(n); }
    private static void start(Game g,int cell,long time){g.begin(cell);g.gesture.beginTimed(time);}
    private static void stroke(Game g,double x,double y,double xx,double yy,long t0,long t1,int samples){
        for(int i=1;i<=samples;i++){
            double a=(i-1)/(double)samples,b=i/(double)samples;
            DragTracker.traceTimed(g,x+(xx-x)*a,y+(yy-y)*a,x+(xx-x)*b,y+(yy-y)*b,
                    t0+Math.round((t1-t0)*b));
        }
    }
    public static void main(String[] args){
        Game slow=game(5),fast=game(5);
        for(Game g:new Game[]{slow,fast}){
            start(g,0,0);stroke(g,.5,.5,3.5,.5,0,300,1);
        }
        stroke(slow,3.5,.5,3.8,.5,300,520,1);
        stroke(fast,3.5,.5,3.8,.5,300,310,1);
        DragVisual a=DragVisual.at(slow,3.8,.5),b=DragVisual.at(fast,3.8,.5);
        assert a!=null&&b!=null&&a.x>b.x+.015&&a.x<4.12 : a.x+", "+b.x;
        assert !slow.connected(0)&&!fast.connected(0);
        assert slow.paths.get(0).equals(Arrays.asList(0,1,2,3));
        assert slow.completeAdjacentEndpoint(); slow.finish(false);
        assert slow.connected(0); slow.undo(); assert slow.paths.get(0).isEmpty();
        // Intentionally move away from the goal before release; no attraction
        // should pull the committed path across a side turn.
        DragTracker.traceTimed(fast,3.8,.5,3.5,1.5,400);
        assert !fast.completeAdjacentEndpoint()&&!fast.connected(0); fast.finish(true);

        Game g=game(5);DragVisualCheck.route(g,9,8,7);DragVisualCheck.route(g,0,1,6);
        start(g,6,1000);stroke(g,1.5,1.5,2.1,1.5,1000,1140,3);
        assert g.gesture.turningToward(true);
        // Oscillation across a few pixels must not switch the corner lock.
        double last=1.5;
        for(int i=0;i<8;i++){
            double y=i%2==0?1.54:1.46;
            DragTracker.traceTimed(g,2.1,last,2.1,y,1150+i*20); last=y;
            assert g.gesture.turningToward(true);
        }
        DragTracker.traceTimed(g,2.1,last,2.1,1.5,1310);
        DragVisual held=DragVisual.at(g,2.1,1.5);
        assert held!=null&&Math.abs(held.x-1.72)<.001;
        DragTracker.traceTimed(g,2.1,1.5,2.1,1.80,1460);
        DragVisual bend=DragVisual.at(g,2.1,1.8);
        assert g.gesture.turningToward(false)&&bend!=null&&bend.y>1.5&&Math.abs(bend.x-1.5)<.001;
        // Zero/backwards timestamps do not divide by zero or initiate a reset.
        DragTracker.traceTimed(g,2.1,1.8,2.1,1.81,1460);
        DragTracker.traceTimed(g,2.1,1.81,2.1,1.82,1450);
        DragVisual finite=DragVisual.at(g,2.1,1.82);
        assert finite!=null&&Float.isFinite(finite.x)&&Float.isFinite(finite.y);
        g.finish(true); assert g.paths.get(1).equals(Arrays.asList(9,8,7));
        assert !g.gesture.turningToward(false);

        // Physical path, legal cells, cancellation, and release geometry must
        // not depend on whether Android coalesced historical touch samples.
        Random random=new Random(67127);
        for(int trial=0;trial<120;trial++){
            int n=5+trial%6; Game coarse=game(n),fine=game(n);
            for(Game x:new Game[]{coarse,fine}){
                DragVisualCheck.route(x,n*2-1,n*2-2,n*2-3);start(x,0,0);
            }
            double px=.5,py=.5; long time=0;
            for(int leg=0;leg<8;leg++){
                double x=random.nextDouble()*(n+2)-1,y=random.nextDouble()*(n+2)-1;
                long end=time+30+random.nextInt(600);
                stroke(coarse,px,py,x,y,time,end,1);
                stroke(fine,px,py,x,y,time,end,25);
                assert coarse.paths.equals(fine.paths):trial+"/"+leg;
                assert coarse.paths.get(1).equals(Arrays.asList(n*2-1,n*2-2,n*2-3));
                px=x;py=y;time=end;
            }
            assert coarse.completeAdjacentEndpoint()==fine.completeAdjacentEndpoint();
            assert coarse.paths.equals(fine.paths);
            coarse.finish(true);fine.finish(true);
            assert coarse.paths.get(0).isEmpty()&&fine.paths.get(0).isEmpty();
        }
        System.out.println("Adaptive timed drag checks passed (120 coarse/fine traces)");
    }
}
