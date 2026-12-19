package awt.event;

import awt.Window;

/** Stands in for java.awt.event.WindowEvent on Android. */
public class WindowEvent extends ComponentEvent {
    public static final int WINDOW_FIRST = 200;
    public static final int WINDOW_OPENED = 200;
    public static final int WINDOW_CLOSING = 201;
    public static final int WINDOW_CLOSED = 202;
    public static final int WINDOW_ICONIFIED = 203;
    public static final int WINDOW_DEICONIFIED = 204;
    public static final int WINDOW_ACTIVATED = 205;
    public static final int WINDOW_DEACTIVATED = 206;
    public static final int WINDOW_GAINED_FOCUS = 207;
    public static final int WINDOW_LOST_FOCUS = 208;
    public static final int WINDOW_STATE_CHANGED = 209;
    public static final int WINDOW_LAST = 209;
    private final Window opposite;
    private final int oldState;
    private final int newState;

    public WindowEvent(Window source, int id, Window opposite, int oldState, int newState) {
        super(source, id);
        this.opposite = opposite;
        this.oldState = oldState;
        this.newState = newState;
    }

    public WindowEvent(Window source, int id) {
        this(source, id, null, 0, 0);
    }

    public Window getWindow() {
        return source instanceof Window w ? w : null;
    }

    public Window getOppositeWindow() {
        return opposite;
    }

    public int getOldState() {
        return oldState;
    }

    public int getNewState() {
        return newState;
    }

    @Override
    public long mask() {
        return WINDOW_EVENT_MASK;
    }
}
