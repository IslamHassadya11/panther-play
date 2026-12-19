package swing;

import java.util.HashMap;
import java.util.Map;

/** Stands in for javax.swing.ActionMap on Android. */
public class ActionMap implements java.io.Serializable {
    private final Map<Object, Action> map = new HashMap<>();
    private ActionMap parent;

    public ActionMap() {
    }

    public void setParent(ActionMap map) {
        parent = map;
    }

    public ActionMap getParent() {
        return parent;
    }

    public void put(Object key, Action action) {
        if (key == null) {
            return;
        }
        if (action == null) {
            map.remove(key);
        } else {
            map.put(key, action);
        }
    }

    public Action get(Object key) {
        Action a = map.get(key);
        if (a == null && parent != null) {
            return parent.get(key);
        }
        return a;
    }

    public void remove(Object key) {
        map.remove(key);
    }

    public void clear() {
        map.clear();
    }

    public Object[] keys() {
        return map.isEmpty() ? null : map.keySet().toArray();
    }

    public int size() {
        return map.size();
    }

    public Object[] allKeys() {
        java.util.Set<Object> all = new java.util.HashSet<>(map.keySet());
        if (parent != null && parent.allKeys() != null) {
            all.addAll(java.util.Arrays.asList(parent.allKeys()));
        }
        return all.isEmpty() ? null : all.toArray();
    }
}
