package swing;

import java.util.ArrayList;
import java.util.List;
import java.util.Vector;

/** Stands in for javax.swing.DefaultComboBoxModel on Android. */
public class DefaultComboBoxModel<E> extends AbstractListModel<E> implements MutableComboBoxModel<E> {
    private final List<E> objects;
    private Object selectedObject;

    public DefaultComboBoxModel() {
        objects = new ArrayList<>();
    }

    public DefaultComboBoxModel(E[] items) {
        objects = new ArrayList<>(java.util.Arrays.asList(items));
        if (getSize() > 0) {
            selectedObject = getElementAt(0);
        }
    }

    public DefaultComboBoxModel(Vector<E> v) {
        objects = new ArrayList<>(v);
        if (getSize() > 0) {
            selectedObject = getElementAt(0);
        }
    }

    @Override
    public void setSelectedItem(Object anObject) {
        if ((selectedObject != null && !selectedObject.equals(anObject)) || selectedObject == null && anObject != null) {
            selectedObject = anObject;
            fireContentsChanged(this, -1, -1);
        }
    }

    @Override
    public Object getSelectedItem() {
        return selectedObject;
    }

    @Override
    public int getSize() {
        return objects.size();
    }

    @Override
    public E getElementAt(int index) {
        if (index >= 0 && index < objects.size()) {
            return objects.get(index);
        }
        return null;
    }

    public int getIndexOf(Object anObject) {
        return objects.indexOf(anObject);
    }

    @Override
    public void addElement(E anObject) {
        objects.add(anObject);
        fireIntervalAdded(this, objects.size() - 1, objects.size() - 1);
        if (objects.size() == 1 && selectedObject == null && anObject != null) {
            setSelectedItem(anObject);
        }
    }

    @Override
    public void insertElementAt(E anObject, int index) {
        objects.add(index, anObject);
        fireIntervalAdded(this, index, index);
    }

    @Override
    public void removeElementAt(int index) {
        if (getElementAt(index) == selectedObject) {
            if (index == 0) {
                setSelectedItem(getSize() == 1 ? null : getElementAt(index + 1));
            } else {
                setSelectedItem(getElementAt(index - 1));
            }
        }
        objects.remove(index);
        fireIntervalRemoved(this, index, index);
    }

    @Override
    public void removeElement(Object anObject) {
        int index = objects.indexOf(anObject);
        if (index != -1) {
            removeElementAt(index);
        }
    }

    public void removeAllElements() {
        if (!objects.isEmpty()) {
            int firstIndex = 0;
            int lastIndex = objects.size() - 1;
            objects.clear();
            selectedObject = null;
            fireIntervalRemoved(this, firstIndex, lastIndex);
        } else {
            selectedObject = null;
        }
    }

    public void addAll(java.util.Collection<? extends E> c) {
        if (c.isEmpty()) {
            return;
        }
        int startIndex = getSize();
        objects.addAll(c);
        fireIntervalAdded(this, startIndex, getSize() - 1);
    }
}
