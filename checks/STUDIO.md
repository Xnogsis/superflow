# Level Studio

Authored levels are entirely local and separate from generated requests. Main menu
→ My Levels → Create level offers 5–10 square boards, 2–10 colors, and either
complete routes or endpoint placement. Validated full-cover solutions are stored
with versioned, atomic app-private records. A solver search stops at two solutions,
the visit budget, or cancellation. Known solutions can be played even if uniqueness
is unverified; impossible/incomplete/no-known-solution boards remain drafts.

Player progress is in the authored/<UUID>/<revision> namespace, distinct from the
existing v2 generated/campaign/daily slots. A title change does not change geometry.
Authored revisions track the color-labeled endpoint pairs, not direction or which
valid solution is stored. Editing an existing playable board has an explicit warning;
duplicate first to keep the playable original. Test play never writes progress and
returns to the editor's in-memory history; a configuration change during testing
returns to the last autosaved draft instead.

## Checks

* StudioDraftCheck: exact solver statuses, both editor modes, collision and out-of-board
  protection, cancellation, undo/redo, moving dots, copy isolation, adjacent endpoints
  and unchanged game win mechanics.
* studio-store/README.md: runnable storage/revision/corruption tests using host doubles.
* Existing game, gesture, save, dense and sparse solver checks remain applicable.
* Android assembleDebug and lintDebug check the native integration.

## Physical-device smoke test (not covered by the host tests)

1. Create a 5×5 draw-mode board, 5 colors. Draw each horizontal row from left to right,
   validate (unique), test play, return, undo/redo a stroke, validate and save.
2. Create the same board in dot mode by placing matching dots at row ends.
   Try moving a dot to a free tile, undo and validate again. Save as a different name.
3. Play the saved board, draw a pipe, leave and reopen; the saved partial path must remain.
   Rename the level, reopen (same progress), then duplicate (empty progress).
4. Edit duplicate, change a dot, check validation, and save when playable; original
   remains untouched. An invalid edit autosaves as a draft, not a playable level.
5. Test play never affects the saved board or existing campaign/daily/custom progress.
   Turn Endless mode on; completing a handmade level returns to My Levels manually.
6. Rotate/relaunch during editing and after partial gameplay; the draft and play progress
   should survive. Rotate while a validation is in progress; old solver result must
   not overwrite new screen state. Search/filter/sort, delete a duplicate, reopen library.
7. On disposable nonempty drafts in both modes, Clear all, return to My Levels,
   reopen, and tap Undo; repeat with rotation and process restart. Check immediate
   Undo, repeated Clear on an empty board, and Undo/Redo. A title edit should not
   remove recovery. After a new board edit, reopen and check that Undo cannot
   overwrite the newer work with the previous clear checkpoint. On an edited
   playable level, revalidate/save the recovered original geometry and verify
   progress remains in the original revision.
