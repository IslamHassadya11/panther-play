package swing.event;

/** Stands in for javax.swing.event.ChangeListener on Android. */
public interface ChangeListener extends java.util.EventListener {
    void stateChanged(ChangeEvent e);
}
