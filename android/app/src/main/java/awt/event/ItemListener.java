package awt.event;

import java.util.EventListener;

/** Stands in for java.awt.event.ItemListener on Android. */
public interface ItemListener extends EventListener {
    void itemStateChanged(ItemEvent e);
}
