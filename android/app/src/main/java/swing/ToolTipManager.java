package swing;

import awt.event.MouseAdapter;

/** Stands in for javax.swing.ToolTipManager on Android: a phone shows no tool tips, but a control with one listens. */
public class ToolTipManager extends MouseAdapter {
    private static final ToolTipManager SHARED = new ToolTipManager();

    private static final class Listening extends MouseAdapter implements awt.Component.QuietDrags {
    }

    private static final Listening LISTENER = new Listening();
    private boolean enabled = true;
    private int initialDelay = 750;
    private int dismissDelay = 4000;
    private int reshowDelay = 500;

    ToolTipManager() {
    }

    public static ToolTipManager sharedInstance() {
        return SHARED;
    }

    public void registerComponent(JComponent component) {
        component.removeMouseListener(LISTENER);
        component.addMouseListener(LISTENER);
        component.removeMouseMotionListener(LISTENER);
        component.addMouseMotionListener(LISTENER);
    }

    public void unregisterComponent(JComponent component) {
        component.removeMouseListener(LISTENER);
        component.removeMouseMotionListener(LISTENER);
    }

    public void setEnabled(boolean flag) {
        enabled = flag;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setInitialDelay(int milliseconds) {
        initialDelay = milliseconds;
    }

    public int getInitialDelay() {
        return initialDelay;
    }

    public void setDismissDelay(int milliseconds) {
        dismissDelay = milliseconds;
    }

    public int getDismissDelay() {
        return dismissDelay;
    }

    public void setReshowDelay(int milliseconds) {
        reshowDelay = milliseconds;
    }

    public int getReshowDelay() {
        return reshowDelay;
    }

    public void setLightWeightPopupEnabled(boolean aFlag) {
    }
}
