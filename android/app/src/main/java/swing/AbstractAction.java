package swing;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.HashMap;
import java.util.Map;

/** Stands in for javax.swing.AbstractAction on Android. */
public abstract class AbstractAction implements Action, Cloneable, java.io.Serializable {
    protected boolean enabled = true;
    private final Map<String, Object> values = new HashMap<>();
    protected PropertyChangeSupport changeSupport = new PropertyChangeSupport(this);

    public AbstractAction() {
    }

    public AbstractAction(String name) {
        putValue(Action.NAME, name);
    }

    public AbstractAction(String name, Icon icon) {
        this(name);
        putValue(Action.SMALL_ICON, icon);
    }

    @Override
    public Object getValue(String key) {
        if ("enabled".equals(key)) {
            return enabled;
        }
        return values.get(key);
    }

    @Override
    public void putValue(String key, Object newValue) {
        Object old = values.put(key, newValue);
        changeSupport.firePropertyChange(key, old, newValue);
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public void setEnabled(boolean newValue) {
        boolean old = enabled;
        enabled = newValue;
        changeSupport.firePropertyChange("enabled", old, newValue);
    }

    public Object[] getKeys() {
        return values.keySet().toArray();
    }

    protected void firePropertyChange(String propertyName, Object oldValue, Object newValue) {
        changeSupport.firePropertyChange(propertyName, oldValue, newValue);
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        changeSupport.addPropertyChangeListener(listener);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener listener) {
        changeSupport.removePropertyChangeListener(listener);
    }

    @Override
    protected Object clone() throws CloneNotSupportedException {
        return super.clone();
    }
}
