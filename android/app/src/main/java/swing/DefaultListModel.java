package swing;

import java.util.ArrayList;
import java.util.List;

/** Stands in for javax.swing.DefaultListModel on Android. */
public class DefaultListModel<E> extends AbstractListModel<E> {
    private final List<E> delegate = new ArrayList<>();

    @Override
    public int getSize() {
        return delegate.size();
    }

    @Override
    public E getElementAt(int index) {
        return delegate.get(index);
    }

    public int size() {
        return delegate.size();
    }

    public boolean isEmpty() {
        return delegate.isEmpty();
    }

    public E get(int index) {
        return delegate.get(index);
    }

    public void addElement(E element) {
        int index = delegate.size();
        delegate.add(element);
        fireIntervalAdded(this, index, index);
    }

    public void add(int index, E element) {
        delegate.add(index, element);
        fireIntervalAdded(this, index, index);
    }

    public void addAll(java.util.Collection<? extends E> c) {
        if (c.isEmpty()) {
            return;
        }
        int start = delegate.size();
        delegate.addAll(c);
        fireIntervalAdded(this, start, delegate.size() - 1);
    }

    public E set(int index, E element) {
        E rv = delegate.set(index, element);
        fireContentsChanged(this, index, index);
        return rv;
    }

    public E remove(int index) {
        E rv = delegate.remove(index);
        fireIntervalRemoved(this, index, index);
        return rv;
    }

    public boolean removeElement(Object obj) {
        int index = delegate.indexOf(obj);
        if (index >= 0) {
            remove(index);
            return true;
        }
        return false;
    }

    public void removeAllElements() {
        int index1 = delegate.size() - 1;
        delegate.clear();
        if (index1 >= 0) {
            fireIntervalRemoved(this, 0, index1);
        }
    }

    public void clear() {
        removeAllElements();
    }

    public boolean contains(Object elem) {
        return delegate.contains(elem);
    }

    public int indexOf(Object elem) {
        return delegate.indexOf(elem);
    }

    public Object[] toArray() {
        return delegate.toArray();
    }
}
