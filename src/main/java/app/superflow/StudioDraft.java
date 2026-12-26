package app.superflow;
import java.util.*;

/** Editable authored board, independent of game progress and generated requests. */
final class StudioDraft {
    enum Status { INCOMPLETE, IMPOSSIBLE, MULTIPLE, UNIQUE, UNVERIFIED }
    static final class Validation {
        final Status status;
        final List<List<Integer>> solution;
        final String message;
        Validation(Status status, List<List<Integer>> solution, String message) {
            this.status=status; this.message=message;
            List<List<Integer>> safe=new ArrayList<>();
            for(List<Integer> path:solution) safe.add(Collections.unmodifiableList(new ArrayList<>(path)));
            this.solution=Collections.unmodifiableList(safe);
        }
        boolean playable() { return !solution.isEmpty(); }
    }
    final int size;
    final boolean drawMode;
    final List<List<Integer>> paths=new ArrayList<>();
    private final Deque<List<List<Integer>>> undo=new ArrayDeque<>(), redo=new ArrayDeque<>();
    private List<List<Integer>> strokeBefore, clearRecovery;
    private int active=-1;
    StudioDraft(int size, boolean drawMode, int colors) {
        if(size<5 || size>10 || colors<2 || colors>10 || colors*2>size*size) throw new IllegalArgumentException("Invalid studio dimensions");
        this.size=size; this.drawMode=drawMode;
        for(int c=0;c<colors;c++) paths.add(new ArrayList<>());
    }
    StudioDraft(StudioDraft source) {
        this(source.size,source.drawMode,source.colorCount());
        restore(source.paths);
        clearRecovery=source.clearRecoveryPaths();
    }
    StudioDraft copy() { return new StudioDraft(this); }
    // Only the most recent clear is durable, and only until another board edit.
    List<List<Integer>> clearRecoveryPaths() {
        return clearRecovery==null || filled()!=0 ? null : clonePaths(clearRecovery);
    }
    void loadClearRecovery(List<List<Integer>> snapshot) {
        if(filled()!=0 || snapshot==null || snapshot.size()!=colorCount())
            throw new IllegalArgumentException("Invalid clear recovery");
        StudioDraft recovered=new StudioDraft(size,drawMode,colorCount());
        recovered.restore(snapshot);
        if(!recovered.validStructure() || recovered.filled()==0)
            throw new IllegalArgumentException("Invalid clear recovery paths");
        clearRecovery=clonePaths(snapshot);
    }
    int colorCount() { return paths.size(); }
    private boolean validColor(int c) { return c>=0 && c<colorCount(); }
    private boolean validCell(int cell) { return cell>=0 && cell<size*size; }
    private int distance(int a,int b) { return Math.abs(a/size-b/size)+Math.abs(a%size-b%size); }
    int owner(int cell) {
        if(!validCell(cell)) return -1;
        for(int c=0;c<colorCount();c++) if(paths.get(c).contains(cell)) return c;
        return -1;
    }
    private static List<List<Integer>> clonePaths(List<List<Integer>> source) {
        List<List<Integer>> result=new ArrayList<>();
        for(List<Integer> path:source) result.add(new ArrayList<>(path));
        return result;
    }
    private void restore(List<List<Integer>> state) {
        List<List<Integer>> safe=clonePaths(state);
        paths.clear(); paths.addAll(safe);
    }
    private void push(Deque<List<List<Integer>>> stack,List<List<Integer>> state) {
        stack.push(state); if(stack.size()>100) stack.removeLast();
    }
    private void commit(List<List<Integer>> before) {
        if(!before.equals(paths)) { push(undo,before); redo.clear(); clearRecovery=null; }
    }
    boolean canUndo() { return strokeBefore==null && (!undo.isEmpty() || (clearRecovery!=null && filled()==0)); }
    boolean canRedo() { return strokeBefore==null && !redo.isEmpty(); }
    boolean undo() {
        if(!canUndo()) return false;
        push(redo,clonePaths(paths));
        restore(undo.isEmpty()?clearRecovery:undo.pop());
        clearRecovery=null;
        return true;
    }
    boolean redo() {
        if(!canRedo()) return false;
        List<List<Integer>> before=clonePaths(paths);
        boolean hadContent=filled()>0;
        push(undo,before); restore(redo.pop());
        clearRecovery=hadContent && filled()==0?before:null;
        return true;
    }
    boolean placeDot(int color,int cell) {
        if(drawMode || !validColor(color) || !validCell(cell) || strokeBefore!=null) return false;
        int other=owner(cell); if(other>=0 && other!=color) return false;
        List<Integer> path=paths.get(color); int index=path.indexOf(cell);
        if(index<0 && path.size()>=2) return false;
        List<List<Integer>> before=clonePaths(paths);
        if(index>=0) path.remove(index); else path.add(cell);
        commit(before); return true;
    }
    boolean moveDot(int color,int from,int to) {
        if(drawMode || !validColor(color) || !validCell(from) || !validCell(to)
                || strokeBefore!=null || owner(from)!=color || owner(to)>=0) return false;
        List<List<Integer>> before=clonePaths(paths);
        List<Integer> path=paths.get(color);
        path.set(path.indexOf(from),to);
        commit(before); return true;
    }
    boolean beginStroke(int color,int cell) {
        if(!drawMode || !validColor(color) || !validCell(cell) || strokeBefore!=null) return false;
        int other=owner(cell); if(other>=0 && other!=color) return false;
        strokeBefore=clonePaths(paths); active=color;
        List<Integer> path=paths.get(color); int index=path.indexOf(cell);
        if(index>=0) path.subList(index+1,path.size()).clear();
        else { path.clear(); path.add(cell); }
        return true;
    }
    boolean dragStroke(int cell) {
        if(active<0 || strokeBefore==null || !validCell(cell)) return false;
        List<Integer> path=paths.get(active);
        int head=path.get(path.size()-1);
        if(distance(head,cell)!=1) return false;
        int other=owner(cell); if(other>=0 && other!=active) return false;
        int index=path.indexOf(cell);
        if(index>=0) path.subList(index+1,path.size()).clear(); else path.add(cell);
        return true;
    }
    void endStroke(boolean cancel) {
        if(strokeBefore==null) return;
        if(cancel) restore(strokeBefore); else commit(strokeBefore);
        strokeBefore=null; active=-1;
    }
    void clearColor(int color) {
        if(!validColor(color) || strokeBefore!=null || paths.get(color).isEmpty()) return;
        List<List<Integer>> before=clonePaths(paths); paths.get(color).clear(); commit(before);
    }
    void clear() {
        if(strokeBefore!=null || filled()==0) return;
        List<List<Integer>> before=clonePaths(paths); for(List<Integer> path:paths) path.clear(); commit(before);
        clearRecovery=clonePaths(before);
    }
    int filled() { int count=0; for(List<Integer> path:paths) count+=path.size(); return count; }
    /** Checks persisted drafts as well as live editor state, allowing incomplete paths. */
    boolean validStructure() {
        if(colorCount()<2 || colorCount()>10 || colorCount()*2>size*size) return false;
        boolean[] seen=new boolean[size*size];
        for(List<Integer> path:paths) {
            if(path==null || (!drawMode && path.size()>2)) return false;
            int last=-1;
            for(Integer entry:path) {
                if(entry==null || !validCell(entry) || seen[entry] || (drawMode && last>=0 && distance(last,entry)!=1)) return false;
                seen[entry]=true; last=entry;
            }
        }
        return true;
    }
    /** Includes lone dots for preview; validation requires two endpoints per color. */
    int[] terminals() {
        if(!validStructure()) throw new IllegalArgumentException("Invalid draft");
        int[] result=new int[size*size]; Arrays.fill(result,-1);
        for(int c=0;c<colorCount();c++) {
            List<Integer> path=paths.get(c); if(path.isEmpty()) continue;
            result[path.get(0)]=c; result[path.get(path.size()-1)]=c;
        }
        return result;
    }
    private Validation result(Status status,List<List<Integer>> solution,String message) { return new Validation(status,solution,message); }
    Validation validate(int nodeLimit) {
        List<List<Integer>> empty=Collections.emptyList();
        if(!validStructure()) return result(Status.IMPOSSIBLE,empty,"Invalid overlapping or disconnected paths.");
        for(List<Integer> path:paths) if(path.size()<2) return result(Status.INCOMPLETE,empty,"Each color needs two distinct endpoints.");
        if(drawMode && filled()!=size*size) return result(Status.INCOMPLETE,empty,"Fill every square before validating your solution.");
        List<List<Integer>> known=drawMode?clonePaths(paths):empty;
        int[] dots=terminals();
        SparseSolver solver=new SparseSolver(size,colorCount(),nodeLimit);
        boolean unique=solver.unique(dots);
        List<List<Integer>> witness=drawMode?known:solver.solution;
        if(unique) return result(Status.UNIQUE,witness,"Exactly one full-coverage solution.");
        if(solver.solutions>=2) return result(Status.MULTIPLE,witness,"More than one full-coverage solution.");
        if(solver.timedOut) return result(Status.UNVERIFIED,witness,witness.isEmpty()?"Search limit reached; a solution has not been verified.":"A solution is known; uniqueness was not verified within the search limit.");
        if(drawMode) return result(Status.UNVERIFIED,known,"Your drawn solution is valid, but solver verification was inconclusive.");
        return result(Status.IMPOSSIBLE,empty,"No full-coverage solution exists.");
    }
}
