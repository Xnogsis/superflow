package android.util;
import java.io.*;
import java.nio.file.*;
/** Host-only AtomicFile behavioral double. Uses a separate same-directory
 * pending file and atomic replacement; legacy backup recovery mimics Android.
 * Tests storage logic, not actual Android framework/device behavior. */
public final class AtomicFile {
    private final File base, pending, backup;
    public static boolean dropNextCommit;
    public AtomicFile(File base) {
        this.base = base;
        pending = new File(base.getPath() + ".new");
        backup = new File(base.getPath() + ".bak");
    }
    public FileOutputStream startWrite() throws IOException {
        recover();
        return new FileOutputStream(pending);
    }
    public void finishWrite(FileOutputStream stream) {
        try {
            stream.getFD().sync();
            stream.close();
            if (dropNextCommit) {
                dropNextCommit = false;
                pending.delete();
                return;
            }
            Files.move(pending.toPath(), base.toPath(), StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException error) { throw new UncheckedIOException(error); }
    }
    public void failWrite(FileOutputStream stream) {
        if (stream != null) try { stream.close(); } catch (IOException ignored) {}
        pending.delete();
    }
    public byte[] readFully() throws IOException {
        recover();
        if (base.exists()) pending.delete();
        return Files.readAllBytes(base.toPath());
    }
    private void recover() throws IOException {
        if (backup.exists()) Files.move(backup.toPath(), base.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }
    public void delete() { base.delete(); pending.delete(); backup.delete(); }
}
