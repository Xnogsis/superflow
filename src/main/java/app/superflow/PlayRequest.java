package app.superflow;

import java.time.LocalDate;

/** The exact puzzle requested by the player, independent of the last opened puzzle. */
final class PlayRequest {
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
        int size = 5 + (number - 1) / 10;
        int mode = (number - 1) % 10 / 4;
        return new PlayRequest(number, size, size - mode, mode, number);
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
        if (state[0] < -1 || state[0] > 60 || state[1] < 5 || state[1] > 10
                || state[2] < state[1] - 2 || state[2] > state[1]
                || state[3] < 0 || state[3] > 2) return null;
        return new PlayRequest((int) state[0], (int) state[1], (int) state[2], (int) state[3], state[4]);
    }
}
