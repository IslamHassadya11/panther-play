package swing.event;

/** Stands in for javax.swing.event.RowSorterListener on Android. */
public interface RowSorterListener extends java.util.EventListener {
    void sorterChanged(RowSorterEvent e);
}
