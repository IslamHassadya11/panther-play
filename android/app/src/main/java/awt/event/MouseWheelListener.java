package awt.event;

import java.util.EventListener;

/** Stands in for java.awt.event.MouseWheelListener on Android. */
public interface MouseWheelListener extends EventListener {
    void mouseWheelMoved(MouseWheelEvent e);
}
