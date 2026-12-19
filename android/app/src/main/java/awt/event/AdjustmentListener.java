package awt.event;

import java.util.EventListener;

/** Stands in for java.awt.event.AdjustmentListener on Android. */
public interface AdjustmentListener extends EventListener {
    void adjustmentValueChanged(AdjustmentEvent e);
}
