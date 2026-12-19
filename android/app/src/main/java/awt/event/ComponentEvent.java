package awt.event;

import awt.AWTEvent;
import awt.Component;

/** Stands in for java.awt.event.ComponentEvent on Android. */
public class ComponentEvent extends AWTEvent {
    public static final int COMPONENT_FIRST = 100;
    public static final int COMPONENT_LAST = 103;
    public static final int COMPONENT_MOVED = 100;
    public static final int COMPONENT_RESIZED = 101;
    public static final int COMPONENT_SHOWN = 102;
    public static final int COMPONENT_HIDDEN = 103;

    public ComponentEvent(Component source, int id) {
        super(source, id);
    }

    public Component getComponent() {
        return source instanceof Component c ? c : null;
    }

    @Override
    public long mask() {
        return COMPONENT_EVENT_MASK;
    }
}
