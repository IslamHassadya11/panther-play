package swing;

import java.util.HashMap;
import java.util.Map;

/** Stands in for javax.swing.InputMap on Android. */
public class InputMap implements java.io.Serializable {
    private final Map<KeyStroke, Object> map = new HashMap<>();
    private InputMap parent;

    public InputMap() {
    }

    public void setParent(InputMap map) {
        parent = map;
    }

    public InputMap getParent() {
        return parent;
    }

    public void put(KeyStroke keyStroke, Object actionMapKey) {
        if (keyStroke == null) {
            return;
        }
        if (actionMapKey == null) {
            map.remove(keyStroke);
        } else {
            map.put(keyStroke, actionMapKey);
        }
    }

    public Object get(KeyStroke keyStroke) {
        Object v = map.get(keyStroke);
        if (v == null && parent != null) {
            return parent.get(keyStroke);
        }
        return v;
    }

    public void remove(KeyStroke key) {
        map.remove(key);
    }

    public void clear() {
        map.clear();
    }

    public KeyStroke[] keys() {
        return map.isEmpty() ? null : map.keySet().toArray(new KeyStroke[0]);
    }

    public int size() {
        return map.size();
    }

    public KeyStroke[] allKeys() {
        java.util.Set<KeyStroke> all = new java.util.HashSet<>(map.keySet());
        if (parent != null && parent.allKeys() != null) {
            all.addAll(java.util.Arrays.asList(parent.allKeys()));
        }
        return all.isEmpty() ? null : all.toArray(new KeyStroke[0]);
    }
}
