package swing;

/** Stands in for javax.swing.UnsupportedLookAndFeelException on Android. */
public class UnsupportedLookAndFeelException extends Exception {
    public UnsupportedLookAndFeelException(String s) {
        super(s);
    }
}
