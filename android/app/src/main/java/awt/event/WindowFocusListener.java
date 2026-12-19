package awt.event;

import java.util.EventListener;

/** Stands in for java.awt.event.WindowFocusListener on Android. */
public interface WindowFocusListener extends EventListener {
    void windowGainedFocus(WindowEvent e);

    void windowLostFocus(WindowEvent e);
}
