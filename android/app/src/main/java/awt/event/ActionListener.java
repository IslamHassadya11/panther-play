package awt.event;

import java.util.EventListener;

/** Stands in for java.awt.event.ActionListener on Android. */
public interface ActionListener extends EventListener {
    void actionPerformed(ActionEvent e);
}
