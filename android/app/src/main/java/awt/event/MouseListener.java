package awt.event;

import java.util.EventListener;

/** Stands in for java.awt.event.MouseListener on Android. */
public interface MouseListener extends EventListener {
    void mouseClicked(MouseEvent e);

    void mousePressed(MouseEvent e);

    void mouseReleased(MouseEvent e);

    void mouseEntered(MouseEvent e);

    void mouseExited(MouseEvent e);
}
