package swing.event;

/** Stands in for javax.swing.event.AncestorListener on Android. */
public interface AncestorListener extends java.util.EventListener {
    void ancestorAdded(AncestorEvent event);

    void ancestorRemoved(AncestorEvent event);

    void ancestorMoved(AncestorEvent event);
}
