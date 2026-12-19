package awt.geom;

/** Stands in for java.awt.geom.IllegalPathStateException on Android. */
public class IllegalPathStateException extends RuntimeException {
    public IllegalPathStateException() {
    }

    public IllegalPathStateException(String s) {
        super(s);
    }
}
