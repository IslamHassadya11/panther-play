package swing.event;

/** Stands in for javax.swing.event.CaretListener on Android. */
public interface CaretListener extends java.util.EventListener {
    void caretUpdate(CaretEvent e);
}
