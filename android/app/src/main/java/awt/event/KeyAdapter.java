package awt.event;

/** Stands in for java.awt.event.KeyAdapter on Android. */
public abstract class KeyAdapter implements KeyListener {
    @Override
    public void keyTyped(KeyEvent e) {
    }

    @Override
    public void keyPressed(KeyEvent e) {
    }

    @Override
    public void keyReleased(KeyEvent e) {
    }
}
