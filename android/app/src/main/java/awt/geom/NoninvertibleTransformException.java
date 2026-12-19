package awt.geom;

/** Stands in for java.awt.geom.NoninvertibleTransformException on Android. */
public class NoninvertibleTransformException extends Exception {
    public NoninvertibleTransformException(String s) {
        super(s);
    }
}
