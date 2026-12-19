package awt.event;

import awt.Component;

/** Stands in for java.awt.event.ContainerEvent on Android. */
public class ContainerEvent extends ComponentEvent {
    public static final int COMPONENT_ADDED = 300;
    public static final int COMPONENT_REMOVED = 301;
    private final Component child;

    public ContainerEvent(Component source, int id, Component child) {
        super(source, id);
        this.child = child;
    }

    public Component getChild() {
        return child;
    }

    public awt.Container getContainer() {
        return (awt.Container) source;
    }

    @Override
    public long mask() {
        return CONTAINER_EVENT_MASK;
    }
}
