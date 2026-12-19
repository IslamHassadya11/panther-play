package awt.event;

import java.util.EventListener;

/** Stands in for java.awt.event.MouseMotionListener on Android. */
public interface MouseMotionListener extends EventListener {
    void mouseDragged(MouseEvent e);

    void mouseMoved(MouseEvent e);
}
