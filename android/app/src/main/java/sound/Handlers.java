package sound;

/** The main thread's handler, for the end-of-sound callbacks. */
final class Handlers {
    private static android.os.Handler main;

    private Handlers() {
    }

    static synchronized android.os.Handler main() {
        if (main == null) {
            main = new android.os.Handler(android.os.Looper.getMainLooper());
        }
        return main;
    }
}
