package app.superflow;

import java.util.*;

/** Validates every certified fallback and samples all supported advanced configurations. */
public class AdvancedCheck {
    private static int[] transform(int size, int pairs, int[] terminal, int symmetry) {
        int[] result = new int[terminal.length];
        Arrays.fill(result, -1);
        for (int cell = 0; cell < terminal.length; cell++) {
            int row = cell / size, col = cell % size;
            if ((symmetry & 4) != 0) col = size - 1 - col;
            for (int i = 0; i < (symmetry & 3); i++) {
                int old = row; row = col; col = size - 1 - old;
            }
            if (terminal[cell] >= 0) result[row * size + col] = pairs - terminal[cell] - 1;
        }
        return result;
    }

    private static String geometry(int size, int pairs, int[] terminal) {
        String best = null;
        for (int t = 0; t < 8; t++) {
            int[] rotated = transform(size, pairs, terminal, t);
            int[][] ends = new int[pairs][2];
            for (int[] pair : ends) Arrays.fill(pair, -1);
            for (int cell = 0; cell < rotated.length; cell++) if (rotated[cell] >= 0) {
                int[] pair = ends[rotated[cell]];
                pair[pair[0] < 0 ? 0 : 1] = cell;
            }
            int[] encoded = new int[pairs];
            for (int i = 0; i < pairs; i++) encoded[i] = ends[i][0] * rotated.length + ends[i][1];
            Arrays.sort(encoded);
            String key = Arrays.toString(encoded);
            if (best == null || key.compareTo(best) < 0) best = key;
        }
        return best;
    }

    private static int check(int size, int pairs, int mode, Generator game, boolean symmetry) {
        Puzzle puzzle = new Puzzle(size, pairs, game.paths);
        Solver solver = new Solver(size, pairs);
        assert solver.unique(puzzle.terminal) : "not a proven, full unique puzzle";
        int wrong = solver.difficulty();
        assert solver.solutions == 1 && solver.visits <= 30000;
        HumanDifficulty human = HumanDifficulty.assess(size, puzzle.terminal);
        assert Generator.advancedGrade(size, pairs, wrong, human) == mode : "wrong tier";
        assert human.probeCells <= human.unresolvedCells && human.probeEdges <= human.unresolvedEdges;
        assert human.probePairs <= human.unresolvedPairs;
        if (symmetry) for (int t = 0; t < 8; t++) {
            HumanDifficulty other = HumanDifficulty.assess(size, transform(size, pairs, puzzle.terminal, t));
            assert other.unresolvedCells == human.unresolvedCells;
            assert other.unresolvedEdges == human.unresolvedEdges;
            assert other.unresolvedPairs == human.unresolvedPairs;
            assert other.probeCells == human.probeCells;
            assert other.probeEdges == human.probeEdges;
            assert other.probePairs == human.probePairs;
        }
        return wrong;
    }

    public static void main(String[] args) {
        int reserves = 0, generated = 0;
        for (int size = 8; size <= 10; size++) for (int pairs = size - 2; pairs <= size; pairs++) {
            for (int mode = 3; mode <= 4; mode++) {
                Set<String> reserveGeometries = new HashSet<>();
                for (int i = 0; i < Generator.advancedReserveCount(size, pairs, mode); i++) {
                    Generator reserve = Generator.advancedReserve(size, pairs, mode, i);
                    check(size, pairs, mode, reserve, i == 0);
                    assert reserveGeometries.add(geometry(size, pairs, reserve.terminal)) : "duplicate reserve geometry";
                    reserves++;
                }
                Set<Integer> layouts = new HashSet<>();
                for (int seed = 0; seed < 5; seed++) {
                    long code = seed * 987654321L + 54321;
                    Generator puzzle = Generator.generate(size, pairs, mode, code);
                    check(size, pairs, mode, puzzle, false);
                    layouts.add(Arrays.hashCode(puzzle.terminal));
                    assert Arrays.equals(puzzle.terminal, Generator.generate(size, pairs, mode, code).terminal);
                    generated++;
                }
                assert layouts.size() >= 3 : "insufficient layout variety";
            }
        }
        // Campaign challenge seeds exercise the same PlayRequest -> Puzzle -> Game path
        // as the app, including full completion and undo on each new level.
        for (int level = PlayRequest.BASE_CAMPAIGN_LEVELS + 1; level <= PlayRequest.MAX_CAMPAIGN_LEVEL; level++) {
            PlayRequest request = PlayRequest.campaign(level);
            Generator generatedLevel = Generator.generate(request.width, request.colors, request.mode, request.seed);
            check(request.width, request.colors, request.mode, generatedLevel, false);
            Game game = new Game(new Puzzle(request.width, request.colors, generatedLevel.paths));
            while (game.hintColor() >= 0) game.reveal(game.hintColor());
            assert game.won() && game.moves == request.colors;
            game.undo();
            assert !game.won();
        }
        // Obvious straight-row boards should be solved by elementary/probe rules, not rated advanced.
        int[] straight = new int[64]; Arrays.fill(straight, -1);
        for (int row = 0; row < 8; row++) straight[row * 8] = straight[row * 8 + 7] = row;
        HumanDifficulty obvious = HumanDifficulty.assess(8, straight);
        assert obvious.probeCells == 0 && obvious.probeEdges == 0 && obvious.probePairs == 0;
        // Strong tiers are not silently substituted on unsupported small boards.
        try { Generator.generate(7, 7, 3, 0); throw new AssertionError("unsupported size accepted"); }
        catch (IllegalArgumentException expected) { }
        System.out.println(reserves + " certified fallback boards and " + generated + " generated advanced boards + 18 campaign challenges verified");
    }
}
