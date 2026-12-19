package awt.event;

import awt.Component;

/** Stands in for java.awt.event.InputEvent on Android. */
public abstract class InputEvent extends ComponentEvent {
    public static final int SHIFT_MASK = 1;
    public static final int CTRL_MASK = 2;
    public static final int META_MASK = 4;
    public static final int ALT_MASK = 8;
    public static final int ALT_GRAPH_MASK = 32;
    public static final int BUTTON1_MASK = 16;
    public static final int BUTTON2_MASK = 8;
    public static final int BUTTON3_MASK = 4;
    public static final int SHIFT_DOWN_MASK = 1 << 6;
    public static final int CTRL_DOWN_MASK = 1 << 7;
    public static final int META_DOWN_MASK = 1 << 8;
    public static final int ALT_DOWN_MASK = 1 << 9;
    public static final int BUTTON1_DOWN_MASK = 1 << 10;
    public static final int BUTTON2_DOWN_MASK = 1 << 11;
    public static final int BUTTON3_DOWN_MASK = 1 << 12;
    public static final int ALT_GRAPH_DOWN_MASK = 1 << 13;

    long when;
    int modifiers;

    InputEvent(Component source, int id, long when, int modifiers) {
        super(source, id);
        this.when = when;
        this.modifiers = modifiers;
    }

    public boolean isShiftDown() {
        return (modifiers & (SHIFT_DOWN_MASK | SHIFT_MASK)) != 0;
    }

    public boolean isControlDown() {
        return (modifiers & (CTRL_DOWN_MASK | CTRL_MASK)) != 0;
    }

    public boolean isMetaDown() {
        return (modifiers & (META_DOWN_MASK | META_MASK)) != 0;
    }

    public boolean isAltDown() {
        return (modifiers & (ALT_DOWN_MASK | ALT_MASK)) != 0;
    }

    public boolean isAltGraphDown() {
        return (modifiers & (ALT_GRAPH_DOWN_MASK | ALT_GRAPH_MASK)) != 0;
    }

    public long getWhen() {
        return when;
    }

    public int getModifiers() {
        return modifiers & 0x3f;
    }

    public int getModifiersEx() {
        return modifiers & ~0x3f;
    }

    @Override
    public void consume() {
        consumed = true;
    }

    @Override
    public boolean isConsumed() {
        return consumed;
    }

    public static String getModifiersExText(int modifiers) {
        StringBuilder sb = new StringBuilder();
        if ((modifiers & CTRL_DOWN_MASK) != 0) {
            sb.append("Ctrl+");
        }
        if ((modifiers & SHIFT_DOWN_MASK) != 0) {
            sb.append("Shift+");
        }
        if ((modifiers & ALT_DOWN_MASK) != 0) {
            sb.append("Alt+");
        }
        return sb.length() > 0 ? sb.substring(0, sb.length() - 1) : "";
    }
}
