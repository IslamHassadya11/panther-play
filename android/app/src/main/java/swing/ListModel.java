package swing;

import swing.event.ListDataListener;

/** Stands in for javax.swing.ListModel on Android. */
public interface ListModel<E> {
    int getSize();

    E getElementAt(int index);

    void addListDataListener(ListDataListener l);

    void removeListDataListener(ListDataListener l);
}
