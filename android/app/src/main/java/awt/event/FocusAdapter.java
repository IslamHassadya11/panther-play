package awt.event;

/** Stands in for java.awt.event.FocusAdapter on Android. */
public abstract class FocusAdapter implements FocusListener {
    @Override
    public void focusGained(FocusEvent e) {
    }

    @Override
    public void focusLost(FocusEvent e) {
    }
}
