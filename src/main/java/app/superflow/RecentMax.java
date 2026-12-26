package app.superflow;

import java.util.*;

/** A small recent-geometry window, independent of saved seeds and progress. */
final class RecentMax {
    static final int LIMIT = 8, ATTEMPTS = 4;
    static String key(PlayRequest request) {
        return "max-recent/" + request.width + "/" + request.colors;
    }
    static List<String> decode(String encoded) {
        List<String> history = new ArrayList<>();
        for (String geometry : encoded.split("\n")) {
            if (!geometry.isEmpty() && !history.contains(geometry)) history.add(geometry);
            if (history.size() == LIMIT) break;
        }
        return history;
    }
    // Higher is preferred: unseen first, then least recently opened.
    static int rank(List<String> history, String geometry) {
        int at = history.indexOf(geometry);
        return at < 0 ? LIMIT : at;
    }
    static String remember(String encoded, String geometry) {
        List<String> history = decode(encoded);
        history.remove(geometry);
        history.add(0, geometry);
        if (history.size() > LIMIT) history.remove(history.size() - 1);
        return String.join("\n", history);
    }
}
