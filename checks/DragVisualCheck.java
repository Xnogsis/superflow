package app.superflow;
import java.util.*;

public class DragVisualCheck {
    static Game game() {
        List<List<Integer>> solution = new ArrayList<>();
        for (int row=0; row<5; row++) {
            List<Integer> line = new ArrayList<>();
            for (int col=0; col<5; col++) line.add(row*5+col);
            solution.add(line);
        }
        return new Game(new Puzzle(5, 5, solution));
    }
    static void expect(DragVisual tail, double x, double y, boolean shorten) {
        assert tail != null;
        assert Math.abs(tail.x-x)<.0001 && Math.abs(tail.y-y)<.0001 : tail.x+", "+tail.y;
        assert tail.shortenHead == shorten;
    }
    static void route(Game g, int... cells) {
        g.begin(cells[0]);
        for(int i=1;i<cells.length;i++) g.extend(cells[i]);
        g.finish(false);
    }
    public static void main(String[] args) {
        Game g = game(); g.begin(0);
        DragTracker.trace(g,.5,.5,.99,.5);
        expect(DragVisual.at(g,.99,.5),.99,.5,false);
        DragTracker.trace(g,.99,.5,1.01,.5);
        expect(DragVisual.at(g,1.01,.5),1.01,.5,true);
        // Continuous across tile boundary, not just a preview before a center snap.
        assert g.paths.get(0).equals(Arrays.asList(0,1));
        DragTracker.trace(g,1.01,.5,1.75,.5);
        expect(DragVisual.at(g,1.75,.5),1.75,.5,false);
        DragTracker.trace(g,1.75,.5,1.02,.5);
        expect(DragVisual.at(g,1.02,.5),1.02,.5,true);
        DragTracker.trace(g,1.02,.5,.98,.5);
        expect(DragVisual.at(g,.98,.5),.98,.5,false);
        assert g.paths.get(0).equals(Arrays.asList(0));
        g.finish(false); assert DragVisual.at(g,.98,.5)==null;
        assert g.paths.get(0).isEmpty();

        g=game(); g.begin(0);
        DragTracker.trace(g,.5,.5,1.5,.5);
        DragTracker.trace(g,1.5,.5,1.5,.99);
        expect(DragVisual.at(g,1.5,.99),1.5,.99,false);
        DragTracker.trace(g,1.5,.99,1.5,1.01);
        expect(DragVisual.at(g,1.5,1.01),1.5,1.01,true);
        assert g.paths.get(0).equals(Arrays.asList(0,1,6));
        g.finish(true); assert DragVisual.at(g,1.5,1.01)==null;
        assert g.paths.get(0).isEmpty();

        g=game(); route(g,9,8,7); route(g,0,1,6); g.begin(6);
        DragTracker.trace(g,1.5,1.5,1.99,1.5);
        assert DragVisual.at(g,1.99,1.5)==null;
        DragTracker.trace(g,1.99,1.5,2.1,1.5);
        assert DragVisual.at(g,2.1,1.5)==null;
        DragTracker.trace(g,2.1,1.5,2.15,2.3);
        assert g.paths.get(0).equals(Arrays.asList(0,1,6,11,12));
        assert g.paths.get(1).equals(Arrays.asList(9,8,7));
        expect(DragVisual.at(g,2.15,2.3),2.15,2.5,true);
        g.finish(false); assert DragVisual.at(g,2.15,2.3)==null;
        g.undo(); assert g.paths.get(0).equals(Arrays.asList(0,1,6));

        g=game(); g.begin(0);
        DragTracker.trace(g,.5,.5,3.1,-2);
        expect(DragVisual.at(g,3.1,-2),3.1,.5,true);
        DragTracker.trace(g,3.1,-2,3.8,-2);
        expect(DragVisual.at(g,3.8,-2),3.8,.5,false);
        DragTracker.trace(g,3.8,-2,4.05,-2);
        assert g.connected(0);
        expect(DragVisual.at(g,4.05,-2),4.05,.5,true);
        DragTracker.trace(g,4.05,-2,5,-2);
        assert g.connected(0) && DragVisual.at(g,5,-2)==null;
        g.finish(false);
        assert g.paths.get(0).equals(Arrays.asList(0,1,2,3,4));
        System.out.println("Smooth drag visual checks passed");
    }
}
