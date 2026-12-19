package awt.event;

import awt.AWTEvent;

/** Stands in for java.awt.event.ItemEvent on Android. */
public class ItemEvent extends AWTEvent {
    public static final int ITEM_FIRST = 701;
    public static final int ITEM_LAST = 701;
    public static final int ITEM_STATE_CHANGED = 701;
    public static final int SELECTED = 1;
    public static final int DESELECTED = 2;
    private final Object item;
    private final int stateChange;

    public ItemEvent(Object source, int id, Object item, int stateChange) {
        super(source, id);
        this.item = item;
        this.stateChange = stateChange;
    }

    public Object getItem() {
        return item;
    }

    public int getStateChange() {
        return stateChange;
    }

    public Object getItemSelectable() {
        return source;
    }

    @Override
    public long mask() {
        return ITEM_EVENT_MASK;
    }
}
