package awt.event;

import java.util.EventListener;

/** Stands in for java.awt.event.WindowStateListener on Android. */
public interface WindowStateListener extends EventListener {
    void windowStateChanged(WindowEvent e);
}
