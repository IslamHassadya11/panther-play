package swing.event;

/** Stands in for javax.swing.event.RowSorterEvent on Android. */
public class RowSorterEvent extends java.util.EventObject {
    public enum Type { SORT_ORDER_CHANGED, SORTED }

    private final Type type;

    public RowSorterEvent(Object source) {
        this(source, Type.SORT_ORDER_CHANGED);
    }

    public RowSorterEvent(Object source, Type type) {
        super(source);
        this.type = type;
    }

    public Type getType() {
        return type;
    }
}
