package awt;

import awt.event.KeyEvent;

/** Stands in for java.awt.KeyEventDispatcher on Android. */
@FunctionalInterface
public interface KeyEventDispatcher {
    boolean dispatchKeyEvent(KeyEvent e);
}
