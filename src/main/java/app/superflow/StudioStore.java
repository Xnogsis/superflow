package app.superflow;

import android.content.Context;
import android.util.AtomicFile;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Offline, per-level atomic records. Never stores or modifies campaign progress. */
final class StudioStore {
    private static final int SCHEMA = 1;
    private static final String TAG = "StudioStore";
    private static final String DRAFT = "INCOMPLETE";
    private static final int TITLE_LIMIT = 80;
    private final File directory;

    static final class Entry {
        final String id, title;
        final long created, updated;
        final int revision;
        final StudioDraft draft;
        final List<List<Integer>> solution;
        final String validation;
        // Last certified endpoint geometry survives edits to an unplayable draft.
        // This lets multiple draft saves (or an undo back to the same endpoints)
        // leave the player's progress revision unchanged until certification.
        private final String publishedGeometry;

        private Entry(String id, String title, long created, long updated, int revision,
                      StudioDraft draft, List<List<Integer>> solution, String validation,
                      String publishedGeometry) {
            this.id = id;
            this.title = title;
            this.created = created;
            this.updated = updated;
            this.revision = revision;
            this.draft = draft.copy();
            this.solution = copyPaths(solution);
            this.validation = validation;
            this.publishedGeometry = publishedGeometry;
        }

        boolean playable() { return revision > 0 && !solution.isEmpty(); }
    }

    StudioStore(Context context) { this(new File(context.getFilesDir(), "studio")); }

    // Separate path constructor for filesystem integration checks.
    StudioStore(File directory) {
        this.directory = directory;
        if (!directory.isDirectory() && !directory.mkdirs() && !directory.isDirectory())
            throw new UncheckedIOException(new IOException("Cannot create Studio storage"));
    }

    synchronized List<Entry> list() {
        File[] files = directory.listFiles();
        if (files == null) throw new UncheckedIOException(new IOException("Cannot list Studio storage"));
        Set<String> ids = new HashSet<>();
        for (File file : files) {
            String name = file.getName();
            // AtomicFile on old Android may have only a recoverable .bak file.
            if (name.endsWith(".json.bak")) name = name.substring(0, name.length() - 4);
            if (name.endsWith(".json")) {
                String id = name.substring(0, name.length() - 5);
                if (validId(id)) ids.add(id);
            }
        }
        List<Entry> result = new ArrayList<>();
        for (String id : ids) {
            try {
                Entry entry = get(id);
                if (entry != null) result.add(entry);
            } catch (IllegalStateException | UncheckedIOException corrupt) {
                // One damaged record must not hide or erase all other levels.
                Log.w(TAG, "Ignoring unreadable Studio record " + id, corrupt);
            }
        }
        result.sort(Comparator.comparingLong((Entry entry) -> entry.updated).reversed()
                .thenComparing(entry -> entry.id));
        return result;
    }

    synchronized Entry get(String id) {
        if (!validId(id)) return null;
        File base = base(id);
        if (!base.exists() && !new File(base.getPath() + ".bak").exists()) return null;
        byte[] bytes;
        try {
            bytes = new AtomicFile(base).readFully();
        } catch (IOException error) {
            throw new UncheckedIOException("Cannot read Studio record", error);
        }
        try {
            JSONObject json = new JSONObject(new String(bytes, StandardCharsets.UTF_8));
            if (integer(json.get("schema")) != SCHEMA || !id.equals(json.get("id")))
                throw new IllegalArgumentException("Unknown Studio record schema or identity");
            String title = normalizeTitle(json.getString("title"));
            long created = number(json.get("created")), updated = number(json.get("updated"));
            int revision = integer(json.get("revision"));
            String validation = json.getString("validation");
            String geometry = json.getString("publishedGeometry");
            JSONObject body = json.getJSONObject("draft");
            int size = integer(body.get("size"));
            if (!(body.get("drawMode") instanceof Boolean)) throw new IllegalArgumentException("Invalid mode");
            boolean drawMode = body.getBoolean("drawMode");
            List<List<Integer>> paths = readPaths(body.getJSONArray("paths"));
            StudioDraft draft = new StudioDraft(size, drawMode, paths.size());
            draft.paths.clear();
            draft.paths.addAll(paths);
            validateDraft(draft);
            if (body.has("beforeClear")) draft.loadClearRecovery(readPaths(body.getJSONArray("beforeClear")));
            List<List<Integer>> solution = readPaths(json.getJSONArray("solution"));
            if (revision < 0 || created < 0 || updated < created || validation.isEmpty()
                    || (revision == 0) != geometry.isEmpty() || !validStatus(validation, !solution.isEmpty()))
                throw new IllegalArgumentException("Invalid Studio metadata");
            if (!solution.isEmpty()) {
                validateSolution(draft, solution);
                if (revision == 0 || !geometry.equals(geometry(draft.size, solution)))
                    throw new IllegalArgumentException("Invalid playable revision");
            }
            return new Entry(id, title, created, updated, revision, draft, solution, validation, geometry);
        } catch (JSONException | IllegalArgumentException | ArithmeticException error) {
            throw new IllegalStateException("Unreadable Studio record " + id, error);
        }
    }

    synchronized Entry create(String title, StudioDraft draft) {
        validateDraft(draft);
        long now = Math.max(0L, System.currentTimeMillis());
        return write(new Entry(newId(), normalizeTitle(title), now, now, 0,
                draft, new ArrayList<>(), DRAFT, ""));
    }

    synchronized Entry updateDraft(String id, String title, StudioDraft draft) {
        Entry previous = get(id);
        if (previous == null) return null;
        validateDraft(draft);
        String name = normalizeTitle(title);
        boolean unchanged = sameDraft(previous.draft, draft);
        if (unchanged && previous.title.equals(name)
                && java.util.Objects.equals(previous.draft.clearRecoveryPaths(), draft.clearRecoveryPaths())) return previous;
        return write(new Entry(id, name, previous.created, touched(previous), previous.revision,
                draft, unchanged ? previous.solution : new ArrayList<>(),
                unchanged ? previous.validation : DRAFT, previous.publishedGeometry));
    }

    synchronized Entry savePlayable(String id, String title, StudioDraft draft,
                                    List<List<Integer>> solution, String validation) {
        Entry previous = get(id);
        if (previous == null) return null;
        validateDraft(draft);
        validateSolution(draft, solution);
        if (!validStatus(validation, true))
            throw new IllegalArgumentException("Missing playable validation");
        String geometry = geometry(draft.size, solution);
        int revision = geometry.equals(previous.publishedGeometry)
                ? previous.revision : Math.addExact(previous.revision, 1);
        return write(new Entry(id, normalizeTitle(title), previous.created, touched(previous),
                revision, draft, solution, validation, geometry));
    }

    synchronized Entry rename(String id, String title) {
        Entry previous = get(id);
        if (previous == null) return null;
        String name = normalizeTitle(title);
        if (previous.title.equals(name)) return previous;
        return write(new Entry(id, name, previous.created, touched(previous), previous.revision,
                previous.draft, previous.solution, previous.validation, previous.publishedGeometry));
    }

    synchronized Entry duplicate(String id) {
        return duplicate(id, null);
    }

    synchronized Entry duplicate(String id, String title) {
        Entry previous = get(id);
        if (previous == null) return null;
        long now = Math.max(0L, System.currentTimeMillis());
        boolean playable = previous.playable();
        String name = title == null ? limitTitle(previous.title, TITLE_LIMIT - 5).trim() + " copy"
                : normalizeTitle(title);
        return write(new Entry(newId(), name, now, now, playable ? 1 : 0, previous.draft,
                previous.solution, playable ? previous.validation : DRAFT,
                playable ? previous.publishedGeometry : ""));
    }

    synchronized void delete(String id) {
        if (!validId(id)) return;
        File base = base(id);
        new AtomicFile(base).delete();
        if (base.exists() || new File(base.getPath() + ".bak").exists()
                || new File(base.getPath() + ".new").exists())
            throw new UncheckedIOException(new IOException("Cannot delete Studio record"));
    }

    private Entry write(Entry entry) {
        try {
            JSONObject draft = new JSONObject().put("size", entry.draft.size)
                    .put("drawMode", entry.draft.drawMode).put("paths", writePaths(entry.draft.paths));
            List<List<Integer>> beforeClear = entry.draft.clearRecoveryPaths();
            if (beforeClear != null) draft.put("beforeClear", writePaths(beforeClear));
            JSONObject json = new JSONObject().put("schema", SCHEMA).put("id", entry.id)
                    .put("title", entry.title).put("created", entry.created).put("updated", entry.updated)
                    .put("revision", entry.revision).put("validation", entry.validation)
                    .put("publishedGeometry", entry.publishedGeometry)
                    .put("draft", draft).put("solution", writePaths(entry.solution));
            byte[] bytes = json.toString().getBytes(StandardCharsets.UTF_8);
            AtomicFile file = new AtomicFile(base(entry.id));
            FileOutputStream stream = null;
            try {
                stream = file.startWrite();
                stream.write(bytes);
                stream.getFD().sync();
                file.finishWrite(stream);
            } catch (IOException error) {
                file.failWrite(stream);
                throw new UncheckedIOException("Cannot save Studio record", error);
            }
            // AtomicFile.finishWrite returns void; check actual committed data so a
            // failed final rename or disk error cannot be reported as a success.
            if (!java.util.Arrays.equals(bytes, file.readFully()))
                throw new IOException("Studio write did not commit");
            return entry;
        } catch (JSONException error) {
            throw new IllegalArgumentException("Cannot encode Studio record", error);
        } catch (IOException error) {
            throw new UncheckedIOException("Cannot verify Studio record", error);
        }
    }

    private File base(String id) { return new File(directory, id + ".json"); }

    private String newId() {
        String id;
        do { id = UUID.randomUUID().toString(); }
        while (base(id).exists() || new File(base(id).getPath() + ".bak").exists());
        return id;
    }

    private static boolean validId(String id) {
        try { return id != null && UUID.fromString(id).toString().equals(id); }
        catch (IllegalArgumentException invalid) { return false; }
    }

    private static long touched(Entry previous) {
        return Math.max(System.currentTimeMillis(), previous.updated == Long.MAX_VALUE
                ? Long.MAX_VALUE : previous.updated + 1);
    }

    private static boolean validStatus(String status, boolean playable) {
        if (!playable) return DRAFT.equals(status);
        return "UNIQUE".equals(status) || "MULTIPLE".equals(status) || "UNVERIFIED".equals(status);
    }

    private static String normalizeTitle(String title) {
        String value = title == null ? "" : title.trim();
        return value.isEmpty() ? "Untitled level" : limitTitle(value, TITLE_LIMIT).trim();
    }

    private static String limitTitle(String value, int limit) {
        return value.codePointCount(0, value.length()) <= limit ? value
                : value.substring(0, value.offsetByCodePoints(0, limit));
    }

    private static List<List<Integer>> copyPaths(List<List<Integer>> paths) {
        List<List<Integer>> copy = new ArrayList<>();
        for (List<Integer> path : paths) copy.add(new ArrayList<>(path));
        return copy;
    }

    private static JSONArray writePaths(List<List<Integer>> paths) {
        JSONArray output = new JSONArray();
        for (List<Integer> path : paths) {
            JSONArray row = new JSONArray();
            for (int cell : path) row.put(cell);
            output.put(row);
        }
        return output;
    }

    private static List<List<Integer>> readPaths(JSONArray array) throws JSONException {
        if (array.length() > 10) throw new IllegalArgumentException("Too many Studio paths");
        List<List<Integer>> result = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            JSONArray row = array.getJSONArray(i);
            if (row.length() > 100) throw new IllegalArgumentException("Too many Studio cells");
            List<Integer> path = new ArrayList<>();
            for (int j = 0; j < row.length(); j++) path.add(integer(row.get(j)));
            result.add(path);
        }
        return result;
    }

    private static long number(Object value) {
        if (!(value instanceof Integer) && !(value instanceof Long))
            throw new IllegalArgumentException("Expected integer Studio metadata");
        return ((Number) value).longValue();
    }

    private static int integer(Object value) { return Math.toIntExact(number(value)); }

    private static void validateDraft(StudioDraft draft) {
        if (draft == null || draft.size < 5 || draft.size > 10 || draft.paths.size() < 2
                || draft.paths.size() > 10 || 2 * draft.paths.size() > draft.size * draft.size)
            throw new IllegalArgumentException("Invalid Studio draft dimensions");
        validatePaths(draft.size, draft.paths, draft.drawMode, false);
    }

    private static void validatePaths(int size, List<List<Integer>> paths, boolean adjacent, boolean full) {
        int area = size * size, count = 0;
        boolean[] occupied = new boolean[area];
        for (List<Integer> path : paths) {
            if (path == null || (!adjacent && path.size() > 2) || (full && path.size() < 2))
                throw new IllegalArgumentException("Invalid Studio path length");
            int previous = -1;
            for (Integer cell : path) {
                if (cell == null || cell < 0 || cell >= area || occupied[cell])
                    throw new IllegalArgumentException("Overlapping or out-of-bounds Studio cell");
                if (adjacent && previous >= 0 && Math.abs(previous / size - cell / size)
                        + Math.abs(previous % size - cell % size) != 1)
                    throw new IllegalArgumentException("Nonadjacent Studio path cells");
                occupied[cell] = true;
                previous = cell;
                count++;
            }
        }
        if (full && count != area) throw new IllegalArgumentException("Studio solution must fill every cell");
    }

    private static void validateSolution(StudioDraft draft, List<List<Integer>> solution) {
        if (solution == null || solution.size() != draft.paths.size())
            throw new IllegalArgumentException("Studio solution colors differ from draft");
        validatePaths(draft.size, solution, true, true);
        for (int i = 0; i < solution.size(); i++) {
            List<Integer> input = draft.paths.get(i), solved = solution.get(i);
            if (input.size() < 2) throw new IllegalArgumentException("Missing Studio endpoints");
            if (draft.drawMode) {
                if (!samePath(input, solved)) throw new IllegalArgumentException("Studio solution differs from drawn path");
            } else {
                if (!samePair(input, solved)) throw new IllegalArgumentException("Studio solution differs from placed dots");
            }
        }
    }

    private static boolean samePair(List<Integer> a, List<Integer> b) {
        int first = a.get(0), last = a.get(a.size() - 1);
        int bFirst = b.get(0), bLast = b.get(b.size() - 1);
        return (first == bFirst && last == bLast) || (first == bLast && last == bFirst);
    }

    private static boolean samePath(List<Integer> a, List<Integer> b) {
        if (a.equals(b)) return true;
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++)
            if (!a.get(i).equals(b.get(b.size() - 1 - i))) return false;
        return true;
    }

    private static boolean sameDraft(StudioDraft a, StudioDraft b) {
        if (a.size != b.size || a.drawMode != b.drawMode || a.paths.size() != b.paths.size()) return false;
        for (int i = 0; i < a.paths.size(); i++) if (!samePath(a.paths.get(i), b.paths.get(i))) return false;
        return true;
    }

    // A revision describes the actual playable endpoint geometry, not the title,
    // orientation used to draw each pipe, or a selected alternative solution.
    private static String geometry(int size, List<List<Integer>> paths) {
        StringBuilder key = new StringBuilder().append(size).append(':').append(paths.size());
        for (List<Integer> path : paths) {
            int first = path.get(0), last = path.get(path.size() - 1);
            key.append(':').append(Math.min(first, last)).append('-').append(Math.max(first, last));
        }
        return key.toString();
    }
}
