package swing.event;

/** Stands in for javax.swing.event.ListSelectionEvent on Android. */
public class ListSelectionEvent extends java.util.EventObject {
    private final int firstIndex;
    private final int lastIndex;
    private final boolean isAdjusting;

    public ListSelectionEvent(Object source, int firstIndex, int lastIndex, boolean isAdjusting) {
        super(source);
        this.firstIndex = firstIndex;
        this.lastIndex = lastIndex;
        this.isAdjusting = isAdjusting;
    }

    public int getFirstIndex() {
        return firstIndex;
    }

    public int getLastIndex() {
        return lastIndex;
    }

    public boolean getValueIsAdjusting() {
        return isAdjusting;
    }
}
