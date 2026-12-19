package swing;

import awt.Color;
import awt.Dimension;
import awt.Font;
import awt.Insets;
import swing.border.Border;
import swing.plaf.ComponentUI;

import java.util.Hashtable;

/** Stands in for javax.swing.UIDefaults on Android. */
public class UIDefaults extends Hashtable<Object, Object> {
    public interface ActiveValue {
        Object createValue(UIDefaults table);
    }

    public interface LazyValue {
        Object createValue(UIDefaults table);
    }

    public UIDefaults() {
    }

    public UIDefaults(Object[] keyValueList) {
        putDefaults(keyValueList);
    }

    @Override
    public synchronized Object get(Object key) {
        Object value = super.get(key);
        if (value instanceof ActiveValue a) {
            return a.createValue(this);
        }
        if (value instanceof LazyValue l) {
            Object v = l.createValue(this);
            if (v != null) {
                super.put(key, v);
            }
            return v;
        }
        return value;
    }

    @Override
    public synchronized Object put(Object key, Object value) {
        if (value == null) {
            return super.remove(key);
        }
        return super.put(key, value);
    }

    public void putDefaults(Object[] keyValueList) {
        for (int i = 0; i + 1 < keyValueList.length; i += 2) {
            put(keyValueList[i], keyValueList[i + 1]);
        }
    }

    public Font getFont(Object key) {
        Object value = get(key);
        return value instanceof Font f ? f : null;
    }

    public Color getColor(Object key) {
        Object value = get(key);
        return value instanceof Color c ? c : null;
    }

    public Border getBorder(Object key) {
        Object value = get(key);
        return value instanceof Border b ? b : null;
    }

    public String getString(Object key) {
        Object value = get(key);
        return value instanceof String s ? s : null;
    }

    public int getInt(Object key) {
        Object value = get(key);
        return value instanceof Integer i ? i : 0;
    }

    public boolean getBoolean(Object key) {
        Object value = get(key);
        return value instanceof Boolean b && b;
    }

    public Insets getInsets(Object key) {
        Object value = get(key);
        return value instanceof Insets i ? i : null;
    }

    public Dimension getDimension(Object key) {
        Object value = get(key);
        return value instanceof Dimension d ? d : null;
    }

    public Icon getIcon(Object key) {
        Object value = get(key);
        return value instanceof Icon i ? i : null;
    }

    /** The look delegate of a control, from the class name kept under its UI class key (as Swing does). */
    public ComponentUI getUI(JComponent target) {
        Object className = get(target.getUIClassID());
        if (className instanceof String name) {
            try {
                Class<?> type = Class.forName(name, true, target.getClass().getClassLoader());
                return (ComponentUI) type.getMethod("createUI", JComponent.class).invoke(null, target);
            } catch (ReflectiveOperationException e) {
                throw new Error("UIDefaults.getUI() failed for " + name, e);
            }
        }
        if (className instanceof Class<?> type) {
            try {
                return (ComponentUI) type.getMethod("createUI", JComponent.class).invoke(null, target);
            } catch (ReflectiveOperationException e) {
                throw new Error("UIDefaults.getUI() failed", e);
            }
        }
        return null;
    }
}
