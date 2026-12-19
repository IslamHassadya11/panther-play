package awt;

import awt.datatransfer.Clipboard;
import awt.event.AWTEventListener;

import java.util.concurrent.CopyOnWriteArrayList;

/** Stands in for java.awt.Toolkit on Android. */
public class Toolkit {
    private static final Toolkit INSTANCE = new Toolkit();
    private final Clipboard clipboard = new Clipboard("System");

    private record Listening(AWTEventListener listener, long mask) {
    }

    private final CopyOnWriteArrayList<Listening> listeners = new CopyOnWriteArrayList<>();

    protected Toolkit() {
    }

    public static Toolkit getDefaultToolkit() {
        return INSTANCE;
    }

    public Dimension getScreenSize() {
        return Display.screenSize();
    }

    public int getScreenResolution() {
        return 96;
    }

    public Insets getScreenInsets(GraphicsConfiguration gc) {
        return new Insets(0, 0, 0, 0);
    }

    public Clipboard getSystemClipboard() {
        return clipboard;
    }

    public void addAWTEventListener(AWTEventListener listener, long eventMask) {
        if (listener != null) {
            listeners.add(new Listening(listener, eventMask));
        }
    }

    public void removeAWTEventListener(AWTEventListener listener) {
        listeners.removeIf(l -> l.listener == listener);
    }

    public AWTEventListener[] getAWTEventListeners() {
        return listeners.stream().map(Listening::listener).toArray(AWTEventListener[]::new);
    }

    /** Tells the listeners of the whole program about an event, before its component handles it. */
    void notifyListeners(AWTEvent e) {
        long mask = e.mask();
        if (mask == 0) {
            return;
        }
        for (Listening l : listeners) {
            if ((l.mask & mask) != 0) {
                l.listener.eventDispatched(e);
            }
        }
    }

    public FontMetrics getFontMetrics(Font font) {
        return FontMetrics.of(font);
    }

    public int getMenuShortcutKeyMask() {
        return awt.event.InputEvent.CTRL_MASK;
    }

    public int getMenuShortcutKeyMaskEx() {
        return awt.event.InputEvent.CTRL_DOWN_MASK;
    }

    public boolean isFrameStateSupported(int state) {
        return state == Frame.NORMAL || state == Frame.MAXIMIZED_BOTH;
    }

    public boolean getLockingKeyState(int keyCode) {
        return false;
    }

    public void beep() {
    }

    public void sync() {
    }

    public Image getImage(java.net.URL url) {
        try {
            return imageio.ImageIO.read(url);
        } catch (java.io.IOException e) {
            return null;
        }
    }

    public Image createImage(byte[] data) {
        android.graphics.Bitmap b = android.graphics.BitmapFactory.decodeByteArray(data, 0, data.length);
        return b == null ? null : new awt.image.BufferedImage(b);
    }

    public Object getDesktopProperty(String propertyName) {
        return null;
    }
}
