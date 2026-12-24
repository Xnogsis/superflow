package app.superflow;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Checks all certified sparse geometries, seed replay, grades, and actual Game completion. */
public class SparsePoolCheck {
    private static final AtomicInteger satOnly = new AtomicInteger();
    private static void check(Puzzle puzzle, int mode, boolean isReserve, boolean transformedReserve, boolean satCertified) {
        // A transformed certified geometry has the same solution count.
        // Actual novel mutations must pass the Java solver independently.
        int wrong = 0;
        if (!transformedReserve) {
            SparseSolver solver = new SparseSolver(puzzle.size, puzzle.pairs, puzzle.size == 10 ? 30_000 : 120_000);
            boolean unique = solver.unique(puzzle.terminal);
            if (!unique && solver.timedOut && isReserve && satCertified) {
                // Offline SAT is exact, unlike a timed-out mobile search.
                // Run checks/sparse_sat_certify.py before passing --sat-certified.
                satOnly.incrementAndGet();
            } else assert unique && !solver.timedOut : Arrays.toString(puzzle.terminal);
            wrong = solver.wrongTurns;
        }
        SparseDifficulty difficulty = SparseDifficulty.assess(puzzle.size, puzzle.terminal);
        assert difficulty.grade(wrong, puzzle.pairs) == mode;
        Game game = new Game(puzzle);
        for (List<Integer> route : puzzle.solution) {
            game.begin(route.get(0));
            for (int i=1;i<route.size();i++) game.extend(route.get(i));
            game.finish(false);
        }
        assert game.won() && game.moves == puzzle.pairs;
        game.undo();
        assert !game.won();
    }

    public static void main(String[] args) throws Exception {
        boolean satCertified = Arrays.asList(args).contains("--sat-certified");
        ExecutorService workers = Executors.newFixedThreadPool(4);
        List<Future<?>> jobs = new ArrayList<>();
        int reserves=0, generated=0, configs=0;
        for (int n=8;n<=10;n++) for (int p=3;p<=5;p++) for (int m=3;m<=4;m++) {
            if (!SparseGenerator.supports(n,p,m)) continue;
            int size=n,pairs=p,mode=m;
            configs++;
            Set<String> geometry = new HashSet<>();
            List<List<List<Integer>>> entries = SparseGenerator.reserves(n,p,m);
            assert entries.size()>=3;
            for (List<List<Integer>> entry:entries) {
                assert geometry.add(SparseGenerator.geometry(n,entry)) : "duplicate reserve";
                reserves++;
                jobs.add(workers.submit(() -> check(new Puzzle(size,pairs,entry),mode,true,false,satCertified)));
            }
            for (long seed:new long[]{0,17,987654321L}) {
                generated++;
                jobs.add(workers.submit(() -> {
                    PlayRequest request=PlayRequest.custom(size,pairs,mode,seed);
                    Puzzle puzzle=new Puzzle(request.width,request.colors,request.mode,request.seed);
                    Puzzle repeat=new Puzzle(request.width,request.colors,request.mode,request.seed);
                    assert Arrays.equals(puzzle.terminal,repeat.terminal) && puzzle.solution.equals(repeat.solution);
                    if(seed==0) assert puzzle.solution.equals(entries.get(0));
                    check(puzzle,mode,false,geometry.contains(SparseGenerator.geometry(size,puzzle.solution)),satCertified);
                }));
            }
        }
        workers.shutdown();
        for(Future<?> job:jobs) job.get();
        assert configs>=5;
        Puzzle example=new Puzzle(8,4,4,0);
        int[][] ends={{2,18},{1,12},{21,35},{0,36}};
        for(int c=0;c<4;c++) assert example.terminal[ends[c][0]]==c && example.terminal[ends[c][1]]==c;
        System.out.println(reserves+" certified sparse reserves and "+generated+" generated boards across "+configs+" configurations verified; "+satOnly.get()+" offline SAT-certified reserves exceeded Java cap");
    }
}
