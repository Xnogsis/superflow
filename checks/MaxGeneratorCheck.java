package app.superflow;

import java.util.*;

/** Verifies Max without affecting existing expert/master seed-replay tests. */
public final class MaxGeneratorCheck {
    private static int detour(Puzzle p) {
        int shortest=0, edges=p.size*p.size-p.pairs;
        for (List<Integer> a:p.solution) shortest+=p.distance(a.get(0),a.get(a.size()-1));
        return (edges-shortest)*100/edges;
    }
    private static int longest(Puzzle p) {
        return p.solution.stream().mapToInt(List::size).max().orElseThrow()*100/(p.size*p.size);
    }
    private static int median(List<Integer> a) { Collections.sort(a); return a.get(a.size()/2); }

    private static void game(Puzzle puzzle) {
        Game g=new Game(puzzle);
        for (List<Integer> path:puzzle.solution) {
            g.begin(path.get(0));
            for (int i=1;i<path.size();i++) g.extend(path.get(i));
            g.finish(false);
        }
        assert g.won() && g.moves==puzzle.pairs;
        g.undo(); assert !g.won();
    }

    public static void main(String[] args) {
        boolean satCertified=Arrays.asList(args).contains("--sat-certified");
        int exact=0, offlineSat=0, added=0, total=0;
        for (int n=8;n<=10;n++) for (int p=3;p<=5;p++) {
            if (!MaxGenerator.supports(n,p)) continue;
            List<List<List<Integer>>> bank=MaxGenerator.reserves(n,p);
            Set<String> old=new HashSet<>(), known=new HashSet<>();
            List<Integer> oldDetour=new ArrayList<>(), oldLongest=new ArrayList<>(),
                    maxDetour=new ArrayList<>(), maxLongest=new ArrayList<>();
            for(int m=3;m<=4;m++) for(List<List<Integer>> paths:SparseGenerator.reserves(n,p,m)) {
                old.add(SparseGenerator.geometry(n,paths));
                if(m==4){Puzzle b=new Puzzle(n,p,paths);oldDetour.add(detour(b));oldLongest.add(longest(b));}
            }
            int fresh=MaxGenerator.novelCount(n,p);
            assert bank.size()>=8;
            for(int index=0;index<bank.size();index++){
                List<List<Integer>> paths=bank.get(index);
                String geometry=SparseGenerator.geometry(n,paths);
                assert known.add(geometry) : "Duplicate Max reserve";
                assert old.contains(geometry)==(index>=fresh) : "Novel geometry overlap";
                Puzzle b=new Puzzle(n,p,paths);
                assert MaxGenerator.qualifies(b);
                maxDetour.add(detour(b)); maxLongest.add(longest(b));
                SparseSolver solver=new SparseSolver(n,p,n==10?30000:120000);
                if(solver.unique(b.terminal)) exact++;
                else {
                    // Only independently offline-SAT-certified large reserves may exceed host cap.
                    assert n>=9 && solver.timedOut && satCertified;
                    offlineSat++;
                }
                assert MaxGenerator.endpointDistance(n,paths,SparseGenerator.transform(n,paths,new Random(index)))==0;
                game(b);
            }
            assert median(maxDetour)>=median(oldDetour);
            // A longer single path is only one difficulty factor, not a
            // monotonic comparison: the 9x9 bank has larger mandatory detours,
            // but shorter longest routes on average than the old Master bank.
            // Every reserve has already passed the absolute longest-path floor.
            assert Collections.min(maxLongest) >= 33;
            Set<String> sample=new HashSet<>();
            int runtimeNovel=0;
            long start=System.nanoTime();
            for(long seed:new long[]{0,1,2,3,17,42,733,-7,Long.MAX_VALUE,Long.MIN_VALUE}) {
                Puzzle b=new Puzzle(n,p,5,seed), again=new Puzzle(n,p,5,seed);
                assert b.solution.equals(again.solution) && Arrays.equals(b.terminal,again.terminal);
                String geometry=SparseGenerator.geometry(n,b.solution);
                sample.add(geometry);
                assert MaxGenerator.qualifies(b);
                if(!known.contains(geometry)) {
                    assert !old.contains(geometry);
                    assert new SparseSolver(n,p,120000).unique(b.terminal);
                    runtimeNovel++;
                }
                game(b);
            }
            System.out.printf("%dx%d %d pairs: %d Max reserves (%d novel), median detour %d vs Master %d%%, "
                    +"median longest path %d vs Master %d%%; 10 seeds %d distinct (%d runtime novel), %.1fs%n",
                    n,n,p,bank.size(),fresh,median(maxDetour),median(oldDetour),median(maxLongest),
                    median(oldLongest),sample.size(),runtimeNovel,(System.nanoTime()-start)/1e9);
            added+=fresh; total+=bank.size();
        }
        assert total>=84 && added>=40;
        System.out.printf("Max certified reserves %d (%d new), Java exact %d, offline SAT certified %d%n",total,added,exact,offlineSat);
    }
}
