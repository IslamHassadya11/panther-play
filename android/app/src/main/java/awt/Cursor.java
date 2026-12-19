package awt;

/** Stands in for java.awt.Cursor on Android: a phone has no mouse pointer, so a cursor only keeps its kind. */
public class Cursor implements java.io.Serializable {
    public static final int DEFAULT_CURSOR = 0;
    public static final int CROSSHAIR_CURSOR = 1;
    public static final int TEXT_CURSOR = 2;
    public static final int WAIT_CURSOR = 3;
    public static final int SW_RESIZE_CURSOR = 4;
    public static final int SE_RESIZE_CURSOR = 5;
    public static final int NW_RESIZE_CURSOR = 6;
    public static final int NE_RESIZE_CURSOR = 7;
    public static final int N_RESIZE_CURSOR = 8;
    public static final int S_RESIZE_CURSOR = 9;
    public static final int W_RESIZE_CURSOR = 10;
    public static final int E_RESIZE_CURSOR = 11;
    public static final int HAND_CURSOR = 12;
    public static final int MOVE_CURSOR = 13;
    private static final Cursor[] PREDEFINED = new Cursor[14];
    private final int type;

    public Cursor(int type) {
        this.type = type;
    }

    public static Cursor getPredefinedCursor(int type) {
        if (type < 0 || type >= PREDEFINED.length) {
            throw new IllegalArgumentException("illegal cursor type");
        }
        synchronized (PREDEFINED) {
            if (PREDEFINED[type] == null) {
                PREDEFINED[type] = new Cursor(type);
            }
            return PREDEFINED[type];
        }
    }

    public static Cursor getDefaultCursor() {
        return getPredefinedCursor(DEFAULT_CURSOR);
    }

    public int getType() {
        return type;
    }
}
