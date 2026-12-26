package app.superflow;

import java.util.*;
import java.util.concurrent.CancellationException;

/** Max is an opt-in tier. The previously shipped Master/Expert seed maps stay frozen. */
final class MaxGenerator {
    private static final int DETOUR = 65, VACANCY = 30, LONGEST = 33;
    private static final int PROBE_CELLS = 70, PROBE_PAIRS = 75;
    private static final int[][] LEGACY = {
        {0,4,8,9,10,11,12,13,15,20,21,22,24,29,32,33},
        {0,9,10,12,13,15,16,17,20,22,25,26,29,32,34,35},
        {6},
        {0,1,4,5,9,12,13,14,15,16,17},
    };
    // New endpoint geometries, constructed independently from our own path partitions.
    // Each is independently SAT-certified unique and satisfies the stricter Max residual/geometry gates.
    private static final String[][] NOVEL = {
        {
            "0:DRURDDDR;12:RRDDDDDLLLLLUUUU;21:DDDLLLU;16:DDDDDRRRRRRRUUUUUUULLLLDDRDDL",
            "2:DDRDLDDRRRUUU;8:URDDDDDDRRRRRUUUUULLD;11:URRRRDDDDDDDLLLLLLLUUUUU;28:DL",
            "9:LURRRRRRRDDDDDDDLLLLUUULLDDDL;42:DD;10:RRRRDDDDDLLUUULLL;45:UUULLLLLDDDD",
            "2:DDD;17:DDDDRRRRRUUUUULLDDD;21:DDDLLLU;9:ULDDDDDDDRRRRRRRUUUUUUULLLLDDDD",
            "8:URRRRRRRDDDDDDDLLLLUUULLDDD;42:DD;9:RRRRRDDDDDLLUUULLL;45:UUULLLLLDDDDD",
            "1:RDDRDLDDRRRUUU;9:DDDDDRRRRRUUUUULLD;0:DDDDDDDRRRRRRRUUUUUUULLLLD;28:DL",
            "3:LDD;1:DDDDDDRRRRRUUUUU;0:DDDDDDDRRRRRRRUUUUUUULLLDRDDDDLLLUUR;11:DRDDL",
        },
        {
            "54:RDLLL;50:LUUUUURRRRRDDDRDLLDL;29:ULLLDDD;28:LDDRUR;31:UUULLLLLLLDDDDDDDRRRU",
            "45:DLDRRR;37:RDDR;21:LLLDDDRRU;35:URRRUULLLLLDDDDDRR;47:UUUUULLLLLLLDDDDDDDRRR",
            "45:DLDRRR;46:ULURUULLLLLDDDDDRR;21:LLLDDD;28:LDDRU;54:RUUUUUULLLLLLLDDDDDDDRRR",
            "46:LDDLU;38:LURUULLLLLDDDDDRR;21:LLLDDDRRU;28:LD;54:DRUUUUUUULLLLLLLDDDDDDDRRR",
            "45:DLDRRRU;51:LLUUUUURRRRRDDDDD;36:DLLUUURRRDD;28:LD;47:UUUUULLLLLLLDDDDDDDRRR",
            "45:DLDRR;51:LLUUUUURRRRRDDDDD;36:DLLUUURRRDD;28:LD;59:LLLUUUUUUURRRRRRRDDDDDDD",
            "45:DLDR;46:ULURUULLLLLDDDDDRR;21:LLLDDDRRU;28:LD;59:LLLUUUUUUURRRRRRRDDDDDDLDR",
            "52:DRRRUL;50:LUUUUURRRRRDDDRDLLD;37:UULLLDDD;28:LDDRU;31:UUULLLLLLLDDDDDDDRRRU",
            "45:DLDR;46:ULURUULLLLLDDDDDRR;21:LLLDDDRRU;28:LD;54:DRUUUUUUULLLLLLLDDDDDDDRRR",
            "30:UULLLLLDDDDDRR;36:DLLUUURRRDDRD;45:DLDR;28:LD;59:LLLUUUUUUURRRRRRRDDDDDDLDR",
            "45:DLDR;51:LLUUUUURRRRRDDDDDRDL;36:DLLUUURRRDD;28:LD;47:UUUUULLLLLLLDDDDDDDRRR",
        },
        {
            "2:DD;13:RRDDDDDLLLLLUUUUU;23:DDDLLLUUR;16:DDDDDDLLLLLLLUUUUUUUR;72:RRRRRRRRUUUUUUUULLLLLDDRDDL",
            "20:UUL;13:RRDDDDDLLLLLUUUUU;23:DDDLLLUUR;0:DDDDDDDRRRRRRRUUUUUU;72:RRRRRRRRUUUUUUUULLLLLDDRDDL",
            "2:DD;13:RRDDDDDLLLLLUUUU;23:DDDLLLUUR;39:RUULUURRRRDDDDDDDLLLLLL;8:DDDDDDDDLLLLLLLLUUUUUUUURD",
            "2:DD;1:DDDDDDRRRRRUUUU;23:DDDLLLUUR;0:DDDDDDDRRRRRRRUUUUUULLL;72:RRRRRRRRUUUUUUUULLLLLDDRDDL",
            "2:DD;13:RRDDDDDLLLLLUUUUUULD;23:DDDLLLUUR;18:DDDDDRRRRRRRUUUUUU;72:RRRRRRRRUUUUUUUULLLLLDDRDDL",
            "2:DD;13:RRDDDDDLLLLLUUUUUUL;30:LDDRRRUUU;9:DDDDDDRRRRRRRUUUUUU;72:RRRRRRRRUUUUUUUULLLLLDDRDDL",
            "2:DDLU;13:RRDDDDDLLLLLUUU;23:DDDLLLUUR;16:DDDDDDLLLLLLLUUUUUUUR;72:RRRRRRRRUUUUUUUULLLLLDDRDDL",
            "20:UULLD;13:RRDDDDDLLLLLUUUUU;23:DDDLLLUUR;18:DDDDDRRRRRRRUUUUUU;72:RRRRRRRRUUUUUUUULLLLLDDRDDL",
            "2:DD;13:RRDDDDDLLLLLUUUUULUR;23:DDDLLLUUR;18:DDDDDRRRRRRRUUUUUU;72:RRRRRRRRUUUUUUUULLLLLDDRDDL",
            "3:DD;14:RRDDDDDLLLLLUUUUU;24:DDDLLLUUR;40:RUULUURRRRDDDDDDDDLULLLLLLUUUUUU;78:LLLLLLUUUUUUUURR",
            "20:UUL;13:RRDDDDDLLLLLUUUUULU;23:DDDLLLUUR;16:DDDDDDLLLLLLLUUUUU;72:RRRRRRRRUUUUUUUULLLLLDDRDDL",
            "2:DD;13:RRDDDDDLLLLLUUUUUU;39:ULDDRRRUUU;0:DDDDDDDRRRRRRRUUUUUU;72:RRRRRRRRUUUUUUUULLLLLDDRDD",
            "3:DDDR;2:DDDDDDRRRRUUUU;39:DRR;1:DDDDDDDRRRRRRUUUUUULL;40:RUULUURRRRDDDDDDDDLLLLLLLLUUUUUUUU",
        },
        {
            "24:UUL;16:RRDDDDDLLLLLUUUUU;45:ULDDRRRUUU;89:DLLLLLLLLLUUUUUUUUURRDDDDDDDRRRRRRRUUUUUUULLLLDDRDD;11:DDDDDDDRRRRRRR",
            "77:LLLUUURRD;55:DRRURRDDDDLLLLLLLUUUUUUURRRRRRRUULLLLLLLLLDDDDD;18:LLLLLLLDDDDDLDRDDLU;47:RR;39:LLLLLLDDDDDRRRRRUU",
            "75:DDR;2:RRRRRRRDDDDDDDDDLLUUUUUUULLLLLLLDDDDDDDRRRRUULUUR;83:LLUUUUURRRRRDDDDD;64:RUULLLDDD;88:UUUUUUULLLLLLLULD",
            "24:UUL;16:RRDDDDDLLLLLUUUUU;27:DDDLLLUUR;45:RUULUURRRRDDDDDDDLLLLLLLUUUUUUULLDDDDDDDDDRRRRRRRRR;89:LLLLLLLLUUUUUUU",
            "56:DDLDDRRRRUUUUUUULLLLLLLDDDDDDDLLUUUUUUUUURRRRRRR;77:UUULLLDDRU;19:ULDLLLLLLLDDDDDDD;74:DDL;86:RRUUUUULLLLLDDDDD",
            "19:ULDLLLLLLLDDDDDDD;86:RRUUUUULLLLLDDDDDD;65:LUURRRDDD;74:DD;55:RDDLDDRRRRUUUUUUULLLLLLLDDDDDDDLLUUUUUUUUURRRRRRR",
            "39:DLL;77:LLLUUURRD;18:LLLLLLLDDDDDDDDL;55:DRRURRDDDDLLLLLLLUUUUUUURRRRRRRUULLLLLLLLLDDDDDDDD;68:DDLLLLLUUUUURRRRR",
            "3:RDD;16:RRDDDDDLLLLLUUUUU;27:DDDLLLUURD;46:UULUURRRRDDDDDDDLLLLLLLUUUUUUULLDDDDDDDDDRRRRRRRR;11:DDDDDDDRRRRRRRRD",
            "4:DD;3:DDDDDDRRRRRUUUUULL;27:DDDLLLUURD;98:LLLLLLLLUUUUUUUUURRDDDDDDDRRRRRRRUUUUUUULLLLDDRDD;99:ULLLLLLLLUUUUUUU",
        },
    };

    private static int bin(int n, int pairs) {
        if (n == 8 && pairs == 4) return 0;
        if (n == 8 && pairs == 5) return 1;
        if (n == 9 && pairs == 5) return 2;
        if (n == 10 && pairs == 5) return 3;
        return -1;
    }

    static boolean supports(int n, int pairs) { return bin(n, pairs) >= 0; }

    static int novelCount(int n, int pairs) {
        int b = bin(n, pairs);
        return b < 0 ? 0 : NOVEL[b].length;
    }

    static List<List<List<Integer>>> reserves(int n, int pairs) {
        int b = bin(n, pairs);
        if (b < 0) throw new IllegalArgumentException("Unsupported Max configuration");
        List<List<List<Integer>>> result = new ArrayList<>();
        for (String code : NOVEL[b]) result.add(SparseGenerator.decode(n, code));
        List<List<List<Integer>>> old = SparseGenerator.reserves(n, pairs, 4);
        for (int index : LEGACY[b]) result.add(old.get(index));
        return result;
    }

    static boolean profile(Puzzle puzzle) {
        int n = puzzle.size, p = puzzle.pairs, area = n*n, shortest = 0, longest = 0;
        for (List<Integer> path : puzzle.solution) {
            if (path.size() < 3) return false;
            shortest += puzzle.distance(path.get(0), path.get(path.size()-1));
            longest = Math.max(longest, path.size());
        }
        return 100 * (area - p - shortest) >= DETOUR * (area - p)
                && 100 * longest >= LONGEST * area
                && 100 * SparseGenerator.blankRectangle(n, puzzle.terminal) >= VACANCY * area;
    }

    static boolean qualifies(Puzzle puzzle) {
        if (!profile(puzzle)) return false;
        SparseDifficulty difficulty = SparseDifficulty.assess(puzzle.size, puzzle.terminal);
        return difficulty.grade(0, puzzle.pairs) == 4
                && 100 * difficulty.probeCells >= PROBE_CELLS * puzzle.size * puzzle.size
                && 100 * difficulty.probePairs >= PROBE_PAIRS * puzzle.pairs;
    }

    static Generator generate(int n, int pairs, long seed) {
        List<List<List<Integer>>> bank = reserves(n, pairs);
        if (seed == 0) return SparseGenerator.build(n, pairs, seed, bank.get(0));
        long mixed = seed;
        mixed = (mixed ^ (mixed >>> 30)) * 0xbf58476d1ce4e5b9L;
        mixed = (mixed ^ (mixed >>> 27)) * 0x94d049bb133111ebL;
        Random random = new Random(mixed ^ (mixed >>> 31));
        // Mixed-seed transforms are presentation changes only, not geometric novelty.
        // The user-supplied seed always replays identically; history lives in the caller.
        List<List<Integer>> base = SparseGenerator.transform(n, bank.get(random.nextInt(bank.size())), random);
        Set<String> seen = new HashSet<>();
        for (List<List<Integer>> paths : bank) seen.add(SparseGenerator.geometry(n, paths));
        for (int mode=3; mode<=4; mode++)
            for (List<List<Integer>> paths : SparseGenerator.reserves(n,pairs,mode))
                seen.add(SparseGenerator.geometry(n,paths));
        // Bounded prefilter search: try distinct source families, not just one reserve.
        // Prove uniqueness only for a structurally plausible candidate.
        int budget = 6000;
        for (int trial=0; trial<10 && budget>0; trial++) {
            if (Thread.currentThread().isInterrupted()) throw new CancellationException();
            List<List<Integer>> source = trial == 0 ? base : bank.get(random.nextInt(bank.size()));
            List<List<Integer>> paths = SparseGenerator.transform(n, source, random);
            int steps = 2 + random.nextInt(7);
            for (int step=0; step<steps; step++) SparseGenerator.mutate(n,paths,random);
            Puzzle candidate = new Puzzle(n,pairs,paths);
            if (!profile(candidate) || !seen.add(SparseGenerator.geometry(n,paths))) continue;
            // Avoid merely sliding one terminal: require meaningful endpoint movement
            // even after rotations, mirroring, color permutation and reversing pairs.
            if (endpointDistance(n, source, paths) < 4) continue;
            SparseSolver solver = new SparseSolver(n,pairs,Math.min(2000,budget));
            boolean unique = solver.unique(candidate.terminal);
            budget -= solver.visits;
            if (!unique) continue;
            Puzzle witness = new Puzzle(n,pairs,solver.solution);
            if (qualifies(witness)) return SparseGenerator.build(n,pairs,seed,solver.solution);
        }
        return SparseGenerator.build(n,pairs,seed,base);
    }

    private static int transformed(int n, int cell, int symmetry) {
        int r=cell/n, c=cell%n;
        if ((symmetry&4)!=0) c=n-1-c;
        for (int i=0; i<(symmetry&3); i++) { int old=r; r=c; c=n-1-old; }
        return r*n+c;
    }

    private static int distance(int n, int a, int b) {
        return Math.abs(a/n-b/n)+Math.abs(a%n-b%n);
    }

    // Exact minimum assignment of terminal pairs under all eight board symmetries.
    // For <=5 paths this is at most 8 * 32 * 5 assignment transitions.
    static int endpointDistance(int n,List<List<Integer>> a,List<List<Integer>> b) {
        int p = a.size(), best=Integer.MAX_VALUE;
        if (b.size()!=p || p>5) throw new IllegalArgumentException();
        for (int t=0;t<8;t++) {
            int[][] cost=new int[p][p];
            for (int i=0;i<p;i++) {
                int x=a.get(i).get(0), y=a.get(i).get(a.get(i).size()-1);
                for (int j=0;j<p;j++) {
                    int u=transformed(n,b.get(j).get(0),t);
                    int v=transformed(n,b.get(j).get(b.get(j).size()-1),t);
                    cost[i][j]=Math.min(distance(n,x,u)+distance(n,y,v),
                            distance(n,x,v)+distance(n,y,u));
                }
            }
            int[] dp=new int[1<<p]; Arrays.fill(dp,10000); dp[0]=0;
            for (int mask=0;mask<dp.length-1;mask++) {
                int i=Integer.bitCount(mask);
                for (int j=0;j<p;j++) if ((mask&(1<<j))==0) {
                    int next=mask|(1<<j);
                    dp[next]=Math.min(dp[next],dp[mask]+cost[i][j]);
                }
            }
            best=Math.min(best,dp[dp.length-1]);
        }
        return best;
    }
}
