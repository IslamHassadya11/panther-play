package swing;

import awt.Component;
import awt.Container;

/** Stands in for javax.swing.RootPaneContainer on Android. */
public interface RootPaneContainer {
    JRootPane getRootPane();

    void setContentPane(Container contentPane);

    Container getContentPane();

    void setLayeredPane(JLayeredPane layeredPane);

    JLayeredPane getLayeredPane();

    void setGlassPane(Component glassPane);

    Component getGlassPane();
}
