package awt;

/** Stands in for java.awt.IllegalComponentStateException on Android. */
public class IllegalComponentStateException extends IllegalStateException {
    public IllegalComponentStateException(String s) {
        super(s);
    }
}
