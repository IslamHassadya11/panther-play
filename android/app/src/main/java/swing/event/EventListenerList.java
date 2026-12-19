package swing.event;

import java.util.ArrayList;
import java.util.EventListener;
import java.util.List;

/** Stands in for javax.swing.event.EventListenerList on Android. */
public class EventListenerList implements java.io.Serializable {
    protected transient Object[] listenerList = new Object[0];

    public Object[] getListenerList() {
        return listenerList;
    }

    @SuppressWarnings("unchecked")
    public <T extends EventListener> T[] getListeners(Class<T> t) {
        List<T> out = new ArrayList<>();
        for (int i = 0; i < listenerList.length; i += 2) {
            if (listenerList[i] == t) {
                out.add((T) listenerList[i + 1]);
            }
        }
        return out.toArray((T[]) java.lang.reflect.Array.newInstance(t, out.size()));
    }

    public int getListenerCount() {
        return listenerList.length / 2;
    }

    public synchronized <T extends EventListener> void add(Class<T> t, T l) {
        if (l == null) {
            return;
        }
        Object[] tmp = new Object[listenerList.length + 2];
        System.arraycopy(listenerList, 0, tmp, 0, listenerList.length);
        tmp[listenerList.length] = t;
        tmp[listenerList.length + 1] = l;
        listenerList = tmp;
    }

    public synchronized <T extends EventListener> void remove(Class<T> t, T l) {
        int index = -1;
        for (int i = listenerList.length - 2; i >= 0; i -= 2) {
            if ((listenerList[i] == t) && (listenerList[i + 1].equals(l))) {
                index = i;
                break;
            }
        }
        if (index != -1) {
            Object[] tmp = new Object[listenerList.length - 2];
            System.arraycopy(listenerList, 0, tmp, 0, index);
            if (index < tmp.length) {
                System.arraycopy(listenerList, index + 2, tmp, index, tmp.length - index);
            }
            listenerList = tmp.length == 0 ? new Object[0] : tmp;
        }
    }
}
