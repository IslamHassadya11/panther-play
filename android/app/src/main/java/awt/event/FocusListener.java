package awt.event;

import java.util.EventListener;

/** Stands in for java.awt.event.FocusListener on Android. */
public interface FocusListener extends EventListener {
    void focusGained(FocusEvent e);

    void focusLost(FocusEvent e);
}
