package swing.plaf;

/** Stands in for javax.swing.plaf.ComboBoxUI on Android. */
public abstract class ComboBoxUI extends ComponentUI {

    public abstract void setPopupVisible(swing.JComboBox<?> c, boolean v);

    public abstract boolean isPopupVisible(swing.JComboBox<?> c);

    public abstract boolean isFocusTraversable(swing.JComboBox<?> c);
}
