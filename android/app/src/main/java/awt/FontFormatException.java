package awt;

/** Stands in for java.awt.FontFormatException on Android. */
public class FontFormatException extends Exception {
    public FontFormatException(String reason) {
        super(reason);
    }
}
