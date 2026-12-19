package awt;

/** Stands in for java.awt.HeadlessException on Android. */
public class HeadlessException extends UnsupportedOperationException {
    public HeadlessException() {
    }

    public HeadlessException(String msg) {
        super(msg);
    }
}
