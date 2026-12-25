package android.content;
import java.io.File;
/** Host-only test stand-in; production uses Android Context. */
public abstract class Context {
    public abstract File getFilesDir();
}
