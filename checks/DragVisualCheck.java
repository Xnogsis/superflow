package app.superflow;
import java.util.*;

public class DragVisualCheck {
    static Game game(){return game(5);}
    static Game game(int n){
        List<List<Integer>> solution=new ArrayList<>();
        for(int row=0;row<n;row++){
            List<Integer> line=new ArrayList<>();for(int col=0;col<n;col++)line.add(row*n+col);solution.add(line);
        }
        return new Game(new Puzzle(n,n,solution));
    }
    static void expect(DragVisual tail,double x,double y,boolean shorten){
        assert tail!=null;
        assert Math.abs(tail.x-x)<.0001&&Math.abs(tail.y-y)<.0001:tail.x+", "+tail.y;
        assert tail.shortenHead==shorten;
    }
    static void route(Game g,int... cells){g.begin(cells[0]);for(int i=1;i<cells.length;i++)g.extend(cells[i]);g.finish(false);}
    static void path(Game g,Integer... expected){assert g.paths.get(0).equals(Arrays.asList(expected)):g.paths.get(0);}
    static void motion(Game g,double x,double y,double xx,double yy,int segments){
        double px=x,py=y;
        for(int i=1;i<=segments;i++){double nx=x+(xx-x)*i/segments,ny=y+(yy-y)*i/segments;DragTracker.trace(g,px,py,nx,ny);px=nx;py=ny;}
    }
    public static void main(String[] args){
        Game g=game();g.begin(0);
        DragTracker.trace(g,.5,.5,.99,.5);expect(DragVisual.at(g,.99,.5),.99,.5,false);
        DragTracker.trace(g,.99,.5,1.01,.5);expect(DragVisual.at(g,1.01,.5),1.01,.5,false);path(g,0);
        DragTracker.trace(g,1.01,.5,1.13,.5);expect(DragVisual.at(g,1.13,.5),1.13,.5,true);path(g,0,1);
        DragTracker.trace(g,1.13,.5,1.75,.5);expect(DragVisual.at(g,1.75,.5),1.75,.5,false);
        DragTracker.trace(g,1.75,.5,1.02,.5);expect(DragVisual.at(g,1.02,.5),1.02,.5,true);
        // Reverse jitter across nominal boundary doesn't repeatedly commit/retract.
        DragTracker.trace(g,1.02,.5,.98,.5);expect(DragVisual.at(g,.98,.5),.98,.5,true);path(g,0,1);
        DragTracker.trace(g,.98,.5,1.04,.5);path(g,0,1);
        DragTracker.trace(g,1.04,.5,.87,.5);expect(DragVisual.at(g,.87,.5),.87,.5,false);path(g,0);
        g.finish(false);assert DragVisual.at(g,.87,.5)==null;path(g);

        g=game();g.begin(0);
        DragTracker.trace(g,.5,.5,1.5,.5);
        DragTracker.trace(g,1.5,.5,1.5,.99);expect(DragVisual.at(g,1.5,.99),1.5,.99,false);
        DragTracker.trace(g,1.5,.99,1.5,1.01);expect(DragVisual.at(g,1.5,1.01),1.5,1.01,false);path(g,0,1);
        DragTracker.trace(g,1.5,1.01,1.5,1.13);expect(DragVisual.at(g,1.5,1.13),1.5,1.13,true);path(g,0,1,6);
        g.finish(true);assert DragVisual.at(g,1.5,1.13)==null;path(g);

        g=game();route(g,9,8,7);route(g,0,1,6);g.begin(6);
        DragTracker.trace(g,1.5,1.5,1.99,1.5);expect(DragVisual.at(g,1.99,1.5),1.72,1.5,false);
        DragTracker.trace(g,1.99,1.5,2.1,1.5);expect(DragVisual.at(g,2.1,1.5),1.72,1.5,false);path(g,0,1,6);
        // Perpendicular jitter next to a blocked pipe does not collapse the tip.
        DragTracker.trace(g,2.1,1.5,2.1,1.503);expect(DragVisual.at(g,2.1,1.503),1.72,1.5,false);
        DragTracker.trace(g,2.1,1.503,2.15,2.3);path(g,0,1,6,11,12);
        assert g.paths.get(1).equals(Arrays.asList(9,8,7));
        expect(DragVisual.at(g,2.15,2.3),2.15,2.5,true);
        g.finish(false);assert DragVisual.at(g,2.15,2.3)==null;g.undo();path(g,0,1,6);

        g=game();g.begin(0);
        DragTracker.trace(g,.5,.5,3.1,-2);expect(DragVisual.at(g,3.1,-2),3.1,.5,false);path(g,0,1,2);
        DragTracker.trace(g,3.1,-2,3.2,-2);expect(DragVisual.at(g,3.2,-2),3.2,.5,true);path(g,0,1,2,3);
        DragTracker.trace(g,3.2,-2,3.8,-2);expect(DragVisual.at(g,3.8,-2),3.8,.5,false);
        DragTracker.trace(g,3.8,-2,4.13,-2);assert g.connected(0);expect(DragVisual.at(g,4.13,-2),4.13,.5,true);
        DragTracker.trace(g,4.13,-2,5,-2);assert g.connected(0)&&DragVisual.at(g,5,-2)==null;
        g.finish(false);path(g,0,1,2,3,4);

        // Same geometry at low vs high input sampling yields exact same cells.
        Game coarse=game(10),fine=game(10);coarse.begin(0);fine.begin(0);
        motion(coarse,.5,.5,9.5,.5,1);motion(fine,.5,.5,9.5,.5,120);
        assert coarse.paths.equals(fine.paths)&&coarse.connected(0);assert coarse.paths.get(0).size()==10;
        motion(coarse,9.5,.5,.5,.5,1);motion(fine,9.5,.5,.5,.5,120);
        assert coarse.paths.equals(fine.paths);path(coarse,0);
        coarse.finish(true);fine.finish(true);
        coarse=game();fine=game();coarse.begin(0);fine.begin(0);
        motion(coarse,.5,.5,2.5,2.5,1);motion(fine,.5,.5,2.5,2.5,120);
        assert coarse.paths.equals(fine.paths);path(coarse,0,1,6,7,12);
        coarse.finish(true);fine.finish(true);
        // Near the nominal grid intersection, tiny two-axis variations can't
        // add unintended tiles. A deliberate turn subsequently does.
        g=game();g.begin(0);
        motion(g,.5,.5,1.05,1.05,20);path(g,0);
        DragTracker.trace(g,1.05,1.05,.96,1.04);path(g,0);
        DragTracker.trace(g,.96,1.04,1.04,.96);path(g,0);
        DragTracker.trace(g,1.04,.96,1.5,.5);path(g,0,1);
        DragTracker.trace(g,1.5,.5,1.5,1.5);path(g,0,1,6);
        g.finish(true);path(g);
        // Start a turn before the finger reaches the next center. The tip
        // must pass the actual corner continuously rather than freeze and snap.
        g=game();g.begin(0);
        DragTracker.trace(g,.5,.5,1.2,.5);
        expect(DragVisual.at(g,1.2,.5),1.2,.5,true);path(g,0,1);
        DragTracker.trace(g,1.2,.5,1.2,.65);
        DragVisual incoming=DragVisual.at(g,1.2,.65);
        assert incoming!=null && incoming.shortenHead && incoming.x>1.2 && incoming.x<1.5;
        DragTracker.trace(g,1.2,.65,1.2,.95);
        DragVisual turning=DragVisual.at(g,1.2,.95);
        assert turning!=null && !turning.shortenHead && Math.abs(turning.x-1.5)<.0001;
        DragTracker.trace(g,1.2,.95,1.2,1.119);
        DragVisual beforeTurn=DragVisual.at(g,1.2,1.119);path(g,0,1);
        DragTracker.trace(g,1.2,1.119,1.2,1.121);
        DragVisual afterTurn=DragVisual.at(g,1.2,1.121);path(g,0,1,6);
        assert Math.abs(beforeTurn.y-afterTurn.y)<.01 && Math.abs(beforeTurn.x-afterTurn.x)<.01;
        // The same early turn with extremely small samples still detects the
        // new direction and has the same visible tip and committed route.
        fine=game();fine.begin(0);
        motion(fine,.5,.5,1.2,.5,150);
        motion(fine,1.2,.5,1.2,1.119,200);
        DragVisual fineTip=DragVisual.at(fine,1.2,1.119);
        assert Math.abs(fineTip.y-beforeTurn.y)<.01 && Math.abs(fineTip.x-beforeTurn.x)<.01;
        motion(fine,1.2,1.119,1.2,1.121,20);
        assert fine.paths.equals(g.paths);
        g.finish(true);fine.finish(true);

        // Stress exact crossing invariance across varied board sizes, sample
        // rates, obstacles, diagonal strokes and off-grid motion.
        Random random=new Random(7432);
        for(int trial=0;trial<180;trial++){
            int n=5+trial%6;
            coarse=game(n);fine=game(n);
            // The second row is a foreign pipe, intentionally a barrier.
            route(coarse,n*2-1,n*2-2,n*2-3);
            route(fine,n*2-1,n*2-2,n*2-3);
            coarse.begin(0);fine.begin(0);
            double px=.5,py=.5;
            for(int leg=0;leg<8;leg++){
                double nx=random.nextDouble()*(n+2)-1,ny=random.nextDouble()*(n+2)-1;
                motion(coarse,px,py,nx,ny,1);motion(fine,px,py,nx,ny,25);
                px=nx;py=ny;
                assert coarse.paths.equals(fine.paths) : "Sample-dependent route in trial "+trial+" leg "+leg;
                assert coarse.paths.get(1).equals(Arrays.asList(n*2-1,n*2-2,n*2-3));
            }
            coarse.finish(true);fine.finish(true);
        }
        System.out.println("Smooth drag visual checks passed");
    }
}
