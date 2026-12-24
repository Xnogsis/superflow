package app.superflow;

/** Haptic cadence tracks real pipe changes, never raw finger samples. */
final class DragHaptics {
    static final int NONE = 0, STEP = 1, CONNECT = 2;
    private static final long STEP_INTERVAL_MS = 150, CONNECT_INTERVAL_MS = 200;
    final int strength;
    private long lastFeedback = -1, lastConnect = -1;

    DragHaptics(int strength) { this.strength = Math.max(0, Math.min(3, strength)); }

    static final class State {
        final int color, head;
        final boolean connected;
        State(int color, int head, boolean connected) {
            this.color = color; this.head = head; this.connected = connected;
        }
    }

    static State capture(Game game) {
        int color = game.dragColor();
        if (color < 0 || game.paths.get(color).isEmpty()) return new State(-1, -1, false);
        java.util.List<Integer> path = game.paths.get(color);
        return new State(color, path.get(path.size() - 1), game.connected(color));
    }

    int transition(State before, State after, long eventTime) {
        if (strength == 0 || before.color < 0 || before.color != after.color) return NONE;
        if (!before.connected && after.connected) {
            if (lastConnect >= 0 && eventTime - lastConnect < CONNECT_INTERVAL_MS) return NONE;
            lastFeedback = lastConnect = eventTime;
            return CONNECT;
        }
        if (strength == 1 || before.head == after.head || after.connected) return NONE;
        if (lastFeedback >= 0 && eventTime - lastFeedback < STEP_INTERVAL_MS) return NONE;
        lastFeedback = eventTime;
        return STEP;
    }
}
