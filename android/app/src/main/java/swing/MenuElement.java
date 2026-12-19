package swing;

/** Stands in for javax.swing.MenuElement on Android. */
public interface MenuElement {
    void menuSelectionChanged(boolean isIncluded);

    MenuElement[] getSubElements();

    awt.Component getComponent();
}
