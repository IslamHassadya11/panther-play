package swing.event;

/** Stands in for javax.swing.event.DocumentListener on Android. */
public interface DocumentListener extends java.util.EventListener {
    void insertUpdate(DocumentEvent e);

    void removeUpdate(DocumentEvent e);

    void changedUpdate(DocumentEvent e);
}
