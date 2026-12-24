package app.superflow;
import java.util.*;

public class ForcedEndpointCheck {
    static List<Integer> cells(Integer... cells) { return Arrays.asList(cells); }
    static Game rows() {
        List<List<Integer>> solution=new ArrayList<>();
        for(int row=0;row<5;row++)solution.add(cells(row*5,row*5+1,row*5+2,row*5+3,row*5+4));
        return new Game(new Puzzle(5,5,solution));
    }
    static void route(Game game,List<Integer> path) {
        game.begin(path.get(0));
        for(int i=1;i<path.size();i++)game.extend(path.get(i));
        game.finish(false);
    }
    static void expect(Game g,int color,Integer... path){ assert g.paths.get(color).equals(cells(path)):g.paths.get(color); }
    public static void main(String[] args){
        // Exact screenshot: all other pipes placed, yellow head 9 has occupied
        // neighbors 3 (blue), 8 (teal), 15 (previous); goal 10 is sole forward.
        List<List<Integer>> screenshot=Arrays.asList(cells(11,5,4,3,2,1,0,6,12,18,24,25,26,20,21,22,28),
                cells(8,7,13,19),cells(14,15,9,10),cells(16,17,23),cells(27,33,34,35,29),cells(30,31,32));
        Game g=new Game(new Puzzle(6,6,screenshot));
        for(int color=0;color<screenshot.size();color++)if(color!=2)route(g,screenshot.get(color));
        int moves=g.moves;
        g.begin(14);
        DragTracker.trace(g,2.5,2.5,3.5,2.5);
        DragTracker.trace(g,3.5,2.5,3.5,1.5);
        expect(g,2,14,15,9); assert !g.connected(2) && !g.won();
        DragTracker.trace(g,3.5,1.5,3.5,1.5); // same-cell release sample
        DragHaptics.State before=DragHaptics.capture(g);
        assert g.completeAdjacentEndpoint();
        expect(g,2,14,15,9,10); assert g.won();
        assert new DragHaptics(1).transition(before,DragHaptics.capture(g),1000)==DragHaptics.CONNECT;
        assert !g.completeAdjacentEndpoint();
        g.finish(false); assert g.moves==moves+1;
        g.undo(); assert g.moves==moves && !g.won(); expect(g,2);
        for(int color=0;color<screenshot.size();color++)if(color!=2)assert g.paths.get(color).equals(screenshot.get(color));

        // A free forward neighbor no longer prevents adjacent completion.
        g=rows(); g.begin(0); DragTracker.trace(g,.5,.5,3.5,.5);
        assert g.completeAdjacentEndpoint(); expect(g,0,0,1,2,3,4); g.finish(false);

        // No tap, no backtrack auto-completion, and no canceled gesture commits.
        g=rows(); route(g,cells(9,8)); route(g,cells(0,1,2,3));
        g.begin(3); DragTracker.trace(g,3.5,.5,3.5,.5);
        assert !g.completeAdjacentEndpoint(); g.finish(false); expect(g,0,0,1,2,3);
        g.begin(2); DragTracker.trace(g,2.5,.5,4.5,.5); assert g.connected(0);
        DragTracker.trace(g,4.5,.5,3.5,.5); assert !g.connected(0);
        assert !g.completeAdjacentEndpoint(); g.finish(false); expect(g,0,0,1,2,3);
        g.begin(2); DragTracker.trace(g,2.5,.5,3.5,.5);
        assert !g.completeAdjacentEndpoint(); // route unchanged vs pre-gesture
        g.finish(true); expect(g,0,0,1,2,3);

        g=rows(); route(g,cells(9,8)); route(g,cells(0,1,2)); moves=g.moves;
        g.begin(2); DragTracker.trace(g,2.5,.5,3.5,.5); g.finish(true);
        expect(g,0,0,1,2); assert g.moves==moves;
        // Do not auto-run forced intermediate squares, even with a matching dot beyond.
        g=rows(); route(g,cells(9,8,7)); g.begin(0); DragTracker.trace(g,.5,.5,2.5,.5);
        assert !g.completeAdjacentEndpoint(); expect(g,0,0,1,2); g.finish(false);

        // Sparse-style same-color self-touch is not a forward option, but may
        // be intentionally retraced manually. A forced end still completes.
        g=rows();route(g,cells(0,1,2,7,8));g.begin(8);
        DragTracker.trace(g,3.5,1.5,3.5,.5);
        expect(g,0,0,1,2,7,8,3); assert g.completeAdjacentEndpoint(); expect(g,0,0,1,2,7,8,3,4);
        g.finish(false);
        // Reproduce the reported 8x8 blue path. The matching dot is 33;
        // head 41 also has an empty neighbor 40, with teal at 42 and
        // the preceding blue cell at 49. Other paths form a valid test board.
        List<List<Integer>> screenshot8=Arrays.asList(cells(39,47,55,63,62,61,53,52,51,50,49,41,33),
                cells(42,43,44,45),cells(60,59,58,57,56,48,40,32,24,25),
                cells(34,35,36,37,38,46,54),
                cells(26,27,28,29,30,31,23,22,21,20,19,18,17,16,8,9,10,11,12,13,14,15,7,6,5,4,3,2,1,0));
        for(boolean reverse:new boolean[]{false,true}) {
            g=new Game(new Puzzle(8,5,screenshot8));
            List<Integer> blue=new ArrayList<>(screenshot8.get(0));
            if(reverse) Collections.reverse(blue);
            g.begin(blue.get(0));
            for(int i=1;i<blue.size()-1;i++){
                int a=blue.get(i-1), b=blue.get(i);
                DragTracker.trace(g,a%8+.5,a/8+.5,b%8+.5,b/8+.5);
            }
            assert !g.connected(0);
            assert g.paths.get(0).equals(blue.subList(0,blue.size()-1));
            assert g.completeAdjacentEndpoint();
            assert g.paths.get(0).equals(blue);
            g.finish(false); assert g.moves==1;
            g.undo(); assert g.paths.get(0).isEmpty();
        }
        // Passing an adjacent goal mid-swipe still permits deliberate detours.
        g=rows(); g.begin(0); DragTracker.trace(g,.5,.5,3.5,.5);
        assert !g.connected(0);
        DragTracker.trace(g,3.5,.5,3.5,1.5);
        assert !g.completeAdjacentEndpoint(); expect(g,0,0,1,2,3,8); g.finish(false);
        // Release just inside an alternate square before the sticky lane
        // commits: respect intended backtracking and turns, not the old head.
        g=rows(); g.begin(0); DragTracker.trace(g,.5,.5,3.5,.5);
        DragTracker.trace(g,3.5,.5,2.95,.5);
        expect(g,0,0,1,2,3); assert !g.completeAdjacentEndpoint(); g.finish(false);
        g=rows(); g.begin(0); DragTracker.trace(g,.5,.5,3.5,.5);
        DragTracker.trace(g,3.5,.5,3.5,1.08);
        expect(g,0,0,1,2,3); assert !g.completeAdjacentEndpoint(); g.finish(false);
        // Conversely, release just inside the matching endpoint before the
        // sticky boundary: complete the intended connection.
        g=rows(); g.begin(0); DragTracker.trace(g,.5,.5,3.5,.5);
        DragTracker.trace(g,3.5,.5,4.04,.5);
        expect(g,0,0,1,2,3); assert g.completeAdjacentEndpoint(); expect(g,0,0,1,2,3,4);
        g.finish(false);
        System.out.println("Forced endpoint checks passed");
    }
}
