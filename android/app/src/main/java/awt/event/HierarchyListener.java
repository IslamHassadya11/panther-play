package awt.event;

import java.util.EventListener;

/** Stands in for java.awt.event.HierarchyListener on Android. */
public interface HierarchyListener extends EventListener {
    void hierarchyChanged(HierarchyEvent e);
}
