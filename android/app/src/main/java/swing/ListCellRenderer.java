package swing;

import awt.Component;

/** Stands in for javax.swing.ListCellRenderer on Android. */
@FunctionalInterface
public interface ListCellRenderer<E> {
    Component getListCellRendererComponent(JList<? extends E> list, E value, int index, boolean isSelected,
                                           boolean cellHasFocus);
}
