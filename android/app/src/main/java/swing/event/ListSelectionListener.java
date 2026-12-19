package swing.event;

/** Stands in for javax.swing.event.ListSelectionListener on Android. */
public interface ListSelectionListener extends java.util.EventListener {
    void valueChanged(ListSelectionEvent e);
}
