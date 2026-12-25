# Studio storage host regression check

This check compiles the actual app `StudioStore`, `StudioDraft`, and `SparseSolver`
using JDK 17. The test-only Android stand-ins under `stubs/` implement the small
subset of `Context`, `Log`, and `AtomicFile` needed by the store. The AtomicFile
stand-in uses a pending file and an atomic filesystem replacement, supports
legacy backup recovery, and permits an intentional failed-commit injection.
The JSON implementation is the Android-derived standalone
`com.vaadin.external.google:android-json:0.0.20131108.vaadin1`; Android itself
provides `org.json` at runtime. No production dependency is added.

Run from repository root with JDK 17 on your PATH:

```sh
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
curl -fLsS \
  https://repo.maven.apache.org/maven2/com/vaadin/external/google/android-json/0.0.20131108.vaadin1/android-json-0.0.20131108.vaadin1.jar \
  -o "$WORK/android-json.jar"
echo "dfb7bae2f404cfe0b72b4d23944698cb716b7665171812a0a4d0f5926c0fac79  $WORK/android-json.jar" | sha256sum -c
mkdir "$WORK/classes"
javac -cp "$WORK/android-json.jar" -d "$WORK/classes" \
  $(find checks/studio-store/stubs -name '*.java') \
  checks/studio-store/StudioStoreCheck.java \
  src/main/java/app/superflow/StudioStore.java \
  src/main/java/app/superflow/StudioDraft.java \
  src/main/java/app/superflow/SparseSolver.java
java -ea -cp "$WORK/classes:$WORK/android-json.jar" app.superflow.StudioStoreCheck
```

The check covers creation, reload of drafts and playable levels, stable revisions
across rename and alternative solutions to identical endpoints, changed geometry,
draft autosaves and revert, valid/invalid solution and draft data, independent
duplicate identity, title truncation, interrupted and failed writes, record
corruption isolation, and deletion. Intentional corrupt-record warnings are
expected. This is a host simulation of Android storage behavior, not an emulator
or physical-device test. On-device verification should additionally kill and
restart the app during editing, reopen the level browser, and check progress
retention/reset through the actual play UI.
