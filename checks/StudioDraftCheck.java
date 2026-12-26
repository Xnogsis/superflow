package app.superflow;
import java.util.*;
public class StudioDraftCheck {
    static List<Integer> cells(Integer... x){return Arrays.asList(x);}
    static void route(StudioDraft d,int color,List<Integer> path){assert d.beginStroke(color,path.get(0)); for(int i=1;i<path.size();i++)assert d.dragStroke(path.get(i));d.endStroke(false);}
    static void dots(StudioDraft d,int c,int a,int b){assert d.placeDot(c,a);assert d.placeDot(c,b);}
    static void status(StudioDraft.Validation v,StudioDraft.Status s){assert v.status==s:v.status+" "+v.message;}
    public static void main(String[] args){
        StudioDraft d=new StudioDraft(5,false,2);
        assert d.validStructure() && d.filled()==0;
        dots(d,0,0,4); assert !d.placeDot(0,3); assert !d.placeDot(1,0); assert !d.placeDot(1,-1); assert !d.beginStroke(0,3);
        assert d.placeDot(0,4); assert d.placeDot(0,3); assert d.paths.get(0).equals(cells(0,3));
        assert d.undo(); assert d.paths.get(0).equals(cells(0)); assert d.undo(); assert d.paths.get(0).equals(cells(0,4));
        assert d.redo(); assert d.redo(); assert d.paths.get(0).equals(cells(0,3));
        assert d.moveDot(0,3,2); assert !d.moveDot(0,2,0);
        assert d.paths.get(0).equals(cells(0,2)); assert d.undo();
        StudioDraft copy=d.copy(); assert copy.placeDot(0,3); assert d.paths.get(0).equals(cells(0,3)) && !copy.canRedo();
        status(d.validate(60000),StudioDraft.Status.INCOMPLETE);
        d.clearColor(0); assert d.filled()==0; assert d.undo(); d.clear(); assert d.filled()==0; assert d.undo();
        StudioDraft recovery=new StudioDraft(5,true,2);
        route(recovery,0,cells(0,1,2)); route(recovery,1,cells(5,6));
        List<List<Integer>> preClear=recovery.copy().paths;
        recovery.clear(); assert recovery.filled()==0 && recovery.canUndo();
        recovery.clear(); // No-op must not replace the snapshot with an empty board.
        StudioDraft fresh=recovery.copy();
        assert fresh.canUndo() && fresh.undo() && fresh.paths.equals(preClear);
        assert fresh.redo() && fresh.filled()==0 && fresh.copy().canUndo();
        assert recovery.undo() && recovery.paths.equals(preClear); // Same-editor control.
        recovery.clear();
        assert recovery.beginStroke(0,8); recovery.endStroke(true);
        assert recovery.copy().canUndo(); // A canceled edit must preserve recovery.
        route(recovery,0,cells(8,9));
        assert !recovery.copy().canUndo(); // New work survives and supersedes the checkpoint.
        d=new StudioDraft(5,true,2);assert !d.placeDot(0,0);route(d,0,cells(0,1,2,7));route(d,1,cells(10,11));
        assert !d.beginStroke(0,11); assert d.beginStroke(0,7); assert !d.dragStroke(11); assert !d.dragStroke(13); assert !d.dragStroke(25);
        assert d.dragStroke(6); assert !d.dragStroke(11); assert d.dragStroke(7); assert d.paths.get(0).equals(cells(0,1,2,7)); d.endStroke(false);
        assert d.beginStroke(0,1);assert d.dragStroke(6);d.endStroke(true);assert d.paths.get(0).equals(cells(0,1,2,7));
        assert d.beginStroke(0,5);assert d.dragStroke(6);d.endStroke(false);assert d.paths.get(0).equals(cells(5,6));
        assert d.undo();assert d.paths.get(0).equals(cells(0,1,2,7));assert d.redo();assert d.paths.get(0).equals(cells(5,6));
        status(d.validate(60000),StudioDraft.Status.INCOMPLETE); assert d.undo(); assert d.canRedo(); d.clearColor(1); assert !d.canRedo();
        d.paths.get(1).add(1); assert !d.validStructure(); status(d.validate(60000),StudioDraft.Status.IMPOSSIBLE);
        d=new StudioDraft(5,true,5);for(int r=0;r<5;r++)route(d,r,cells(r*5,r*5+1,r*5+2,r*5+3,r*5+4));
        StudioDraft.Validation v=d.validate(60000);status(v,StudioDraft.Status.UNIQUE);assert v.playable(); new Puzzle(5,5,v.solution);
        StudioDraft endpoints=new StudioDraft(5,false,5);for(int r=0;r<5;r++)dots(endpoints,r,r*5,r*5+4);
        v=endpoints.validate(60000);status(v,StudioDraft.Status.UNIQUE);new Puzzle(5,5,v.solution);
        d=new StudioDraft(5,true,2);route(d,0,cells(0,1,2,3,4));route(d,1,cells(5,6,7,8,9,14,13,12,11,10,15,16,17,18,19,24,23,22,21,20));
        v=d.validate(60000);status(v,StudioDraft.Status.MULTIPLE);assert v.playable() && v.solution.equals(d.paths);new Puzzle(5,2,v.solution);
        v=d.validate(1);status(v,StudioDraft.Status.UNVERIFIED);assert v.playable() && v.solution.equals(d.paths);
        endpoints=new StudioDraft(5,false,2);dots(endpoints,0,0,4);dots(endpoints,1,5,20);status(endpoints.validate(60000),StudioDraft.Status.MULTIPLE);v=endpoints.validate(1);status(v,StudioDraft.Status.UNVERIFIED);
        endpoints=new StudioDraft(5,false,2);dots(endpoints,0,1,3);dots(endpoints,1,5,7);v=endpoints.validate(60000);status(v,StudioDraft.Status.IMPOSSIBLE);assert !v.playable();
        List<List<Integer>> shortSolution=Arrays.asList(cells(0,1),cells(2,3,4,9,8,7,6,5,10,11,12,13,14,19,18,17,16,15,20,21,22,23,24));
        Game game=new Game(new Puzzle(5,2,shortSolution));assert Arrays.equals(game.nudge(0),new int[]{0,1});game.begin(0);game.extend(1);game.finish(false);assert game.connected(0);assert !game.won();game.reveal(1);assert game.won();
        System.out.println("Studio draft checks passed");
    }
}
