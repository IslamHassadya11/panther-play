package awt;

/** Stands in for java.awt.AWTKeyStroke on Android. */
public class AWTKeyStroke implements java.io.Serializable {
    private final char keyChar;
    private final int keyCode;
    private final int modifiers;
    private final boolean onKeyRelease;

    protected AWTKeyStroke(char keyChar, int keyCode, int modifiers, boolean onKeyRelease) {
        this.keyChar = keyChar;
        this.keyCode = keyCode;
        this.modifiers = modifiers;
        this.onKeyRelease = onKeyRelease;
    }

    public final char getKeyChar() {
        return keyChar;
    }

    public final int getKeyCode() {
        return keyCode;
    }

    public final int getModifiers() {
        return modifiers;
    }

    public final boolean isOnKeyRelease() {
        return onKeyRelease;
    }

    public final int getKeyEventType() {
        if (keyCode == awt.event.KeyEvent.VK_UNDEFINED) {
            return awt.event.KeyEvent.KEY_TYPED;
        }
        return onKeyRelease ? awt.event.KeyEvent.KEY_RELEASED : awt.event.KeyEvent.KEY_PRESSED;
    }

    @Override
    public int hashCode() {
        return (((int) keyChar) + 1) * (2 * (keyCode + 1)) * (modifiers + 1) + (onKeyRelease ? 1 : 2);
    }

    @Override
    public final boolean equals(Object anObject) {
        if (anObject instanceof AWTKeyStroke ks) {
            return ks.keyChar == keyChar && ks.keyCode == keyCode && ks.onKeyRelease == onKeyRelease
                    && ks.modifiers == modifiers;
        }
        return false;
    }

    @Override
    public String toString() {
        return "keystroke " + keyCode + " " + (int) keyChar + " mods " + modifiers + (onKeyRelease ? " released" : "");
    }
}
