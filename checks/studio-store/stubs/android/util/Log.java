package android.util;
/** Host-only test stand-in, records intentional corrupt-record warnings. */
public final class Log {
    public static int w(String tag, String message, Throwable error) {
        System.err.println(tag + ": " + message);
        return 0;
    }
}
