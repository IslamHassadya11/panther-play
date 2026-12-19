package awt.event;

import java.util.EventListener;

/** Stands in for java.awt.event.KeyListener on Android. */
public interface KeyListener extends EventListener {
    void keyTyped(KeyEvent e);

    void keyPressed(KeyEvent e);

    void keyReleased(KeyEvent e);
}
