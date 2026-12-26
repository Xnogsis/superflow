package app.superflow;

import java.time.LocalDate;

/** The exact puzzle requested by the player, independent of the last opened puzzle. */
final class PlayRequest {
    static final int BASE_CAMPAIGN_LEVELS = 60;
    static final int ADVANCED_MIN_SIZE = 8;
    static final int HARD = 2, EXPERT = 3, MASTER = 4, MAX = 5;
    static final int ADVANCED_LEVELS_PER_MODE = 9;
    static final int MAX_CAMPAIGN_LEVEL = BASE_CAMPAIGN_LEVELS + 2 * ADVANCED_LEVELS_PER_MODE;

    final int number, width, colors, mode;
    final long seed;

    PlayRequest(int number, int width, int colors, int mode, long seed) {
        this.number = number;
        this.width = width;
        this.colors = colors;
        this.mode = mode;
        this.seed = seed;
    }

    static PlayRequest campaign(int number) {
        if (number < 1 || number > MAX_CAMPAIGN_LEVEL) throw new IllegalArgumentException("Invalid level");
        if (number <= BASE_CAMPAIGN_LEVELS) {
            int size = 5 + (number - 1) / 10;
            int mode = (number - 1) % 10 / 4;
            return new PlayRequest(number, size, size - mode, mode, number);
        }
        int offset = number - BASE_CAMPAIGN_LEVELS - 1;
        int mode = EXPERT + offset / ADVANCED_LEVELS_PER_MODE;
        int withinMode = offset % ADVANCED_LEVELS_PER_MODE;
        int size = ADVANCED_MIN_SIZE + withinMode / 3;
        return new PlayRequest(number, size, size - 2 + withinMode % 3, mode, number);
    }

    static int advancedLevel(int size, int pairs, int mode) {
        if (size < ADVANCED_MIN_SIZE || size > 10 || pairs < size - 2 || pairs > size
                || mode < EXPERT || mode > MASTER) throw new IllegalArgumentException("Invalid advanced level");
        return BASE_CAMPAIGN_LEVELS + 1 + (mode - EXPERT) * ADVANCED_LEVELS_PER_MODE
                + (size - ADVANCED_MIN_SIZE) * 3 + pairs - size + 2;
    }

    static int maxMode(int size) {
        return size >= ADVANCED_MIN_SIZE ? MASTER : HARD;
    }

    static int coerceMode(int size, int mode) {
        return Math.max(0, Math.min(maxMode(size), mode));
    }

    static int customMaxMode(int size) {
        for (int colors = 3; colors <= 5; colors++)
            if (sparseSupported(size, colors, MAX)) return MAX;
        return maxMode(size);
    }

    static int coerceCustomMode(int size, int mode) {
        return Math.max(0, Math.min(customMaxMode(size), mode));
    }

    static boolean sparseSupported(int size, int colors, int mode) {
        if (size < ADVANCED_MIN_SIZE || size > 10 || colors < 3 || colors > 5 || colors >= size - 2)
            return false;
        return mode == MAX ? SparseGenerator.supportsMax(size, colors)
                : mode >= EXPERT && mode <= MASTER && SparseGenerator.supports(size, colors, mode);
    }

    static int coercePairs(int size, int colors, int mode) {
        if (sparseSupported(size, colors, mode)) return colors;
        if (mode == MAX) {
            int closest = -1;
            for (int p = 3; p <= 5; p++)
                if (sparseSupported(size, p, mode) && (closest == -1
                        || Math.abs((long) p - colors) < Math.abs((long) closest - colors))) closest = p;
            if (closest != -1) return closest;
            throw new IllegalArgumentException("No certified Max pairs for this size");
        }
        return Math.max(size - 2, Math.min(size, colors));
    }

    static PlayRequest custom(int width, int colors, int mode, long seed) {
        int size = Math.max(5, Math.min(10, width));
        mode = coerceCustomMode(size, mode);
        return new PlayRequest(0, size, coercePairs(size, colors, mode), mode, seed);
    }

    static PlayRequest daily(LocalDate date) {
        return new PlayRequest(-1, 8, 6, 2, date.toEpochDay());
    }

    String key() {
        return "v2/" + number + "/" + width + "/" + colors + "/" + mode + "/" + seed;
    }

    long[] state() {
        return new long[]{number, width, colors, mode, seed};
    }

    static PlayRequest fromState(long[] state) {
        if (state == null || state.length != 5) return null;
        if (state[0] < -1 || state[0] > MAX_CAMPAIGN_LEVEL || state[1] < 5 || state[1] > 10
                || state[2] < 3 || state[2] > state[1]
                || state[3] < 0 || state[3] > (state[0] == 0
                    ? customMaxMode((int) state[1]) : maxMode((int) state[1]))) return null;
        if (state[3] == MAX && !sparseSupported((int) state[1], (int) state[2], MAX)) return null;
        if (state[2] < state[1] - 2 && (state[0] != 0
                || !sparseSupported((int) state[1], (int) state[2], (int) state[3]))) return null;
        return new PlayRequest((int) state[0], (int) state[1], (int) state[2], (int) state[3], state[4]);
    }
}
