package awt.event;

import awt.AWTEvent;

/** Stands in for java.awt.event.AdjustmentEvent on Android. */
public class AdjustmentEvent extends AWTEvent {
    public static final int ADJUSTMENT_VALUE_CHANGED = 601;
    public static final int TRACK = 5;
    private final int value;
    private final boolean adjusting;

    public AdjustmentEvent(Object source, int id, int type, int value) {
        this(source, id, type, value, false);
    }

    public AdjustmentEvent(Object source, int id, int type, int value, boolean isAdjusting) {
        super(source, id);
        this.value = value;
        this.adjusting = isAdjusting;
    }

    public int getValue() {
        return value;
    }

    public boolean getValueIsAdjusting() {
        return adjusting;
    }

    public Object getAdjustable() {
        return source;
    }

    public int getAdjustmentType() {
        return TRACK;
    }
}
