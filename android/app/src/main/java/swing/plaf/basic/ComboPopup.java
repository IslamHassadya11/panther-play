package swing.plaf.basic;

import awt.event.KeyListener;
import awt.event.MouseListener;
import awt.event.MouseMotionListener;
import swing.JList;

/** Stands in for javax.swing.plaf.basic.ComboPopup on Android. */
public interface ComboPopup {
    void show();

    void hide();

    boolean isVisible();

    JList<Object> getList();

    MouseListener getMouseListener();

    MouseMotionListener getMouseMotionListener();

    KeyListener getKeyListener();

    void uninstallingUI();
}
