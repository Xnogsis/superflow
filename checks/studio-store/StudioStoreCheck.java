package app.superflow;

import android.util.AtomicFile;
import java.io.File;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

/** Studio storage host checks; uses test-only Android doubles plus Android-compatible JSON. */
public final class StudioStoreCheck {
    private static List<Integer> path(Integer... cells) { return new ArrayList<>(Arrays.asList(cells)); }

    private static List<List<Integer>> solution(boolean second) {
        List<List<Integer>> answer = new ArrayList<>();
        answer.add(path(0, 1, 2, 3, 4));
        answer.add(second
                ? path(5, 10, 15, 16, 11, 6, 7, 12, 17, 18, 13, 8, 9, 14, 19, 24, 23, 22, 21, 20)
                : path(5, 6, 7, 8, 9, 14, 13, 12, 11, 10, 15, 16, 17, 18, 19, 24, 23, 22, 21, 20));
        return answer;
    }

    private static StudioDraft dots(List<List<Integer>> paths) {
        StudioDraft draft = new StudioDraft(5, false, paths.size());
        for (int c = 0; c < paths.size(); c++) {
            List<Integer> path = paths.get(c);
            draft.paths.get(c).add(path.get(0));
            draft.paths.get(c).add(path.get(path.size() - 1));
        }
        return draft;
    }

    private static StudioDraft drawing(List<List<Integer>> paths) {
        StudioDraft draft = new StudioDraft(5, true, paths.size());
        for (int c = 0; c < paths.size(); c++) draft.paths.get(c).addAll(paths.get(c));
        return draft;
    }

    private static void rejects(Runnable action) {
        try { action.run(); throw new AssertionError("Expected invalid draft/solution"); }
        catch (IllegalArgumentException expected) {}
    }

    public static void main(String[] args) throws Exception {
        File directory = Files.createTempDirectory("studio-storage-check").toFile();
        StudioStore store = new StudioStore(directory);
        List<List<Integer>> a = solution(false), aAlternate = solution(true);
        StudioDraft original = dots(a);
        StudioStore.Entry e = store.create("  Puzzle A  ", original);
        String id = e.id;
        assert e.title.equals("Puzzle A") && e.revision == 0 && !e.playable();
        assert store.list().size() == 1 && store.get(id).draft.paths.equals(original.paths);
        e = store.savePlayable(id, e.title, original, a, "MULTIPLE");
        assert e.playable() && e.revision == 1 && e.solution.equals(a);
        long created = e.created;

        // Reopening store must reproduce immutable saved state.
        StudioStore reopened = new StudioStore(directory);
        e = reopened.get(id);
        assert e.revision == 1 && e.created == created && e.playable() && e.solution.equals(a);
        e.draft.paths.get(0).clear();
        e.solution.get(0).clear();
        assert reopened.get(id).draft.paths.equals(original.paths) && reopened.get(id).solution.equals(a);

        e = store.rename(id, "Renamed");
        assert e.title.equals("Renamed") && e.revision == 1 && e.playable() && e.created == created;
        StudioDraft reverse = original.copy();
        Collections.reverse(reverse.paths.get(0));
        e = store.updateDraft(id, "Renamed", reverse);
        assert e.revision == 1 && e.playable();
        e = store.savePlayable(id, e.title, reverse, aAlternate, "MULTIPLE");
        assert e.revision == 1 && e.solution.equals(aAlternate);

        // Editing drafts never creates extra progress generations.
        StudioDraft partial = original.copy();
        partial.paths.get(0).remove(1);
        e = store.updateDraft(id, e.title, partial);
        assert e.revision == 1 && !e.playable() && e.validation.equals("INCOMPLETE");
        assert new StudioStore(directory).get(id).draft.paths.equals(partial.paths);
        partial.paths.get(1).remove(1);
        e = store.updateDraft(id, e.title, partial);
        assert e.revision == 1 && !e.playable();
        e = store.updateDraft(id, e.title, original);
        assert e.revision == 1 && !e.playable();
        e = store.savePlayable(id, e.title, original, a, "MULTIPLE");
        assert e.revision == 1 && e.playable();

        // Exercise the same clear -> autosave -> reopen path used by StudioEditor.
        for (boolean drawnMode : new boolean[]{false,true}) {
            StudioDraft initial = drawnMode ? drawing(a) : dots(a);
            StudioStore.Entry temp = store.create("Clear recovery", initial);
            String tempId = temp.id;
            temp = store.savePlayable(tempId, temp.title, initial, a, "MULTIPLE");
            StudioDraft editor = store.get(tempId).draft.copy();
            editor.clear();
            assert editor.filled() == 0 && editor.canUndo();
            AtomicFile.dropNextCommit = true;
            try { store.updateDraft(tempId, temp.title, editor); throw new AssertionError("Clear commit failure not detected"); }
            catch (UncheckedIOException expected) {}
            assert store.get(tempId).playable() && store.get(tempId).draft.paths.equals(initial.paths);
            temp = store.updateDraft(tempId, temp.title, editor);
            assert !temp.playable() && temp.revision == 1;
            assert editor.undo() && editor.paths.equals(initial.paths); // Immediate undo control.
            temp = store.updateDraft(tempId, temp.title, editor);
            editor.clear();
            temp = store.updateDraft(tempId, "Renamed while blank", editor);
            StudioStore afterRestart = new StudioStore(directory);
            StudioStore.Entry blank = afterRestart.get(tempId);
            assert blank.title.equals("Renamed while blank") && blank.draft.filled() == 0 && blank.revision == 1;
            StudioDraft restoredEditor = blank.draft.copy();
            assert restoredEditor.canUndo() && restoredEditor.undo() && restoredEditor.paths.equals(initial.paths);
            temp = afterRestart.updateDraft(tempId, blank.title, restoredEditor);
            assert temp.revision == 1 && !temp.playable();
            assert afterRestart.savePlayable(tempId, temp.title, restoredEditor, a, "MULTIPLE").revision == 1;
            restoredEditor.clear();
            temp = afterRestart.updateDraft(tempId, temp.title, restoredEditor);
            StudioDraft newWork = new StudioStore(directory).get(tempId).draft.copy();
            if (drawnMode) { assert newWork.beginStroke(0,8); assert newWork.dragStroke(9); newWork.endStroke(false); }
            else assert newWork.placeDot(0,8);
            afterRestart.updateDraft(tempId, temp.title, newWork);
            StudioDraft reopenedEdit = new StudioStore(directory).get(tempId).draft.copy();
            assert reopenedEdit.paths.equals(newWork.paths) && !reopenedEdit.canUndo();
            store.delete(tempId);
        }

        // Make a genuinely different endpoint layout and certify it exactly once.
        List<List<Integer>> b = Arrays.asList(
                path(0, 1, 2, 3, 4, 9, 8, 7, 6, 5),
                path(10, 11, 12, 13, 14, 19, 18, 17, 16, 15, 20, 21, 22, 23, 24));
        StudioDraft changed = dots(b);
        e = store.updateDraft(id, e.title, changed);
        assert e.revision == 1 && !e.playable();
        e = store.savePlayable(id, e.title, changed, b, "UNIQUE");
        assert e.revision == 2 && e.playable();
        assert store.savePlayable(id, e.title, changed, b, "UNIQUE").revision == 2;

        // Drawing mode shares endpoint revision, but must match drawn witness.
        StudioDraft drawn = drawing(b);
        e = store.updateDraft(id, e.title, drawn);
        assert !e.playable() && e.revision == 2;
        rejects(() -> store.savePlayable(id, "Renamed", drawn, a, "UNIQUE"));
        e = store.savePlayable(id, e.title, drawn, b, "UNVERIFIED");
        assert e.playable() && e.revision == 2;
        List<List<Integer>> incomplete = Arrays.asList(path(0,1,2), path(3,4));
        rejects(() -> store.savePlayable(id, "Renamed", changed, incomplete, "UNIQUE"));
        rejects(() -> store.savePlayable(id, "Renamed", changed, b, "IMPOSSIBLE"));
        StudioDraft overlapping = original.copy();
        overlapping.paths.get(1).set(1, 0);
        rejects(() -> store.updateDraft(id, "Renamed", overlapping));

        // New IDs must never inherit progress, even for exact copies.
        String title80 = "😀".repeat(85);
        e = store.rename(id, title80);
        assert e.title.codePointCount(0, e.title.length()) == 80 && e.revision == 2;
        StudioStore.Entry copy = store.duplicate(id);
        assert !copy.id.equals(id) && copy.revision == 1 && copy.playable();
        assert copy.title.endsWith(" copy") && copy.title.codePointCount(0, copy.title.length()) <= 80;
        assert copy.draft.paths.equals(drawn.paths) && copy.solution.equals(b);
        String copyId = copy.id;

        // Test-only AtomicFile fault injection: a failed commit is not success.
        AtomicFile.dropNextCommit = true;
        try { store.rename(id, "Must not commit"); throw new AssertionError("Failed commit not detected"); }
        catch (UncheckedIOException expected) {}
        assert store.get(id).title.equals(e.title) && store.get(id).revision == 2;

        // Simulate recovery of an interrupted older Android AtomicFile save.
        File file = new File(directory, id + ".json");
        Files.move(file.toPath(), new File(file.getPath() + ".bak").toPath());
        assert store.list().stream().anyMatch(entry -> entry.id.equals(id));
        assert store.get(id).playable() && file.exists();
        Files.writeString(new File(file.getPath() + ".new").toPath(), "partial replacement", StandardCharsets.UTF_8);
        assert store.get(id).playable();

        // Corrupt one record: healthy entries remain browsable and no silent deletion.
        StudioStore.Entry damaged = store.create("Damaged", original);
        String bad = damaged.id;
        Files.writeString(new File(directory, bad + ".json").toPath(), "{not-json", StandardCharsets.UTF_8);
        assert store.list().size() == 2;
        try { store.get(bad); throw new AssertionError("Corrupt record not surfaced"); }
        catch (IllegalStateException expected) {}
        assert new File(directory, bad + ".json").isFile();
        assert store.get("../escape") == null;
        store.delete("../escape");
        store.delete(bad);
        store.delete(copyId);
        assert store.get(copyId) == null && store.get(bad) == null && store.list().size() == 1;
        store.delete(id);
        assert store.get(id) == null && store.list().isEmpty();
        assert directory.delete();
        System.out.println("Studio store checks passed");
    }
}
