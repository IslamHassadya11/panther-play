package awt.event;

import awt.Component;
import awt.Point;

/** Stands in for java.awt.event.MouseEvent on Android: a touch of the screen. */
public class MouseEvent extends InputEvent {
    public static final int MOUSE_FIRST = 500;
    public static final int MOUSE_LAST = 507;
    public static final int MOUSE_CLICKED = 500;
    public static final int MOUSE_PRESSED = 501;
    public static final int MOUSE_RELEASED = 502;
    public static final int MOUSE_MOVED = 503;
    public static final int MOUSE_ENTERED = 504;
    public static final int MOUSE_EXITED = 505;
    public static final int MOUSE_DRAGGED = 506;
    public static final int MOUSE_WHEEL = 507;
    public static final int NOBUTTON = 0;
    public static final int BUTTON1 = 1;
    public static final int BUTTON2 = 2;
    public static final int BUTTON3 = 3;

    int x;
    int y;
    private int xAbs;
    private int yAbs;
    int clickCount;
    int button;
    boolean popupTrigger;

    public MouseEvent(Component source, int id, long when, int modifiers, int x, int y, int clickCount,
                      boolean popupTrigger, int button) {
        this(source, id, when, modifiers, x, y, x, y, clickCount, popupTrigger, button);
    }

    public MouseEvent(Component source, int id, long when, int modifiers, int x, int y, int clickCount,
                      boolean popupTrigger) {
        this(source, id, when, modifiers, x, y, clickCount, popupTrigger, NOBUTTON);
    }

    public MouseEvent(Component source, int id, long when, int modifiers, int x, int y, int xAbs, int yAbs,
                      int clickCount, boolean popupTrigger, int button) {
        super(source, id, when, modifiers);
        this.x = x;
        this.y = y;
        this.xAbs = xAbs;
        this.yAbs = yAbs;
        this.clickCount = clickCount;
        this.popupTrigger = popupTrigger;
        this.button = button;
    }

    public int getXOnScreen() {
        return xAbs;
    }

    public int getYOnScreen() {
        return yAbs;
    }

    public Point getLocationOnScreen() {
        return new Point(xAbs, yAbs);
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public Point getPoint() {
        return new Point(x, y);
    }

    public synchronized void translatePoint(int x, int y) {
        this.x += x;
        this.y += y;
    }

    public int getClickCount() {
        return clickCount;
    }

    public int getButton() {
        return button;
    }

    public boolean isPopupTrigger() {
        return popupTrigger;
    }

    @Override
    public long mask() {
        return id == MOUSE_MOVED || id == MOUSE_DRAGGED ? MOUSE_MOTION_EVENT_MASK
                : id == MOUSE_WHEEL ? MOUSE_WHEEL_EVENT_MASK : MOUSE_EVENT_MASK;
    }

    public static String getMouseModifiersText(int modifiers) {
        return getModifiersExText(modifiers);
    }

    @Override
    public String paramString() {
        return "id=" + id + ",(" + x + "," + y + "),button=" + button + ",clickCount=" + clickCount;
    }
}
