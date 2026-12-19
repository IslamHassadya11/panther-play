package awt.event;

/** Stands in for java.awt.event.ContainerAdapter on Android. */
public abstract class ContainerAdapter implements ContainerListener {
    @Override
    public void componentAdded(ContainerEvent e) {
    }

    @Override
    public void componentRemoved(ContainerEvent e) {
    }
}
