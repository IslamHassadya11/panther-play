package swing;

/** Stands in for javax.swing.RepaintManager on Android: the whole screen is drawn again when something changes. */
public class RepaintManager {
    private static final RepaintManager CURRENT = new RepaintManager();

    public static RepaintManager currentManager(awt.Component c) {
        return CURRENT;
    }

    public static RepaintManager currentManager(JComponent c) {
        return CURRENT;
    }

    public void addDirtyRegion(JComponent c, int x, int y, int w, int h) {
        awt.Display.repaint();
    }

    public void markCompletelyDirty(JComponent aComponent) {
        awt.Display.repaint();
    }

    public void paintDirtyRegions() {
        awt.Display.paintNow();
    }

    public void setDoubleBufferingEnabled(boolean aFlag) {
    }

    public boolean isDoubleBufferingEnabled() {
        return true;
    }
}
