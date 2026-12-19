package awt.event;

import java.util.EventListener;

/** Stands in for java.awt.event.ComponentListener on Android. */
public interface ComponentListener extends EventListener {
    void componentResized(ComponentEvent e);

    void componentMoved(ComponentEvent e);

    void componentShown(ComponentEvent e);

    void componentHidden(ComponentEvent e);
}
