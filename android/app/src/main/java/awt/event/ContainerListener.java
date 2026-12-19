package awt.event;

import java.util.EventListener;

/** Stands in for java.awt.event.ContainerListener on Android. */
public interface ContainerListener extends EventListener {
    void componentAdded(ContainerEvent e);

    void componentRemoved(ContainerEvent e);
}
