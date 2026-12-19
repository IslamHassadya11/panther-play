package awt;

import java.util.ArrayList;
import java.util.List;

/** Stands in for java.awt.Frame on Android: the main window, which fills the phone's screen. */
public class Frame extends Window {
    public static final int NORMAL = 0;
    public static final int ICONIFIED = 1;
    public static final int MAXIMIZED_HORIZ = 2;
    public static final int MAXIMIZED_VERT = 4;
    public static final int MAXIMIZED_BOTH = MAXIMIZED_VERT | MAXIMIZED_HORIZ;
    private String title = "";
    private int state = NORMAL;
    private boolean undecorated;
    private boolean resizable = true;
    private Rectangle maximizedBounds;

    public Frame() {
        this("");
    }

    public Frame(String title) {
        super((Window) null);
        this.title = title == null ? "" : title;
    }

    public Frame(GraphicsConfiguration gc) {
        this("");
    }

    public Frame(String title, GraphicsConfiguration gc) {
        this(title);
    }

    public static Frame[] getFrames() {
        List<Frame> out = new ArrayList<>();
        for (Window w : getWindows()) {
            if (w instanceof Frame f) {
                out.add(f);
            }
        }
        return out.toArray(new Frame[0]);
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        String old = this.title;
        this.title = title == null ? "" : title;
        firePropertyChange("title", old, this.title);
    }

    public Image getIconImage() {
        List<Image> icons = getIconImages();
        return icons.isEmpty() ? null : icons.get(0);
    }

    public int getExtendedState() {
        return state;
    }

    public void setExtendedState(int state) {
        int old = this.state;
        this.state = state;
        if (old != state) {
            dispatchEvent(new awt.event.WindowEvent(this, awt.event.WindowEvent.WINDOW_STATE_CHANGED, null, old, state));
        }
    }

    public int getState() {
        return (state & ICONIFIED) != 0 ? ICONIFIED : NORMAL;
    }

    public void setState(int state) {
        setExtendedState(state);
    }

    public void setMaximizedBounds(Rectangle bounds) {
        maximizedBounds = bounds;
    }

    public Rectangle getMaximizedBounds() {
        return maximizedBounds;
    }

    public boolean isUndecorated() {
        return undecorated;
    }

    public void setUndecorated(boolean undecorated) {
        this.undecorated = undecorated;
    }

    public boolean isResizable() {
        return resizable;
    }

    public void setResizable(boolean resizable) {
        this.resizable = resizable;
    }

    /** The main window always fills the phone's screen. */
    @Override
    public void setBounds(int x, int y, int width, int height) {
        Dimension s = Display.screenSize();
        super.setBounds(0, 0, s.width, s.height);
    }
}
