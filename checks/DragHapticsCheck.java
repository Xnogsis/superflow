package app.superflow;
import java.util.*;

public class DragHapticsCheck {
    static Game game() {
        List<List<Integer>> rows = new ArrayList<>();
        for (int row=0; row<5; row++) {
            List<Integer> line = new ArrayList<>();
            for (int col=0; col<5; col++) line.add(row*5+col);
            rows.add(line);
        }
        return new Game(new Puzzle(5,5,rows));
    }
    static int move(Game g, DragHaptics h, double x, double y, double xx, double yy, long t) {
        DragHaptics.State before = DragHaptics.capture(g);
        DragTracker.trace(g,x,y,xx,yy);
        return h.transition(before,DragHaptics.capture(g),t);
    }
    public static void main(String[] args) {
        Game g=game(); DragHaptics h=new DragHaptics(0); g.begin(0);
        assert move(g,h,.5,.5,4.5,.5,1000)==DragHaptics.NONE && g.connected(0);
        for (int mode=1;mode<=3;mode++) {
            g=game(); h=new DragHaptics(mode); g.begin(0);
            int step = mode == 1 ? DragHaptics.NONE : DragHaptics.STEP;
            assert move(g,h,.5,.5,.7,.5,1000)==DragHaptics.NONE;
            assert move(g,h,.7,.5,1.2,.5,1010)==step;
            assert move(g,h,1.2,.5,2.2,.5,1020)==DragHaptics.NONE;
            assert move(g,h,2.2,.5,3.2,.5,1170)==step;
            assert move(g,h,3.2,.5,4.2,.5,1180)==DragHaptics.CONNECT;
            assert move(g,h,4.2,.5,4.3,.5,1190)==DragHaptics.NONE;
            assert move(g,h,4.3,.5,3.2,.5,1200)==DragHaptics.NONE;
            assert move(g,h,3.2,.5,4.2,.5,1210)==DragHaptics.NONE;
            assert move(g,h,4.2,.5,3.2,.5,1400)==step;
            assert move(g,h,3.2,.5,4.2,.5,1410)==DragHaptics.CONNECT;
            g.finish(false);
            assert move(g,h,4.2,.5,3.2,.5,1700)==DragHaptics.NONE;
        }
        g=game(); h=new DragHaptics(2);
        g.begin(9); g.extend(8); g.extend(7); g.finish(false);
        g.begin(0); g.extend(1); g.extend(6); g.finish(false);
        g.begin(6);
        assert move(g,h,1.5,1.5,2.2,1.5,1000)==DragHaptics.NONE;
        assert g.paths.get(1).equals(Arrays.asList(9,8,7));
        assert move(g,h,2.2,1.5,2.2,2.2,1010)==DragHaptics.STEP;
        g.finish(true);
        assert g.paths.get(0).equals(Arrays.asList(0,1,6));
        assert move(g,h,2.2,2.2,2.2,3.2,1250)==DragHaptics.NONE;
        assert new DragHaptics(-5).strength==0 && new DragHaptics(99).strength==3;
        System.out.println("Drag haptics checks passed");
    }
}
