package swing.text;

import java.util.HashMap;
import java.util.Map;

/** Stands in for javax.swing.text.SimpleAttributeSet on Android. */
public class SimpleAttributeSet implements AttributeSet, Cloneable, java.io.Serializable {
    public static final AttributeSet EMPTY = new SimpleAttributeSet();
    private final Map<Object, Object> table = new HashMap<>();

    @Override
    public int getAttributeCount() {
        return table.size();
    }

    @Override
    public boolean isDefined(Object attrName) {
        return table.containsKey(attrName);
    }

    @Override
    public Object getAttribute(Object name) {
        return table.get(name);
    }

    @Override
    public boolean containsAttribute(Object name, Object value) {
        return value != null && value.equals(table.get(name));
    }

    public void addAttribute(Object name, Object value) {
        table.put(name, value);
    }
}
