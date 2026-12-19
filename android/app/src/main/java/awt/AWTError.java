package awt;

/** Stands in for java.awt.AWTError on Android. */
public class AWTError extends Error {
    public AWTError(String msg) {
        super(msg);
    }
}
