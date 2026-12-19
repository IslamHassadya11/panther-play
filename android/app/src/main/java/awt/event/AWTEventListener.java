package awt.event;

import java.util.EventListener;

/** Stands in for java.awt.event.AWTEventListener on Android. */
public interface AWTEventListener extends EventListener {
    void eventDispatched(awt.AWTEvent event);
}
