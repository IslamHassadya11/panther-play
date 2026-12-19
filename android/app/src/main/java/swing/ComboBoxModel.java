package swing;

/** Stands in for javax.swing.ComboBoxModel on Android. */
public interface ComboBoxModel<E> extends ListModel<E> {
    void setSelectedItem(Object anItem);

    Object getSelectedItem();
}
