package swing;

/** Stands in for javax.swing.InputVerifier on Android. */
public abstract class InputVerifier {
    public abstract boolean verify(JComponent input);

    public boolean shouldYieldFocus(JComponent input) {
        return verify(input);
    }
}
